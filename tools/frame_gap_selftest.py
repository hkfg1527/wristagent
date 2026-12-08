#!/usr/bin/env python
"""frame_gap_selftest.py -- frame_gap_check.py 的故障注入自测（可复现）。

为什么需要它：真实录屏永远不会"故意缺帧"，所以必须自己造出反例，证明
  (a) 声明帧数 > 解码帧数 时工具会判 FAIL 而不是静默通过；
  (b) 全静止视频会算出正确的零差异游程；
  (c) 全运动视频不该误报零差异。

用法: python tools/frame_gap_selftest.py [--outdir .dsh-shots/audit/selftest]
退出码: 0 全部断言通过 / 1 有断言失败
"""
from __future__ import annotations

import argparse
import json
import os
import struct
import subprocess
import sys

HERE = os.path.dirname(os.path.abspath(__file__))


def _patch_stts_sample_count(src: str, dst: str, add: int) -> dict:
    """把视频轨 stts 的第一条 sample_count 加大 add，制造"容器声明多于可解码帧"。"""
    data = bytearray(open(src, "rb").read())
    # 定位 moov -> trak -> mdia -> minf -> stbl -> stts 的绝对偏移（只走 box 头，很轻）
    def boxes(buf, start, end):
        off = start
        while off + 8 <= end:
            size = struct.unpack_from(">I", buf, off)[0]
            typ = bytes(buf[off + 4:off + 8])
            hdr = 8
            if size == 1:
                size = struct.unpack_from(">Q", buf, off + 8)[0]
                hdr = 16
            elif size == 0:
                size = end - off
            if size < hdr:
                return
            yield typ, off, off + hdr, off + size
            off += size

    def child(buf, s, e, typ):
        for t, bs, ps, pe in boxes(buf, s, e):
            if t == typ:
                return bs, ps, pe
        return None

    moov = child(data, 0, len(data), b"moov")
    assert moov, "no moov"
    patched = 0
    for t, bs, ps, pe in boxes(data, moov[1], moov[2]):
        if t != b"trak":
            continue
        mdia = child(data, ps, pe, b"mdia")
        if not mdia:
            continue
        minf = child(data, mdia[1], mdia[2], b"minf")
        if not minf:
            continue
        stbl = child(data, minf[1], minf[2], b"stbl")
        if not stbl:
            continue
        stts = child(data, stbl[1], stbl[2], b"stts")
        if not stts:
            continue
        # stts 负载: version/flags(4) entry_count(4) 然后 (sample_count, delta)*
        entry0 = stts[1] + 8
        old = struct.unpack_from(">I", data, entry0)[0]
        struct.pack_into(">I", data, entry0, old + add)
        patched += 1
        break  # 只改视频轨（第一条有 stts 的 trak 就是 vide）
    open(dst, "wb").write(bytes(data))
    return {"patched_traks": patched, "declared_bump": add, "out": dst}


def _make_static(path: str, n: int = 60, size=(128, 128)) -> None:
    import numpy as np
    import cv2
    vw = cv2.VideoWriter(path, cv2.VideoWriter_fourcc(*"mp4v"), 30, size)
    img = np.zeros((size[1], size[0], 3), np.uint8)
    cv2.circle(img, (64, 64), 30, (30, 160, 220), -1)
    cv2.putText(img, "STATIC", (18, 72), cv2.FONT_HERSHEY_SIMPLEX, 0.7, (255, 255, 255), 2)
    for _ in range(n):
        vw.write(img)
    vw.release()


def _make_moving(path: str, n: int = 60, size=(128, 128)) -> None:
    import numpy as np
    import cv2
    vw = cv2.VideoWriter(path, cv2.VideoWriter_fourcc(*"mp4v"), 30, size)
    for i in range(n):
        img = np.zeros((size[1], size[0], 3), np.uint8)
        x = int(6 + (size[0] - 40) * (i / max(1, n - 1)))
        cv2.rectangle(img, (x, 40), (x + 30, 90), (40, 200, 120), -1)
        vw.write(img)
    vw.release()


def run_gap(path: str, extra=()) -> tuple:
    cmd = [sys.executable, os.path.join(HERE, "frame_gap_check.py"), path, "--quiet", *extra]
    p = subprocess.run(cmd, capture_output=True, text=True, encoding="utf-8")
    try:
        doc = json.loads(p.stdout)
    except Exception:
        doc = None
    return p.returncode, doc, p.stderr


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--outdir", default=os.path.join(
        os.path.dirname(HERE), ".dsh-shots", "audit", "selftest"))
    ap.add_argument("--source", default=os.path.join(
        os.path.dirname(HERE), ".dsh-shots", "t1-wings.mp4"))
    args = ap.parse_args()
    outdir = os.path.abspath(args.outdir)
    os.makedirs(outdir, exist_ok=True)
    failures = []

    def check(name, cond, detail):
        print(f"  [{'PASS' if cond else 'FAIL'}] {name}: {detail}")
        if not cond:
            failures.append(name)

    # --- case 1: 全静止视频，应算出 59 个零差异对、最长游程 59
    print("[case1] 合成全静止 60 帧视频 -> 零差异游程")
    static = os.path.join(outdir, "synthetic-static.mp4")
    _make_static(static)
    rc, doc, err = run_gap(static)
    check("static.rc", rc == 0, f"rc={rc} {err.strip()[:120]}")
    if doc:
        s = doc["static_frames"]
        check("static.complete", doc["completeness"]["complete"] is True,
              f"declared={doc['completeness']['declared_samples_container']} "
              f"decoded={doc['completeness']['decoded_frames']}")
        check("static.identical_frames", s["identical_frames"] == 59,
              f"identical_frames={s['identical_frames']} (期望 59)")
        lr = s["longest_identical_run"]
        check("static.longest_run", lr and lr["length"] == 59,
              f"longest_identical_run={lr}")
        check("static.verdict", doc["verdict"] == "PASS", f"verdict={doc['verdict']}")

    # --- case 2: 全运动视频，不该出现零差异帧
    print("[case2] 合成全运动 60 帧视频 -> 不应误报重复帧")
    moving = os.path.join(outdir, "synthetic-moving.mp4")
    _make_moving(moving)
    rc, doc, err = run_gap(moving)
    check("moving.rc", rc == 0, f"rc={rc} {err.strip()[:120]}")
    if doc:
        check("moving.identical_frames", doc["static_frames"]["identical_frames"] == 0,
              f"identical_frames={doc['static_frames']['identical_frames']} (期望 0)")

    # --- case 3: 声明帧数被改大 -> 必须报抽帧不完整 + --strict 退出码 3
    print("[case3] 篡改 stts 让容器声明多 5 帧 -> 必须 FAIL")
    if not os.path.isfile(args.source):
        print(f"  [SKIP] 缺少源文件 {args.source}")
    else:
        broken = os.path.join(outdir, "declared-more-than-decoded.mp4")
        info = _patch_stts_sample_count(args.source, broken, 5)
        print(f"  (注入: {info})")
        rc, doc, err = run_gap(broken)
        check("broken.rc_no_strict", rc == 0, f"默认仍退 0, rc={rc}")
        if doc:
            c = doc["completeness"]
            check("broken.complete_false", c["complete"] is False,
                  f"complete={c['complete']} declared={c['declared_samples_container']} "
                  f"decoded={c['decoded_frames']}")
            check("broken.shortfall", c["shortfall"] == 5, f"shortfall={c['shortfall']} (期望 5)")
            check("broken.verdict", doc["verdict"] == "FAIL", f"verdict={doc['verdict']}")
        rc2, doc2, _ = run_gap(broken, ("--strict",))
        check("broken.rc_strict", rc2 == 3, f"--strict rc={rc2} (期望 3)")

    print()
    if failures:
        print(f"SELFTEST FAILED: {len(failures)} 项 -> {failures}")
        return 1
    print("SELFTEST OK: 全部断言通过")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
