#!/usr/bin/env python
"""gfx_frame_selftest.py -- gfx_frame_stats.py 的合成数据自测（可复现）。

为什么需要：真机 dump 只能证明"能跑"，不能证明"算对"。这里用**已知正确答案**的
假 framestats 覆盖真实环境里会遇到的 5 种坑：

  case1 老版本列序: IntendedVsync 在 col[1]，单位 ms
  case2 新版本列序: IntendedVsync 在 col[2]（FrameTimelineVsyncId 插在前面），单位 ns，
        且 FrameCompleted 出现两次 -> 必须取最后一个
  case3 混入非数值行/空行 -> 必须被计入 dropped 而不是崩掉或污染统计
  case4 旧式 Draw/Prepare/Process/Execute 逐帧表 -> 必须能解析并交叉验证
  case5 只有旧式块没有 CSV 块 -> 必须报 INCOMPLETE 而不是假装有数据
  case6 单位陷阱: 'Profile data in ms:' 存在但 CSV 是 ns -> 必须按自洽性选 ns

用法: python tools/gfx_frame_selftest.py
退出码: 0 全通过 / 1 有失败
"""
from __future__ import annotations

import json
import os
import subprocess
import sys
import tempfile

HERE = os.path.dirname(os.path.abspath(__file__))
TOOL = os.path.join(HERE, "gfx_frame_stats.py")

FAILS = []


def check(name: str, cond: bool, detail: str) -> None:
    print(f"  [{'PASS' if cond else 'FAIL'}] {name}: {detail}")
    if not cond:
        FAILS.append(name)


def run_text(text: str) -> dict:
    with tempfile.NamedTemporaryFile("w", suffix=".txt", delete=False,
                                     encoding="utf-8", newline="\n") as fh:
        fh.write(text)
        path = fh.name
    try:
        p = subprocess.run([sys.executable, TOOL, "--file", path, "--quiet", "--json",
                            path + ".json"], capture_output=True, text=True, encoding="utf-8")
        doc = json.load(open(path + ".json", encoding="utf-8"))
        return {"rc": p.returncode, "json": doc, "stderr": p.stderr}
    finally:
        for ext in ("", ".json"):
            try:
                os.unlink(path + ext)
            except OSError:
                pass


DURS_MS = [10.0, 20.0, 30.0, 40.0, 50.0]          # 期望 p50=30 p90=46 p95=48 p99=49.6
EXP_P50, EXP_P90, EXP_P95, EXP_P99 = 30.0, 46.0, 48.0, 49.6


def _csv_block(header: str, rows: list) -> str:
    body = "\n".join(",".join(str(c) for c in r) + "," for r in rows)
    return f"---PROFILEDATA---\n{header}\n{body}\n---PROFILEDATA---\n"


def case1_old_columns_ms() -> None:
    print("[case1] 老版本列序 + ms 单位")
    hdr = ("Flags,IntendedVsync,Vsync,OldestInputEvent,NewestInputEvent,HandleInputStart,"
           "AnimationStart,PerformTraversalsStart,DrawStart,SyncQueued,SyncStart,"
           "IssueDrawCommandsStart,SwapBuffers,FrameCompleted,")
    rows = [[0, 1000, 1000, 0, 0, 1001, 1002, 1003, 1004, 1010, 1011, 1012, 1020, 1000 + d]
            for d in DURS_MS]
    res = run_text(_csv_block(hdr, rows))
    fs = res["json"]["framestats"]
    check("c1.rc", res["rc"] == 0, f"rc={res['rc']}")
    check("c1.units", fs["units"] == "ms", f"units={fs['units']}")
    check("c1.cols", fs["columns"]["intended_index"] == 1 and
          fs["columns"]["completed_index"] == 13,
          f"iv={fs['columns']['intended_index']} fc={fs['columns']['completed_index']}")
    st = fs["stats"]
    got = (st["p50_ms"], st["p90_ms"], st["p95_ms"], st["p99_ms"])
    exp = (EXP_P50, EXP_P90, EXP_P95, EXP_P99)
    check("c1.percentiles", all(abs(a - b) < 1e-6 for a, b in zip(got, exp)),
          f"got={got} exp={exp}")
    # DURS_MS=[10,20,30,40,50] -> >16.6ms 有 4 帧(20/30/40/50)；>33ms 有 2 帧(40/50)
    check("c1.counts", st["gt_16_6_ms"] == 4 and st["gt_33_ms"] == 2,
          f">16.6={st['gt_16_6_ms']} (期望 4) >33={st['gt_33_ms']} (期望 2)")


def case2_new_columns_ns_dup_completed() -> None:
    print("[case2] 新版本列序 + ns 单位 + FrameCompleted 重复")
    # FrameTimelineVsyncId 插在最前 -> IntendedVsync 变 col[2]
    # 故意让第一个 FrameCompleted 是错的值(99)，验证取最后一个
    hdr = ("Flags,FrameTimelineVsyncId,IntendedVsync,Vsync,InputEventId,HandleInputStart,"
           "AnimationStart,PerformTraversalsStart,DrawStart,FrameDeadline,FrameStartTime,"
           "FrameInterval,SyncQueued,SyncStart,IssueDrawCommandsStart,SwapBuffers,"
           "FrameCompleted,DequeueBufferDuration,FrameCompleted,")
    rows = []
    for d in DURS_MS:
        base = 3_000_000_000_000
        rows.append([0, 111, base, base, 0, base + 1_000_000, base + 2_000_000,
                     base + 3_000_000, base + 4_000_000, base + 16_666_666,
                     base + 1_000_000, 16_666_666, base + 10_000_000, base + 11_000_000,
                     base + 12_000_000, base + 20_000_000, 99, 1, base + int(d * 1e6)])
    res = run_text(_csv_block(hdr, rows))
    fs = res["json"]["framestats"]
    check("c2.units", fs["units"] == "ns->ms", f"units={fs['units']}")
    check("c2.cols", fs["columns"]["intended_index"] == 2 and
          fs["columns"]["completed_index"] == 18,
          f"iv={fs['columns']['intended_index']} fc={fs['columns']['completed_index']}")
    st = fs["stats"]
    got = (st["p50_ms"], st["p90_ms"], st["p95_ms"], st["p99_ms"])
    exp = (EXP_P50, EXP_P90, EXP_P95, EXP_P99)
    check("c2.percentiles_last_completed",
          all(abs(a - b) < 1e-6 for a, b in zip(got, exp)),
          f"got={got} exp={exp} （若取错 FrameCompleted 会得到荒谬值）")
    check("c2.vsync_from_frameinterval", abs((fs["vsync_ms"] or 0) - 16.667) < 1e-3,
          f"vsync={fs['vsync_ms']} source={fs['vsync_source']}")


def case3_dirty_rows() -> None:
    print("[case3] 混入空行/非数值行/全零行")
    hdr = ("Flags,IntendedVsync,Vsync,FrameCompleted,")
    rows = [[0, 1000, 1000, 1010], [0, 0, 0, 0], [0, "junk", 0, 0],
            [0, 2000, 2000, 2020], [0, 3000, 3000, 3030]]
    res = run_text(_csv_block(hdr, rows))
    fs = res["json"]["framestats"]
    check("c3.used", fs["rows_used"] == 3, f"used={fs['rows_used']} (期望 3)")
    check("c3.dropped", fs["dropped_nonnumeric"] == 1 and fs["dropped_zero_start"] == 1,
          f"nonNum={fs['dropped_nonnumeric']} zero={fs['dropped_zero_start']}")
    check("c3.stats_clean", abs(fs["stats"]["mean_ms"] - 20.0) < 1e-9,
          f"mean={fs['stats']['mean_ms']} (期望 20.0)")


def case4_legacy_table() -> None:
    print("[case4] 旧式 Draw/Prepare/Process/Execute 逐帧表")
    text = (
        "Graphics info for pid 123 [pkg]:\n"
        "Total frames rendered: 3\n"
        "50th percentile: 12ms\n90th percentile: 20ms\n95th percentile: 24ms\n"
        "99th percentile: 30ms\n"
        "Draw\tPrepare\tProcess\tExecute\n"
        "10.0 1.0 2.0 3.0\n"
        "12.0 1.0 2.0 3.0\n"
        "14.0 1.0 2.0 3.0\n")
    res = run_text(text)
    rep = res["json"]
    tb = rep["legacy_table"]
    check("c4.table_available", tb.get("available") is True, f"available={tb.get('available')}")
    check("c4.table_rows", tb.get("rows") == 3, f"rows={tb.get('rows')}")
    check("c4.table_draw_p50", abs(tb["per_column"]["Draw"]["p50_ms"] - 12.0) < 1e-9,
          f"Draw p50={tb['per_column']['Draw']['p50_ms']} (期望 12.0)")
    check("c4.table_total", abs(tb["frame_total_ms"]["p50_ms"] - 18.0) < 1e-9,
          f"CPU 合计 p50={tb['frame_total_ms']['p50_ms']} (期望 18.0 = 12+1+2+3)")
    lw = rep["legacy"]["windows"]
    check("c4.legacy_pct", lw and lw[0]["percentiles_ms"].get("p50") == 12.0,
          f"legacy={lw[0]['percentiles_ms'] if lw else None}")


def case5_no_csv_block() -> None:
    print("[case5] 只有旧式块、没有 CSV 块")
    text = ("Graphics info for pid 1 [pkg]:\nTotal frames rendered: 10\n"
            "50th percentile: 9ms\n")
    res = run_text(text)
    check("c5.rc", res["rc"] == 3, f"rc={res['rc']} (期望 3)")
    check("c5.error_present", bool(res["json"]["framestats"].get("error")),
          f"error={res['json']['framestats'].get('error')}")
    check("c5.legacy_still_parsed", res["json"]["legacy"]["windows"][0]
          ["percentiles_ms"].get("p50") == 9.0, "旧式部分仍应解析出来")


def case6_ms_marker_but_ns_values() -> None:
    print("[case6] 'Profile data in ms:' 标记 + 实际 ns 数值 -> 必须按自洽性选 ns")
    hdr = "Flags,IntendedVsync,Vsync,FrameCompleted,"
    rows = [[0, 3_163_410_000_000, 3_163_410_000_000, 3_163_410_000_000 + int(d * 1e6)]
            for d in DURS_MS]
    text = ("Profile data in ms:\n\nTotal frames rendered: 568\n50th percentile: 22ms\n\n"
            + _csv_block(hdr, rows))
    res = run_text(text)
    fs = res["json"]["framestats"]
    check("c6.units", fs["units"] == "ns->ms",
          f"units={fs['units']} (标记会误导成 ms，必须靠量级自洽纠正)")
    check("c6.p50", abs(fs["stats"]["p50_ms"] - EXP_P50) < 1e-6,
          f"p50={fs['stats']['p50_ms']} (期望 {EXP_P50})")
    check("c6.not_ambiguous", fs["units_decision"]["ambiguous"] is False,
          f"ambiguous={fs['units_decision']['ambiguous']}")


def main() -> int:
    for fn in (case1_old_columns_ms, case2_new_columns_ns_dup_completed, case3_dirty_rows,
               case4_legacy_table, case5_no_csv_block, case6_ms_marker_but_ns_values):
        fn()
        print()
    if FAILS:
        print(f"SELFTEST FAILED: {len(FAILS)} 项 -> {FAILS}")
        return 1
    print("SELFTEST OK: 全部断言通过")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
