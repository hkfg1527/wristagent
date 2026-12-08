#!/usr/bin/env python
"""gfx_frame_stats.py -- `dumpsys gfxinfo` 帧时间解析（framestats 百分位 + 旧式汇总交叉验证）。

用法:
  # 1) 解析已有原始文本
  python tools/gfx_frame_stats.py --file raw_framestats.txt
  # 2) 自己调 adb 抓（adb 取 --adb / $env:ADB / PATH）
  python tools/gfx_frame_stats.py --pkg dev.ghr.wristagent --serial 42021RTJWWP97H \
         --save-raw .dsh-shots/t1/framestats.txt --json .dsh-shots/t1/framestats.json
  # 3) stdin
  Get-Content raw.txt -Raw | python tools/gfx_frame_stats.py --file -

三个不写死的地方（都是真机上踩出来的）:

1) 列不按索引，按列名。
   Android 13 的表头是
     Flags,FrameTimelineVsyncId,IntendedVsync,Vsync,InputEventId,...,FrameDeadline,
     FrameStartTime,FrameInterval,...,FrameCompleted,...
   `IntendedVsync` 在第 3 列(idx=2) 而不是第 2 列；老版本才在第 1 列(idx=1)。
   硬编码列索引必然错位。本工具遍历表头取精确名匹配，FrameCompleted 取最后一个，
   IntendedVsync 取该列之前最后一个。

2) 单位不按标记，按自洽性。
   `Profile data in ms:` 这行标签**属于旧式百分位/HISTOGRAM 块，不属于 framestats CSV**。
   同一份 dump 里 CSV 是纳秒、旧式块是毫秒，跟着标记走会把 15ms 算成 1.5e7ms。
   所以对 {ns->ms, ms} 两个候选各算一次中位帧时间，只有落在 0.05..500ms 的才算自洽；
   两个都自洽时按时间戳量级(>=1e10 视为 ns)裁决；都不自洽时明确标 ambiguous。

3) 百分位用线性插值（等价 numpy.percentile 默认 'linear'），并在旧式块里用
   HISTOGRAM 分桶反算做独立复核。

退出码: 0 解析成功 / 2 输入不可用 / 3 找到块但无可用帧行
"""
from __future__ import annotations

import argparse
import hashlib
import json
import os
import platform
import re
import shutil
import subprocess
import sys
import time
from typing import Any, Dict, List, Optional, Tuple

TOOL = "gfx_frame_stats"
TOOL_VERSION = "1.1.0"

DEFAULT_ADB_CANDIDATES = [
    os.environ.get("ADB", ""),
    r"E:\apkkkk\platform-tools\adb.exe",
    r"C:\Android\platform-tools\adb.exe",
]

MILESTONES = ("Vsync", "HandleInputStart", "AnimationStart",
              "PerformTraversalsStart", "DrawStart", "FrameDeadline", "FrameStartTime",
              "SyncQueued", "SyncStart", "IssueDrawCommandsStart", "SwapBuffers",
              "FrameCompleted", "GpuCompleted", "SwapBuffersCompleted",
              "CommandSubmissionCompleted")


# ----------------------------------------------------------------------------- utils
def _utf8_stdio() -> None:
    for stream in (sys.stdout, sys.stderr):
        try:
            stream.reconfigure(encoding="utf-8", errors="replace")  # type: ignore[attr-defined]
        except Exception:
            pass


def pct(sorted_vals: List[float], p: float) -> float:
    """线性插值百分位（等价 numpy.percentile 默认 'linear'）。调用方需先排序。"""
    n = len(sorted_vals)
    if n == 0:
        return float("nan")
    if n == 1:
        return float(sorted_vals[0])
    k = (n - 1) * (p / 100.0)
    lo = int(k)
    hi = min(lo + 1, n - 1)
    return float(sorted_vals[lo] + (sorted_vals[hi] - sorted_vals[lo]) * (k - lo))


def _median(vals: List[float]) -> Optional[float]:
    if not vals:
        return None
    s = sorted(vals)
    n = len(s)
    return float(s[n // 2]) if n % 2 else float((s[n // 2 - 1] + s[n // 2]) / 2.0)


def _r(v: Any, nd: int = 3) -> Optional[float]:
    if v is None:
        return None
    try:
        f = float(v)
    except (TypeError, ValueError):
        return None
    if f != f:
        return None
    return round(f, nd)


# ------------------------------------------------------------------------ adb plumbing
def _resolve_adb(explicit: Optional[str]) -> Optional[str]:
    if explicit:
        return explicit if (os.path.isfile(explicit) or shutil.which(explicit)) else None
    for cand in DEFAULT_ADB_CANDIDATES:
        if cand and (os.path.isfile(cand) or shutil.which(cand)):
            return cand
    return shutil.which("adb")


def _adb_run(adb: str, args: List[str], serial: Optional[str],
             retries: int = 3) -> Tuple[int, str, str]:
    cmd = [adb] + (["-s", serial] if serial else []) + args
    last: Tuple[int, str, str] = (1, "", "")
    bad = ("device offline", "device not found", "no devices/emulators", "error: closed",
           "cannot connect")
    for attempt in range(1, max(1, retries) + 1):
        try:
            p = subprocess.run(cmd, capture_output=True, text=True,
                               encoding="utf-8", errors="replace", timeout=120)
        except subprocess.TimeoutExpired:
            last = (124, "", "adb timeout")
        else:
            low = (p.stdout + p.stderr).lower()
            if p.returncode == 0 and not any(k in low for k in bad):
                return p.returncode, p.stdout, p.stderr
            last = (p.returncode, p.stdout, p.stderr)
        if attempt < retries:
            time.sleep(1.2 * attempt)
    return last


def _pick_serial(adb: str, want: Optional[str]) -> Optional[str]:
    if want:
        return want
    env = os.environ.get("ANDROID_SERIAL")
    if env:
        return env
    rc, out, _ = _adb_run(adb, ["devices"], None, retries=2)
    if rc != 0:
        return None
    alive = [ln.split("\t")[0].strip() for ln in out.splitlines()
             if "\tdevice" in ln and ln.strip()]
    if len(alive) == 1:
        return alive[0]
    if not alive:
        return None
    raise SystemExit(f"error: 检测到多台设备，请用 --serial 指定: {alive}")


def fetch_framestats(pkg: str, adb: Optional[str], serial: Optional[str],
                     retries: int = 3) -> Dict[str, Any]:
    exe = _resolve_adb(adb)
    if not exe:
        raise SystemExit("error: 找不到 adb，用 --adb 指定，或设 $env:ADB")
    ser = _pick_serial(exe, serial)
    rc, out, err = _adb_run(exe, ["shell", "dumpsys", "gfxinfo", pkg, "framestats"], ser, retries)
    if rc != 0:
        raise SystemExit(f"error: adb dumpsys 失败 rc={rc}: {(err or out).strip()[:400]}")
    if "Graphics info for pid" not in out and "PROFILEDATA" not in out:
        raise SystemExit(
            "error: 输出里没有 gfxinfo 内容（app 没在跑 / 包名不对 / 进程从未绘制）。\n"
            f"  adb={exe} serial={ser} pkg={pkg}\n  头部: {out.strip()[:300]}")
    return {"text": out, "adb": exe, "serial": ser,
            "cmd": f"{exe} -s {ser} shell dumpsys gfxinfo {pkg} framestats"}


# -------------------------------------------------------------------- framestats parse
_MARKER = "---PROFILEDATA---"


def _split_blocks(text: str) -> List[List[str]]:
    lines = text.replace("\r\n", "\n").replace("\r", "\n").split("\n")
    blocks: List[List[str]] = []
    i = 0
    while i < len(lines):
        if lines[i].strip() == _MARKER:
            j = i + 1
            cur: List[str] = []
            while j < len(lines) and lines[j].strip() != _MARKER:
                cur.append(lines[j])
                j += 1
            if cur:
                blocks.append(cur)
            i = j + 1
        else:
            i += 1
    return blocks


def _column_indices(names: List[str]) -> Dict[str, Any]:
    def exact(want: str) -> List[int]:
        return [i for i, n in enumerate(names) if n == want]

    iv, fc = exact("IntendedVsync"), exact("FrameCompleted")
    out: Dict[str, Any] = {"intended": None, "completed": None, "method": None}
    if not iv or not fc:
        return out
    c = fc[-1]                      # 最后一个 FrameCompleted
    before = [i for i in iv if i < c]
    if before:                      # 该列之前最后一个 IntendedVsync
        out.update(intended=before[-1], completed=c,
                   method="name: last IntendedVsync before last FrameCompleted")
    else:
        out.update(intended=iv[0], completed=c,
                   method="name: fallback to first IntendedVsync")
    return out


def _decide_units(rows: List[List[float]], ci: int, cc: int) -> Dict[str, Any]:
    """按自洽性判单位；不信任 'Profile data in ms:' 标记（它标的是旧式块）。"""
    probe = _median([abs(v[ci]) for v in rows if len(v) > ci]) or 0.0
    cands = []
    for scale, name in ((1e-6, "ns->ms"), (1.0, "ms")):
        meds = [v[cc] - v[ci] for v in rows
                if len(v) > cc and len(v) > ci and (v[cc] - v[ci]) > 0]
        med = _median(meds)
        if med is None:
            continue
        med_ms = med * scale
        cands.append({"scale": scale, "name": name, "median_ms": med_ms,
                      "median_raw": med, "plausible": 0.05 <= med_ms <= 500.0})
    plausible = [c for c in cands if c["plausible"]]
    if len(plausible) == 1:
        pick, method = plausible[0], "量级自洽（只有 1 个候选给出合理中位帧时间）"
    elif len(plausible) > 1:
        pick = next((c for c in cands if c["name"] == ("ns->ms" if probe > 1e10 else "ms")),
                    plausible[0])
        method = "双候选都合理，按时间戳量级裁决"
    else:
        pick = next((c for c in cands if c["name"] == ("ns->ms" if probe > 1e10 else "ms")),
                    cands[0] if cands else {"scale": 1.0, "name": "ms", "median_ms": None,
                                            "median_raw": None, "plausible": False})
        method = "无可信候选，按时间戳量级猜（结果可能整倍数偏移，见 ambiguous）"
    return {"scale": pick["scale"], "units": pick["name"], "method": method,
            "ambiguous": not plausible,
            "probe_intended_median": _r(probe, 1),
            "candidates": [{"units": c["name"], "median_frame_ms": _r(c["median_ms"]),
                            "plausible": c["plausible"]} for c in cands]}


def parse_framestats(text: str, max_frame_ms: float = 5000.0) -> Dict[str, Any]:
    blocks = _split_blocks(text)
    res: Dict[str, Any] = {
        "blocks_found": len(blocks), "parse_method": None, "columns": None,
        "units": None, "units_decision": None,
        "rows_total": 0, "rows_used": 0,
        "dropped_zero_start": 0, "dropped_nonnumeric": 0, "dropped_out_of_range": 0,
        "frame_ms": [], "milestones": {}, "vsync_ms": None, "vsync_source": None,
        "error": None,
    }
    if not blocks:
        res["error"] = "未找到 ---PROFILEDATA--- 块"
        return res

    block = max(blocks, key=len)
    header: Optional[str] = None
    data_rows: List[str] = []
    for ln in block:
        s = ln.strip()
        if not s:
            continue
        if header is None and "," in s:
            header = s
        else:
            data_rows.append(s)
    if header is None:
        res["error"] = "framestats 块里没有 CSV 表头"
        return res

    names = [c.strip() for c in header.rstrip(",").split(",")]
    idx = _column_indices(names)
    res["columns"] = {"names": names, "intended_index": idx["intended"],
                      "completed_index": idx["completed"]}
    if idx["intended"] is None or idx["completed"] is None:
        res["error"] = f"表头里找不到 IntendedVsync/FrameCompleted；实际列={names}"
        return res
    res["parse_method"] = idx["method"]
    ci, cc = idx["intended"], idx["completed"]

    rows: List[List[float]] = []
    for s in data_rows:
        parts = [p.strip() for p in s.rstrip(",").split(",")]
        if len(parts) <= max(ci, cc):
            res["dropped_nonnumeric"] += 1
            continue
        try:
            vals = [float(p) if p else 0.0 for p in parts]
        except ValueError:
            res["dropped_nonnumeric"] += 1
            continue
        rows.append(vals)
    res["rows_total"] = len(rows) + res["dropped_nonnumeric"]
    if not rows:
        res["error"] = "framestats 块里没有可解析的数值行"
        return res

    ud = _decide_units(rows, ci, cc)
    res["units_decision"] = ud
    res["units"] = ud["units"]
    scale = ud["scale"]

    frame_ms: List[float] = []
    used_rows: List[List[float]] = []
    intended_ms: List[float] = []
    milestone_delta: Dict[str, List[float]] = {}
    frame_interval_raw: List[float] = []
    fi_idx = next((i for i, n in enumerate(names) if n == "FrameInterval"), None)
    for vals in rows:
        a, b = vals[ci], vals[cc]
        if a == 0 and b == 0:
            res["dropped_zero_start"] += 1
            continue
        dur = (b - a) * scale
        if dur <= 0:
            res["dropped_zero_start"] += 1
            continue
        if dur > max_frame_ms:
            res["dropped_out_of_range"] += 1
            continue
        frame_ms.append(dur)
        used_rows.append(vals)
        intended_ms.append(a * scale)
        if fi_idx is not None and len(vals) > fi_idx and vals[fi_idx] > 0:
            frame_interval_raw.append(vals[fi_idx])
        for k, nm in enumerate(names):
            if k >= len(vals) or k == ci or nm not in MILESTONES:
                continue
            milestone_delta.setdefault(nm, []).append((vals[k] - a) * scale)

    res["rows_used"] = len(frame_ms)
    if not frame_ms:
        res["error"] = ("所有帧行都被过滤（0 值或超过 --max-frame-ms "
                        f"{max_frame_ms}）。可能单位判定错了: {ud['method']}")
        res["frame_ms"] = []
        return res

    srt = sorted(frame_ms)
    res["stats"] = {
        "n": len(frame_ms),
        "min_ms": _r(srt[0]),
        "p50_ms": _r(pct(srt, 50)),
        "p90_ms": _r(pct(srt, 90)),
        "p95_ms": _r(pct(srt, 95)),
        "p99_ms": _r(pct(srt, 99)),
        "max_ms": _r(srt[-1]),
        "mean_ms": _r(sum(frame_ms) / len(frame_ms)),
        "gt_16_6_ms": sum(1 for v in frame_ms if v > 16.6),
        "gt_16_6_pct": _r(100.0 * sum(1 for v in frame_ms if v > 16.6) / len(frame_ms), 2),
        "gt_33_ms": sum(1 for v in frame_ms if v > 33.0),
        "gt_33_pct": _r(100.0 * sum(1 for v in frame_ms if v > 33.0) / len(frame_ms), 2),
    }

    # vsync 周期：优先用 FrameInterval 列（设备自己算的），否则用相邻 IntendedVsync 差值
    vsync = _median(frame_interval_raw) if frame_interval_raw else None
    if vsync:
        vsync_ms = vsync * scale
        res["vsync_source"] = "FrameInterval 列中位数（设备自报）"
    else:
        pos = sorted(d for d in (round(intended_ms[i] - intended_ms[i - 1], 4)
                                 for i in range(1, len(intended_ms))) if d > 0.5)
        vsync_ms = pct(pos, 10) if pos else None
        res["vsync_source"] = "相邻 IntendedVsync 正差值 p10（估计值）"
        if pos:
            res["intended_vsync_delta"] = {"p10": _r(pct(pos, 10)), "p50": _r(pct(pos, 50)),
                                           "max": _r(pos[-1]), "count": len(pos)}
    res["vsync_ms"] = _r(vsync_ms)
    if vsync_ms:
        res["stats"]["gt_1_vsync"] = sum(1 for v in frame_ms if v > vsync_ms)
        res["stats"]["gt_1_vsync_pct"] = _r(
            100.0 * res["stats"]["gt_1_vsync"] / len(frame_ms), 2)
        res["stats"]["gt_2_vsync"] = sum(1 for v in frame_ms if v > 2 * vsync_ms)
        res["stats"]["gt_2_vsync_pct"] = _r(
            100.0 * res["stats"]["gt_2_vsync"] / len(frame_ms), 2)

    # 用 FrameDeadline 列做"与 Android 官方 jank 同口径"的判定：
    # Android 允许一个 vsync 的流水线余量，因此 frame > 16.7ms 并不等于 jank；
    # 真正对应 "Number Frame deadline missed" 的是 FrameCompleted > FrameDeadline。
    fd_idx = next((i for i, n in enumerate(names) if n == "FrameDeadline"), None)
    if fd_idx is not None:
        need_i = max(fd_idx, cc, ci)
        checked = [v for v in used_rows if len(v) > need_i]
        if checked:
            miss = sum(1 for v in checked if v[cc] > v[fd_idx])
            res["deadline"] = {
                "column_index": fd_idx,
                "checked": len(checked),
                "missed": miss,
                "missed_pct": _r(100.0 * miss / len(checked), 2),
                "definition": "FrameCompleted > FrameDeadline（与 Android 'Number Frame deadline missed' 同口径）",
            }

    res["milestones"] = {
        k: {"n": len(v), "p50_ms": _r(pct(sorted(v), 50)), "p90_ms": _r(pct(sorted(v), 90))}
        for k, v in milestone_delta.items()
    }
    res["frame_ms"] = frame_ms
    return res


# --------------------------------------------------------------------- legacy parsers
_PCT_LINE = re.compile(r"^\s*(\d{1,2})(?:st|nd|rd|th)\s+percentile:\s*([0-9.]+)\s*ms", re.I)
_GPU_PCT_LINE = re.compile(r"^\s*(\d{1,2})(?:st|nd|rd|th)\s+gpu\s+percentile:\s*([0-9.]+)\s*ms", re.I)
_HIST_LINE = re.compile(r"^\s*(GPU\s+)?HISTOGRAM:\s*(.+)$", re.I)
_HIST_PAIRS = re.compile(r"([0-9.]+)ms=(\d+)")


def parse_histogram_pct(buckets: Dict[float, int], p: float) -> Optional[float]:
    """从 HISTOGRAM 分桶反算百分位（桶上界，最近秩）。"""
    total = sum(buckets.values())
    if total <= 0:
        return None
    need = p / 100.0 * total
    cum = 0
    for edge in sorted(buckets):
        cum += buckets[edge]
        if cum >= need:
            return edge
    return max(buckets)


def parse_legacy_windows(text: str) -> Dict[str, Any]:
    """把旧式块（'Profile data in ms:' 之后那段）按窗口切开，抓百分位/HISTOGRAM/计数。"""
    lines = text.replace("\r\n", "\n").replace("\r", "\n").split("\n")
    starts = [i for i, ln in enumerate(lines) if ln.strip().lower().startswith("profile data in ms")]
    if not starts:
        starts = [-1]
    bounds = starts + [len(lines)]
    windows: List[Dict[str, Any]] = []
    for k in range(len(starts)):
        seg = lines[bounds[k] + 1: bounds[k + 1]]
        if not seg:
            continue
        w: Dict[str, Any] = {"percentiles_ms": {}, "gpu_percentiles_ms": {},
                             "counters": {}, "histogram": {}, "gpu_histogram": {}}
        for ln in seg:
            s = ln.strip()
            if not s:
                continue
            m = _GPU_PCT_LINE.match(ln)
            if m:
                w["gpu_percentiles_ms"][f"p{int(m.group(1))}"] = float(m.group(2))
                continue
            m = _PCT_LINE.match(ln)
            if m:
                w["percentiles_ms"][f"p{int(m.group(1))}"] = float(m.group(2))
                continue
            m = _HIST_LINE.match(ln)
            if m:
                key = "gpu_histogram" if m.group(1) else "histogram"
                for val, cnt in _HIST_PAIRS.findall(m.group(2)):
                    w[key][float(val)] = int(cnt)
                continue
            if s.startswith("Window:"):
                w["window"] = s.split(":", 1)[1].strip()
            elif "\t" in ln and "ViewRootImpl" in ln:
                w["root"] = ln.strip()
            elif s.lower().startswith("total frames rendered:"):
                v = re.findall(r"\d+", s)
                if v:
                    w["counters"]["total_frames_rendered"] = int(v[0])
            elif s.lower().startswith("janky frames (legacy):"):
                m2 = re.search(r"(\d+)\s*\(([0-9.]+)%\)", s)
                if m2:
                    w["counters"]["janky_frames_legacy"] = int(m2.group(1))
            elif s.lower().startswith("janky frames:"):
                m2 = re.search(r"(\d+)\s*\(([0-9.]+)%\)", s)
                if m2:
                    w["counters"]["janky_frames"] = int(m2.group(1))
                    w["counters"]["janky_pct"] = float(m2.group(2))
            else:
                for key, label in (("number_missed_vsync", "number missed vsync"),
                                   ("number_slow_ui_thread", "number slow ui thread"),
                                   ("number_slow_issue_draw", "number slow issue draw commands"),
                                   ("number_frame_deadline_missed", "number frame deadline missed")):
                    if s.lower().startswith(label):
                        v = re.findall(r"\d+", s.split(":", 1)[-1])
                        if v:
                            w["counters"].setdefault(key, int(v[0]))
        # HISTOGRAM 反算复核
        if w["histogram"]:
            w["histogram_total"] = sum(w["histogram"].values())
            w["histogram_pct_from_buckets"] = {
                f"p{p}": parse_histogram_pct(w["histogram"], p) for p in (50, 90, 95, 99)}
            w["histogram_matches_total"] = (
                w["counters"].get("total_frames_rendered") == w["histogram_total"])
            w["histogram_vs_reported"] = {
                k: (None if w["percentiles_ms"].get(k) is None else
                    round(w["histogram_pct_from_buckets"][k] - w["percentiles_ms"][k], 2))
                for k in ("p50", "p90", "p95", "p99")
                if w["histogram_pct_from_buckets"].get(k) is not None}
        if w["percentiles_ms"] or w["counters"] or w["histogram"]:
            windows.append(w)
    return {"windows": windows, "available": bool(windows)}


def parse_legacy_table(text: str) -> Dict[str, Any]:
    """老版本 `dumpsys gfxinfo` 的 Draw/Prepare/Process/Execute 逐帧表（现代设备没有）。"""
    lines = text.replace("\r\n", "\n").split("\n")
    for i, ln in enumerate(lines):
        if re.match(r"^\s*Draw\s+Prepare\s+Process\s+Execute\s*$", ln, re.I):
            rows: List[List[float]] = []
            for sub in lines[i + 1:]:
                s = sub.strip()
                if not s:
                    continue
                parts = s.split()
                if len(parts) != 4:
                    break
                try:
                    rows.append([float(x) for x in parts])
                except ValueError:
                    break
            if not rows:
                continue
            per_col = {}
            for ci, name in enumerate(["Draw", "Prepare", "Process", "Execute"]):
                col = sorted(r[ci] for r in rows)
                per_col[name] = {"p50_ms": _r(pct(col, 50)), "p90_ms": _r(pct(col, 90)),
                                 "mean_ms": _r(sum(col) / len(col))}
            totals = sorted(sum(r) for r in rows)
            return {"available": True, "rows": len(rows), "per_column": per_col,
                    "frame_total_ms": {"p50_ms": _r(pct(totals, 50)),
                                       "p90_ms": _r(pct(totals, 90)),
                                       "mean_ms": _r(sum(totals) / len(totals))},
                    "note": "旧式表单位 ms；frame_total=Draw+Prepare+Process+Execute（CPU 侧）"}
    return {"available": False}


# ---------------------------------------------------------------------------- reporting
def print_report(rep: Dict[str, Any]) -> None:
    W = 74
    L: List[str] = ["=" * W, f" gfx_frame_stats v{TOOL_VERSION}  --  dumpsys gfxinfo 帧时间", "=" * W]
    src = rep["source"]
    L.append(f" source : {src['label']}")
    if src.get("bytes"):
        L.append(f" bytes  : {src['bytes']:,}   sha256: {src.get('sha256', '')[:16]}...")
    if src.get("cmd"):
        L.append(f" cmd    : {src['cmd']}")
    fs = rep["framestats"]
    L.append(f" blocks : {fs['blocks_found']}  行: total={fs['rows_total']} "
             f"used={fs['rows_used']} drop[zero]={fs['dropped_zero_start']} "
             f"drop[nonNum]={fs['dropped_nonnumeric']} drop[range]={fs['dropped_out_of_range']}")
    if fs.get("columns"):
        c = fs["columns"]
        L.append(f" 列映射 : 共 {len(c['names'])} 列  IntendedVsync=col[{c['intended_index']}]  "
                 f"FrameCompleted=col[{c['completed_index']}]")
        L.append(f"          ({fs['parse_method']})")
    ud = fs.get("units_decision") or {}
    if ud:
        L.append(f" 单位   : {ud['units']}  --  {ud['method']}")
        for cand in ud.get("candidates", []):
            L.append(f"          候选 {cand['units']:<8} 中位帧={cand['median_frame_ms']} ms "
                     f"{'<-- 采用' if cand['units'] == ud['units'] else ''}"
                     f"{'' if cand['plausible'] else '  [量级不合理]'}")
        if ud.get("ambiguous"):
            L.append("          [WARN] 单位不确定，数值可能整倍数偏移")
    if fs.get("error"):
        L.append(f" [ERROR] {fs['error']}")

    st = fs.get("stats")
    if st:
        L.append("")
        L.append(" [1] framestats 逐帧：INTENDED_VSYNC -> FRAME_COMPLETED")
        L.append("     指标          ms")
        L.append("     " + "-" * 40)
        for k, v in (("帧数 n", st["n"]), ("p50 (中位)", st["p50_ms"]), ("p90", st["p90_ms"]),
                     ("p95", st["p95_ms"]), ("p99", st["p99_ms"]), ("mean", st["mean_ms"]),
                     ("min", st["min_ms"]), ("max", st["max_ms"])):
            L.append(f"     {k:<14} {v}")
        L.append("     " + "-" * 40)
        L.append(f"     >16.6ms : {st['gt_16_6_pct']}%  ({st['gt_16_6_ms']}/{st['n']})"
                 "   [注意: 这不是 Android 的 Janky 口径, 见下]")
        dl = fs.get("deadline")
        if dl:
            L.append(f"     超 deadline: {dl['missed_pct']}%  ({dl['missed']}/{dl['checked']})"
                     "   <-- 与 Android 'Frame deadline missed' 同口径")
        L.append(f"     >33.0ms : {st['gt_33_pct']}%  ({st['gt_33_ms']}/{st['n']})")
        L.append(f"     vsync   : {fs['vsync_ms']} ms  ({fs['vsync_source']})")
        if "gt_1_vsync_pct" in st:
            L.append(f"     >1xvsync: {st['gt_1_vsync_pct']}%  ({st['gt_1_vsync']}/{st['n']})"
                     f"    >2xvsync: {st['gt_2_vsync_pct']}% ({st['gt_2_vsync']}/{st['n']})")
        ms = fs.get("milestones") or {}
        if ms:
            L.append("")
            L.append("     里程碑（相对 IntendedVsync，p50 / p90 ms）")
            for k in MILESTONES:
                if k in ms and ms[k]["p50_ms"] is not None:
                    L.append(f"       {k:<26} {ms[k]['p50_ms']:>9} / {ms[k]['p90_ms']:>9}")

    lg = rep["legacy"]
    L.append("")
    L.append(" [2] 交叉验证：旧式 dumpsys gfxinfo 汇总")
    if not lg.get("available"):
        L.append("     无（文本里没有 'Profile data in ms:' 旧式块）")
    for wi, w in enumerate(lg.get("windows", [])):
        title = w.get("window") or w.get("root") or f"窗口#{wi}"
        L.append(f"     窗口: {title}")
        cnt = w.get("counters", {})
        bits = []
        if "total_frames_rendered" in cnt:
            bits.append(f"Total frames={cnt['total_frames_rendered']}")
        if "janky_frames" in cnt:
            bits.append(f"Janky={cnt['janky_frames']}({cnt.get('janky_pct')}%)")
        if "number_frame_deadline_missed" in cnt:
            bits.append(f"DeadlineMissed={cnt['number_frame_deadline_missed']}")
        if bits:
            L.append("       " + "  ".join(bits))
        if w.get("percentiles_ms"):
            L.append("       报告百分位: " + "  ".join(
                f"{k}={v}ms" for k, v in sorted(w["percentiles_ms"].items())))
            if st:
                deltas = []
                for k in ("p50", "p90", "p95", "p99"):
                    if k in w["percentiles_ms"] and st.get(f"{k}_ms") is not None:
                        d = round(st[f"{k}_ms"] - w["percentiles_ms"][k], 2)
                        deltas.append(f"{k} {d:+}")
                if deltas:
                    L.append("       framestats 减旧式: " + "  ".join(deltas) + " ms")
        if w.get("histogram"):
            hp = w.get("histogram_pct_from_buckets", {})
            L.append(f"       HISTOGRAM 反算: " + "  ".join(
                f"{k}={v}ms" for k, v in hp.items())
                + f"  (分桶合计={w.get('histogram_total')}, "
                  f"与 Total 一致={w.get('histogram_matches_total')})")
            L.append("       -> " + ("分桶反算与报告的整数百分位一致（解析可信）"
                                     if all(abs(v or 0) <= 1 for v in
                                            w.get("histogram_vs_reported", {}).values())
                                     else f"反算差值: {w.get('histogram_vs_reported')}"))
        if w.get("gpu_percentiles_ms"):
            L.append("       GPU 百分位: " + "  ".join(
                f"{k}={v}ms" for k, v in sorted(w["gpu_percentiles_ms"].items())))
    tb = rep["legacy_table"]
    if tb.get("available"):
        L.append(f"     [逐帧表] Draw/Prepare/Process/Execute 共 {tb['rows']} 行")
        for k, v in tb["per_column"].items():
            L.append(f"       {k:<8} p50={v['p50_ms']:>7}  p90={v['p90_ms']:>7}  "
                     f"mean={v['mean_ms']:>7} ms")
        ft = tb["frame_total_ms"]
        L.append(f"       CPU 合计 p50={ft['p50_ms']} p90={ft['p90_ms']} mean={ft['mean_ms']} ms")
    else:
        L.append("     [逐帧表] 无（现代 Android 不再打印 Draw/Prepare/Process/Execute 逐帧表）")

    # 口径提示
    if st:
        tf = None
        for w in lg.get("windows", []):
            if w.get("counters", {}).get("total_frames_rendered"):
                tf = w["counters"]["total_frames_rendered"]
        L.append("")
        L.append(" [3] 口径说明（必须连同数字一起引用）")
        L.append(f"     framestats 只有最近 {st['n']} 帧（进程内环形缓冲，固定上限）"
                 + (f"；旧式统计覆盖进程启动以来 {tf} 帧。" if tf else "。"))
        if tf and st["n"] <= tf * 1.3:
            L.append("     两个窗口基本重合（录制前刚 reset 过），旧式百分位可当独立复核。")
        else:
            L.append("     framestats 只保留最近 N 帧（进程内固定环形缓冲，上限 120）；"
                     "差额是缓冲截断，不是丢帧。")
            L.append("     两个窗口不同，旧式百分位与 framestats 精算本来就不相等，"
                     "不作为互相验证，只作量级复核。")
    L.append("")
    L.append(" [RESULT] " + ("OK" if st else "INCOMPLETE"))
    L.append("=" * W)
    print("\n".join(L))


# --------------------------------------------------------------------------------- main
def main(argv: Optional[List[str]] = None) -> int:
    _utf8_stdio()
    ap = argparse.ArgumentParser(
        description="解析 dumpsys gfxinfo framestats 帧时间百分位（按列名 + 单位自洽判定）")
    ap.add_argument("--file", help="原始文本文件；'-' 表示 stdin")
    ap.add_argument("--pkg", help="包名；给了就自己调 adb 抓 framestats")
    ap.add_argument("--serial", help="adb serial（默认 $env:ANDROID_SERIAL 或唯一在线设备）")
    ap.add_argument("--adb", help="adb 路径（默认 $env:ADB 或 PATH）")
    ap.add_argument("--retries", type=int, default=3, help="adb 失败重试次数 (默认 3)")
    ap.add_argument("--save-raw", help="把抓到的原始文本另存（可复现用）")
    ap.add_argument("--json", dest="json_out", help="JSON 输出路径")
    ap.add_argument("--max-frame-ms", type=float, default=5000.0,
                    help="超过该值的帧行判异常丢弃（默认 5000ms）")
    ap.add_argument("--quiet", action="store_true", help="不打印人类摘要")
    args = ap.parse_args(argv)

    meta: Dict[str, Any] = {}
    if args.pkg:
        got = fetch_framestats(args.pkg, args.adb, args.serial, args.retries)
        text = got["text"]
        meta = {"label": f"adb dumpsys gfxinfo {args.pkg} framestats",
                "cmd": got["cmd"], "adb": got["adb"], "serial": got["serial"]}
        if args.save_raw:
            os.makedirs(os.path.dirname(os.path.abspath(args.save_raw)), exist_ok=True)
            with open(args.save_raw, "w", encoding="utf-8", newline="\n") as fh:
                fh.write(text)
    elif args.file:
        if args.file == "-":
            text = sys.stdin.read()
            meta = {"label": "<stdin>"}
        else:
            if not os.path.isfile(args.file):
                print(f"error: 文件不存在: {args.file}", file=sys.stderr)
                return 2
            with open(args.file, "r", encoding="utf-8", errors="replace") as fh:
                text = fh.read()
            meta = {"label": os.path.abspath(args.file), "bytes": os.path.getsize(args.file),
                    "sha256": hashlib.sha256(text.encode("utf-8", "replace")).hexdigest()}
    else:
        print("error: 需要 --file <raw.txt> 或 --pkg <包名>", file=sys.stderr)
        return 2

    fs = parse_framestats(text, args.max_frame_ms)
    rep: Dict[str, Any] = {
        "tool": {"name": TOOL, "version": TOOL_VERSION},
        "environment": {"python": platform.python_version(), "platform": platform.platform()},
        "source": meta,
        "framestats": fs,
        "legacy": parse_legacy_windows(text),
        "legacy_table": parse_legacy_table(text),
    }
    if len(fs.get("frame_ms") or []) > 2000:
        rep["framestats"]["frame_ms_truncated_from"] = len(fs["frame_ms"])
        fs["frame_ms"] = [round(v, 3) for v in fs["frame_ms"][:2000]]
    else:
        fs["frame_ms"] = [round(v, 3) for v in fs.get("frame_ms", [])]

    if not args.quiet:
        print_report(rep)
    if args.json_out:
        os.makedirs(os.path.dirname(os.path.abspath(args.json_out)), exist_ok=True)
        with open(args.json_out, "w", encoding="utf-8") as fh:
            json.dump(rep, fh, ensure_ascii=False, indent=2)
            fh.write("\n")
        if not args.quiet:
            print(f"[json] {os.path.abspath(args.json_out)}")
    if fs.get("error") or not fs.get("stats"):
        return 3
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
