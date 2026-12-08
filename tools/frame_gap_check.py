#!/usr/bin/env python
"""frame_gap_check.py -- 录屏帧完整性自证工具（纯 cv2 + 自写 MP4 容器解析，无需 ffmpeg）。

回答的问题：
  1. 视频"声明"了多少帧？（容器 stts 采样数 + cv2 CAP_PROP_FRAME_COUNT，两个独立来源）
  2. 实际解码出多少帧？差额多少？（差额 != 0 就明确报"抽帧不完整"，不静默通过）
  3. 每帧的 presentation 时间戳是多少？帧间隔是否均匀？
  4. 相邻帧内容差异序列？零差异连续帧最长游程多长（判断画面卡住/重复帧）？

用法:
  python tools/frame_gap_check.py <video.mp4>
  python tools/frame_gap_check.py <video.mp4> --json out.json
  python tools/frame_gap_check.py <video.mp4> --strict          # 不完整时退出码 3
  python tools/frame_gap_check.py <video.mp4> --static-thr 0.5 --changed-thr 8
  python tools/frame_gap_check.py <video.mp4> --quiet          # 只输出 JSON 到 stdout

判据说明（为什么这样判）:
  * 容器 stts 的 sample_count 之和是 ISO-BMFF 里"这个 mp4 一共存了多少个样本"的权威声明，
    比 cv2 的 CAP_PROP_FRAME_COUNT（FFmpeg 由 stts/duration 派生，某些封装下会被估算）更硬。
  * 两个来源独立 → 不一致时必须报警，而不是挑一个信。
  * cv2 解出的每帧 PTS 与容器 stts 累加出的 PTS 逐帧比对：长度与数值都对齐，才说明
    "解码出来的第 i 帧 == 容器里的第 i 个样本"，这才是"没跳帧"的正面证据。
  * Android `screenrecord` 是可变帧率（只在有画面更新时出帧），所以"帧间隔绝对均匀"
    在物理上就不成立；本工具报告实测间隔分布 + 明显空档(> 2x 中位数)，而不是假装均匀。

退出码: 0 正常（含判定为不完整但未加 --strict）；2 无法打开/解码；3 --strict 且不完整。
"""
from __future__ import annotations

import argparse
import hashlib
import json
import os
import platform
import struct
import sys
from typing import Any, Dict, List, Optional, Tuple

TOOL = "frame_gap_check"
TOOL_VERSION = "1.0.0"

# 容器嵌套用到的 box 类型（meta 多 4 字节 version/flags，单独处理）
_CONTAINERS = {b"moov", b"trak", b"mdia", b"minf", b"stbl", b"edts", b"udta", b"dinf"}


# ----------------------------------------------------------------------------- utils
def _utf8_stdio() -> None:
    for stream in (sys.stdout, sys.stderr):
        try:
            stream.reconfigure(encoding="utf-8", errors="replace")  # type: ignore[attr-defined]
        except Exception:
            pass


def _sha256(path: str) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as fh:
        for chunk in iter(lambda: fh.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def _pct(sorted_vals: List[float], p: float) -> float:
    """线性插值百分位（与 numpy.percentile 默认 'linear' 一致）。"""
    if not sorted_vals:
        return float("nan")
    if len(sorted_vals) == 1:
        return float(sorted_vals[0])
    k = (len(sorted_vals) - 1) * (p / 100.0)
    lo = int(k)
    hi = min(lo + 1, len(sorted_vals) - 1)
    frac = k - lo
    return float(sorted_vals[lo] * (1.0 - frac) + sorted_vals[hi] * frac)


def _runs(flags: List[bool]) -> List[Tuple[int, int]]:
    """把布尔序列切成 True 连续段，返回 [(start, end_inclusive), ...]。"""
    out: List[Tuple[int, int]] = []
    start = None
    for i, v in enumerate(flags):
        if v and start is None:
            start = i
        elif not v and start is not None:
            out.append((start, i - 1))
            start = None
    if start is not None:
        out.append((start, len(flags) - 1))
    return out


# ----------------------------------------------------------------------- MP4 container
def _iter_boxes(buf: bytes, start: int, end: int):
    off = start
    while off + 8 <= end:
        size = struct.unpack_from(">I", buf, off)[0]
        typ = buf[off + 4:off + 8]
        hdr = 8
        if size == 1:
            if off + 16 > end:
                return
            size = struct.unpack_from(">Q", buf, off + 8)[0]
            hdr = 16
        elif size == 0:
            size = end - off
        if size < hdr or off + size > end or size <= 0:
            return
        yield typ, off + hdr, off + size
        off += size


def _find_box(buf: bytes, start: int, end: int, typ: bytes) -> Optional[Tuple[int, int]]:
    for t, ps, pe in _iter_boxes(buf, start, end):
        if t == typ:
            return ps, pe
    return None


def _parse_mdhd(buf: bytes, s: int, e: int) -> Optional[Dict[str, Any]]:
    if e - s < 20:
        return None
    ver = buf[s]
    try:
        if ver == 1:
            timescale = struct.unpack_from(">I", buf, s + 20)[0]
            duration = struct.unpack_from(">Q", buf, s + 24)[0]
        else:
            timescale = struct.unpack_from(">I", buf, s + 12)[0]
            duration = struct.unpack_from(">I", buf, s + 16)[0]
    except struct.error:
        return None
    if timescale <= 0:
        return None
    return {"timescale": timescale, "duration_units": duration,
            "duration_s": duration / float(timescale)}


def _parse_hdlr(buf: bytes, s: int, e: int) -> Optional[str]:
    if e - s < 12:
        return None
    return buf[s + 8:s + 12].decode("latin1", "replace")


def _parse_stts(buf: bytes, s: int, e: int) -> Optional[List[Tuple[int, int]]]:
    if e - s < 8:
        return None
    count = struct.unpack_from(">I", buf, s + 4)[0]
    if count > 5_000_000 or s + 8 + count * 8 > e:
        return None
    out = []
    for i in range(count):
        sc, sd = struct.unpack_from(">II", buf, s + 8 + i * 8)
        out.append((int(sc), int(sd)))
    return out


def _parse_ctts(buf: bytes, s: int, e: int) -> Optional[List[Tuple[int, int]]]:
    if e - s < 8:
        return None
    ver = buf[s]
    count = struct.unpack_from(">I", buf, s + 4)[0]
    if count > 5_000_000 or s + 8 + count * 8 > e:
        return None
    fmt = ">Ii" if ver == 1 else ">II"
    out = []
    for i in range(count):
        sc, off = struct.unpack_from(fmt, buf, s + 8 + i * 8)
        out.append((int(sc), int(off)))
    return out


def _parse_stss(buf: bytes, s: int, e: int) -> Optional[List[int]]:
    if e - s < 8:
        return None
    count = struct.unpack_from(">I", buf, s + 4)[0]
    if count > 5_000_000 or s + 8 + count * 4 > e:
        return None
    return [int(struct.unpack_from(">I", buf, s + 8 + i * 4)[0]) for i in range(count)]


def _parse_stsz(buf: bytes, s: int, e: int) -> Optional[Dict[str, Any]]:
    if e - s < 12:
        return None
    sample_size, count = struct.unpack_from(">II", buf, s + 4)
    if count > 5_000_000:
        return None
    if sample_size != 0:
        return {"count": int(count), "constant_size": int(sample_size),
                "total_bytes": int(count) * int(sample_size)}
    if s + 12 + count * 4 > e:
        return None
    total = sum(struct.unpack_from(">I", buf, s + 12 + i * 4)[0] for i in range(count))
    return {"count": int(count), "constant_size": 0, "total_bytes": int(total)}


def _parse_trak(buf: bytes, s: int, e: int) -> Optional[Dict[str, Any]]:
    mdia = _find_box(buf, s, e, b"mdia")
    if not mdia:
        return None
    mdhd = _find_box(buf, mdia[0], mdia[1], b"mdhd")
    hdlr = _find_box(buf, mdia[0], mdia[1], b"hdlr")
    # 注意层级: mdia > minf > stbl。早期版本直接找 mdia>stbl 会拿不到样本表。
    minf = _find_box(buf, mdia[0], mdia[1], b"minf")
    stbl = _find_box(buf, minf[0], minf[1], b"stbl") if minf else None
    if stbl is None:
        stbl = _find_box(buf, mdia[0], mdia[1], b"stbl")  # 兼容非规范封装
    info: Dict[str, Any] = {"handler": None, "timescale": None, "duration_s": None,
                            "samples": None, "deltas": None, "ctts": None,
                            "sync_samples": None, "sizes": None}
    if hdlr:
        info["handler"] = _parse_hdlr(buf, hdlr[0], hdlr[1])
    if mdhd:
        m = _parse_mdhd(buf, mdhd[0], mdhd[1])
        if m:
            info.update(m)
    if not stbl:
        return info
    stts = _find_box(buf, stbl[0], stbl[1], b"stts")
    if not stts:
        return info
    entries = _parse_stts(buf, stts[0], stts[1])
    if entries is None:
        return info
    deltas: List[int] = []
    for sc, sd in entries:
        deltas.extend([sd] * sc)
    info["samples"] = len(deltas)
    info["deltas"] = deltas
    info["stts_entries"] = len(entries)
    ctts = _find_box(buf, stbl[0], stbl[1], b"ctts")
    if ctts:
        info["ctts"] = _parse_ctts(buf, ctts[0], ctts[1])
    stss = _find_box(buf, stbl[0], stbl[1], b"stss")
    if stss:
        info["sync_samples"] = _parse_stss(buf, stss[0], stss[1])
    stsz = _find_box(buf, stbl[0], stbl[1], b"stsz")
    if stsz:
        info["sizes"] = _parse_stsz(buf, stsz[0], stsz[1])
    return info


def parse_mp4_container(path: str) -> Dict[str, Any]:
    """只解析 moov 等元数据（文件头尾各读一块），不读 mdat 负载。"""
    result: Dict[str, Any] = {"parsed": False, "error": None}
    try:
        size = os.path.getsize(path)
        with open(path, "rb") as fh:
            head = fh.read(min(size, 1 << 20))
            moov_range = None
            off = 0
            # 顶层扫描：mdat 可能很大，直接按 box 尺寸跳，不读内容
            while off + 8 <= size:
                fh.seek(off)
                hdr = fh.read(16)
                if len(hdr) < 8:
                    break
                bsize = struct.unpack_from(">I", hdr, 0)[0]
                typ = hdr[4:8]
                hlen = 8
                if bsize == 1:
                    if len(hdr) < 16:
                        break
                    bsize = struct.unpack_from(">Q", hdr, 8)[0]
                    hlen = 16
                elif bsize == 0:
                    bsize = size - off
                if bsize < hlen:
                    break
                if typ == b"moov":
                    moov_range = (off + hlen, off + bsize)
                    break
                off += bsize
            if moov_range is None:
                result["error"] = "no moov box found"
                return result
            fh.seek(moov_range[0])
            moov = fh.read(moov_range[1] - moov_range[0])
        del head
        result["moov_bytes"] = len(moov)
        traks = [p for t, *p in _iter_boxes(moov, 0, len(moov)) if t == b"trak"]
        if not traks:
            result["error"] = "no trak box in moov"
            return result
        parsed = []
        for ts, te in traks:
            trk = _parse_trak(moov, ts, te)
            if trk:
                parsed.append(trk)
        result["track_count"] = len(parsed)
        # 选视频轨：handler == vide；没有就选样本数最多的那条
        video = next((t for t in parsed if t.get("handler") == "vide" and t.get("samples")), None)
        if video is None:
            with_samples = [t for t in parsed if t.get("samples")]
            if with_samples:
                video = max(with_samples, key=lambda t: t["samples"])
        if video is None:
            result["error"] = "no track with stts samples"
            return result
        result.update({
            "parsed": True,
            "handler": video.get("handler"),
            "timescale": video.get("timescale"),
            "duration_s": video.get("duration_s"),
            "declared_samples": video.get("samples"),
            "stts_entries": video.get("stts_entries"),
            "sync_samples": (len(video["sync_samples"]) if video.get("sync_samples") else None),
            "ctts_present": bool(video.get("ctts")),
            "sizes": video.get("sizes"),
            "tracks": [{"handler": t.get("handler"), "samples": t.get("samples"),
                        "timescale": t.get("timescale")} for t in parsed],
        })
        ts_ = video.get("timescale") or 0
        deltas = video.get("deltas") or []
        if ts_ > 0 and deltas:
            # DTS 累加 = ISO-BMFF 的样本起始时间
            dts_u: List[int] = []
            acc = 0
            for d in deltas:
                dts_u.append(acc)
                acc += d
            ctts = video.get("ctts")
            if ctts:
                comp: List[int] = []
                for sc, coff in ctts:
                    comp.extend([coff] * sc)
                if len(comp) == len(dts_u):
                    result["pts_ms"] = [round((d + c) * 1000.0 / ts_, 3)
                                        for d, c in zip(dts_u, comp)]
                else:
                    result["ctts_len_mismatch"] = True
                    result["pts_ms"] = [round(d * 1000.0 / ts_, 3) for d in dts_u]
            else:
                result["pts_ms"] = [round(d * 1000.0 / ts_, 3) for d in dts_u]
            result["delta_ms"] = [round(d * 1000.0 / ts_, 3) for d in deltas]
            result["dts_monotonic"] = all(
                result["pts_ms"][i] >= result["pts_ms"][i - 1]
                for i in range(1, len(result["pts_ms"])))
        return result
    except Exception as exc:  # 容器怪异就让调用方降级，不炸掉
        result["error"] = f"{type(exc).__name__}: {exc}"
        return result


# ------------------------------------------------------------------------------ decode
def decode_frames(path: str, changed_thr: int = 8) -> Dict[str, Any]:
    import cv2  # 局部导入：MP4 解析与解码解耦，便于在无 cv2 环境下单独跑容器分析
    import numpy as np

    cap = cv2.VideoCapture(path)
    if not cap.isOpened():
        raise RuntimeError(f"cv2 cannot open {path}")
    meta = {
        "cv2_version": cv2.__version__,
        "numpy_version": np.__version__,
        "declared_frame_count": float(cap.get(cv2.CAP_PROP_FRAME_COUNT)),
        "declared_fps": float(cap.get(cv2.CAP_PROP_FPS)),
        "width": int(cap.get(cv2.CAP_PROP_FRAME_WIDTH)),
        "height": int(cap.get(cv2.CAP_PROP_FRAME_HEIGHT)),
    }
    pts_cv: List[float] = []
    mean_abs: List[float] = []
    max_abs: List[int] = []
    changed_ratio: List[float] = []
    decoded = 0
    prev = None
    while True:
        ok, frame = cap.read()
        if not ok:
            break
        decoded += 1
        pts_cv.append(round(float(cap.get(cv2.CAP_PROP_POS_MSEC)), 3))
        gray = cv2.cvtColor(frame, cv2.COLOR_BGR2GRAY)
        if prev is not None:
            d = cv2.absdiff(gray, prev)
            mean_abs.append(float(d.mean()))
            max_abs.append(int(d.max()))
            changed_ratio.append(float((d > changed_thr).mean()))
        prev = gray
    cap.release()
    meta.update({"decoded_frames": decoded, "cv2_pts_ms": pts_cv,
                 "mean_abs_diff": mean_abs, "max_abs_diff": max_abs,
                 "changed_pixel_ratio": changed_ratio})
    return meta


# ------------------------------------------------------------------------------ analyse
def analyse(path: str, static_thr: float, changed_thr: int, identical_thr: float,
            max_pts_record: int, min_frames: int = 3) -> Dict[str, Any]:
    cont = parse_mp4_container(path)
    dec = decode_frames(path, changed_thr)
    n = dec["decoded_frames"]
    if n == 0:
        raise RuntimeError("decoded 0 frames (无法解码任何帧)")

    declared_cont = cont.get("declared_samples") or 0
    declared_cv2 = dec["declared_frame_count"]
    pts_cont = cont.get("pts_ms") or []
    pts_cv = dec["cv2_pts_ms"]

    # ---- 帧数下限：1~2 帧的 mp4 在"自洽"上会假通过（declared==decoded），
    # 但它根本没法证明连续性，必须判 FAIL 而不是 PASS。
    too_few = n < max(2, min_frames)

    # ---- 完整性
    shortfall = (declared_cont - n) if declared_cont else None
    complete = None
    if declared_cont:
        complete = (n == declared_cont)
    elif declared_cv2 and declared_cv2 > 0:
        complete = (n == int(round(declared_cv2)))

    # ---- PTS 交叉校验（正面证据：第 i 帧 == 第 i 个样本）
    pts_check: Dict[str, Any] = {"comparable": False}
    if pts_cont and len(pts_cont) == len(pts_cv):
        errs = [abs(a - b) for a, b in zip(pts_cont, pts_cv)]
        pts_check = {
            "comparable": True,
            "frames_compared": len(errs),
            "max_abs_err_ms": round(max(errs), 3),
            "mean_abs_err_ms": round(sum(errs) / len(errs), 4),
            "aligned": max(errs) <= 5.0,
        }
    elif pts_cont:
        pts_check = {"comparable": False, "reason":
                     f"长度不一致 container={len(pts_cont)} decoded={len(pts_cv)}"}

    # ---- 帧间隔
    if len(pts_cv) >= 2:
        dts = [round(pts_cv[i] - pts_cv[i - 1], 3) for i in range(1, len(pts_cv))]
    else:
        dts = []
    s_dts = sorted(dts)
    med = _pct(s_dts, 50) if dts else float("nan")
    iv: Dict[str, Any] = {"count": len(dts)}
    if dts:
        gaps = [(i + 1, d) for i, d in enumerate(dts) if med > 0 and d > 2.0 * med]
        iv.update({
            "min_ms": round(min(dts), 3),
            "p50_ms": round(med, 3),
            "mean_ms": round(sum(dts) / len(dts), 3),
            "p90_ms": round(_pct(s_dts, 90), 3),
            "p99_ms": round(_pct(s_dts, 99), 3),
            "max_ms": round(max(dts), 3),
            "unique_delta_values": len(set(dts)),
            "uniform": len(set(dts)) == 1,
            "jitter_vs_median_ms": round(max(abs(d - med) for d in dts), 3),
            "gap_count_gt_2x_median": len(gaps),
            "gaps": [{"frame_index": g[0], "delta_ms": round(g[1], 3)} for g in gaps[:20]],
            "effective_fps": round(1000.0 / (sum(dts) / len(dts)), 3),
        })
    dur = (pts_cv[-1] - pts_cv[0]) / 1000.0 if n >= 2 else 0.0
    if dur > 0:
        iv["duration_from_pts_s"] = round(dur, 3)
        iv["frames_per_second_overall"] = round((n - 1) / dur, 3)

    # ---- 静止/重复帧
    mean_abs = dec["mean_abs_diff"]
    max_abs = dec["max_abs_diff"]
    chg = dec["changed_pixel_ratio"]
    identical_flags = [m <= identical_thr for m in max_abs]
    static_flags = [m <= static_thr for m in mean_abs]
    id_runs = _runs(identical_flags)
    st_runs = _runs(static_flags)
    longest_id = max(id_runs, key=lambda r: r[1] - r[0]) if id_runs else None
    longest_st = max(st_runs, key=lambda r: r[1] - r[0]) if st_runs else None
    st: Dict[str, Any] = {
        "diff_frames": len(mean_abs),
        "identical_threshold_maxabs": identical_thr,
        "static_threshold_meanabs": static_thr,
        "identical_frames": sum(1 for f in identical_flags if f),
        "static_frames": sum(1 for f in static_flags if f),
        "longest_identical_run": (None if not longest_id else {
            "length": longest_id[1] - longest_id[0] + 1,
            "from_frame": longest_id[0] + 1, "to_frame": longest_id[1] + 1}),
        "longest_static_run": (None if not longest_st else {
            "length": longest_st[1] - longest_st[0] + 1,
            "from_frame": longest_st[0] + 1, "to_frame": longest_st[1] + 1}),
        "identical_runs_total": len(id_runs),
        "static_runs_total": len(st_runs),
        "mean_abs_stats": {
            "min": round(min(mean_abs), 4) if mean_abs else None,
            "p50": round(_pct(sorted(mean_abs), 50), 4) if mean_abs else None,
            "max": round(max(mean_abs), 4) if mean_abs else None,
        },
        "changed_pixel_ratio_stats": {
            "min": round(min(chg), 5) if chg else None,
            "p50": round(_pct(sorted(chg), 50), 5) if chg else None,
            "max": round(max(chg), 5) if chg else None,
        },
    }
    top_runs = sorted(id_runs, key=lambda r: r[1] - r[0], reverse=True)[:5]
    st["top_identical_runs"] = [
        {"from_frame": a + 1, "to_frame": b + 1, "length": b - a + 1} for a, b in top_runs]

    # ---- 判定
    # problems = 硬判据（直接否定"完整抽帧"）；notes = 需要人看的观测项，不等于作弊
    problems: List[str] = []
    notes: List[str] = []
    if complete is False:
        problems.append("COMPLETENESS_FAIL")
    if pts_check.get("comparable") and not pts_check.get("aligned"):
        problems.append("PTS_MISMATCH")
    if too_few:
        problems.append("TOO_FEW_FRAMES")
    if not cont.get("parsed"):
        problems.append("CONTAINER_PARSE_FAILED")
    if declared_cont and n > declared_cont:
        problems.append("DECODED_MORE_THAN_DECLARED")
    if iv.get("gap_count_gt_2x_median"):
        notes.append("LONG_INTERVAL_GAPS")
    if iv.get("count") and not iv.get("uniform"):
        notes.append("VFR_INTERVALS")
    if st["identical_frames"]:
        notes.append("DUPLICATE_FRAMES")
    if ("COMPLETENESS_FAIL" in problems or "PTS_MISMATCH" in problems
            or "TOO_FEW_FRAMES" in problems):
        verdict = "FAIL"
    elif problems:
        verdict = "WARN"
    else:
        verdict = "PASS"

    def _cap(vals: List[float], cap: int) -> Tuple[List[float], bool]:
        return (vals[:cap], len(vals) > cap)

    rec_mean, t1 = _cap(mean_abs, max_pts_record)
    rec_chg, t2 = _cap(chg, max_pts_record)
    rec_pts, t3 = _cap(pts_cv, max_pts_record)

    report: Dict[str, Any] = {
        "tool": {"name": TOOL, "version": TOOL_VERSION},
        "environment": {"python": platform.python_version(), "platform": platform.platform(),
                        "cv2": dec["cv2_version"], "numpy": dec["numpy_version"]},
        "file": {"path": os.path.abspath(path), "bytes": os.path.getsize(path),
                 "sha256": _sha256(path)},
        "args": {"static_thr": static_thr, "changed_thr": changed_thr,
                 "identical_thr": identical_thr},
        "video": {"width": dec["width"], "height": dec["height"],
                  "container": {k: cont.get(k) for k in
                                ("parsed", "error", "handler", "timescale", "duration_s",
                                 "declared_samples", "stts_entries", "sync_samples",
                                 "ctts_present", "track_count", "tracks", "dts_monotonic")},
                  "cv2": {"declared_frame_count": dec["declared_frame_count"],
                          "declared_fps": round(dec["declared_fps"], 4)}},
        "completeness": {
            "declared_samples_container": declared_cont or None,
            "declared_frame_count_cv2": (int(round(declared_cv2)) if declared_cv2 else None),
            "decoded_frames": n,
            "shortfall": shortfall,
            "shortfall_pct": (round(shortfall * 100.0 / declared_cont, 3)
                              if declared_cont else None),
            "complete": complete,
            "min_frames_required": max(2, min_frames),
            "too_few_frames": too_few,
            "pts_cross_check": pts_check,
            "decoded_vs_cv2_count_delta": (int(round(declared_cv2)) - n) if declared_cv2 else None,
        },
        "frame_interval": iv,
        "static_frames": st,
        "series": {
            "cv2_pts_ms": rec_pts,
            "mean_abs_diff": [round(v, 4) for v in rec_mean],
            "changed_pixel_ratio": [round(v, 5) for v in rec_chg],
            "series_truncated": (t1 or t2 or t3),
            "series_cap": max_pts_record,
        },
        "problems": problems,
        "notes": notes,
        "verdict": verdict,
    }
    report["_cont"] = cont
    return report


# -------------------------------------------------------------------------------- print
def _fmt_int(v: Optional[int]) -> str:
    return "n/a" if v is None else f"{v:,}"


def print_summary(r: Dict[str, Any]) -> None:
    c = r["completeness"]
    v = r["video"]
    iv = r["frame_interval"]
    st = r["static_frames"]
    L: List[str] = []
    L.append("=" * 74)
    L.append(f" frame_gap_check v{TOOL_VERSION}  --  录屏帧完整性自证")
    L.append("=" * 74)
    L.append(f" file      : {r['file']['path']}")
    L.append(f" bytes     : {_fmt_int(r['file']['bytes'])}   sha256: {r['file']['sha256'][:16]}...")
    L.append(f" resolution: {v['width']}x{v['height']}")
    cc = v["container"]
    if cc.get("parsed"):
        L.append(f" container : handler={cc['handler']} timescale={cc['timescale']} "
                 f"duration={cc['duration_s']:.3f}s stts_entries={cc['stts_entries']} "
                 f"sync={cc['sync_samples']} ctts={'yes' if cc['ctts_present'] else 'no'}")
    else:
        L.append(f" container : 解析失败 -> {cc.get('error')} "
                 f"(仅用 cv2 计数，声明帧数可信度降低)")
    L.append(f" cv2       : CAP_PROP_FRAME_COUNT={v['cv2']['declared_frame_count']:.0f} "
             f"FPS={v['cv2']['declared_fps']:.2f} (派生值，非真实恒定帧率)")
    L.append(f" decoded   : {c['decoded_frames']} 帧")
    L.append("-" * 74)

    L.append(" [1] 完整性 (是否抽帧完整)")
    decl = c["declared_samples_container"] or c["declared_frame_count_cv2"]
    src = "ISO-BMFF stts 样本数（权威）" if c["declared_samples_container"] else "cv2 计数"
    L.append(f"     声明帧数 {decl} ({src})   实际解码 {c['decoded_frames']}")
    if c.get("too_few_frames"):
        L.append(f"     判定: [FAIL] 只有 {c['decoded_frames']} 帧（要求 >= "
                 f"{c['min_frames_required']}）—— 这么短的视频无法证明'连续抽帧'，"
                 f"多半是 screenrecord 被抢占/立刻退出，请重录")
    elif c["complete"] is True:
        L.append("     判定: OK  差额 0  -> 每一帧都解码出来了")
    elif c["complete"] is False:
        L.append(f"     判定: [FAIL] 抽帧不完整!  差额 {c['shortfall']} 帧 "
                 f"({c['shortfall_pct']}%)")
        L.append(f"            即容器里有 {decl} 帧，只解出 {c['decoded_frames']} 帧，"
                 f"缺 {c['shortfall']} 帧")
    else:
        L.append("     判定: 未知 (拿不到声明帧数)")
    pc = c["pts_cross_check"]
    if pc.get("comparable"):
        L.append(f"     PTS 交叉校验: 容器 stts vs cv2 逐帧比对 {pc['frames_compared']} 帧, "
                 f"最大偏差 {pc['max_abs_err_ms']} ms, 平均 {pc['mean_abs_err_ms']} ms")
        L.append(f"             -> {'帧序 1:1 对齐（没跳帧没重排）' if pc['aligned'] else '[WARN] PTS 不一致，可能有丢帧/重排'}")
    else:
        L.append(f"     PTS 交叉校验: 不可比 -> {pc.get('reason', '无容器 PTS')}")

    L.append(" [2] 帧间隔 (presentation timestamp 分布)")
    if iv.get("count"):
        L.append(f"     间隔 ms: min {iv['min_ms']} / p50 {iv['p50_ms']} / mean {iv['mean_ms']}"
                 f" / p90 {iv['p90_ms']} / p99 {iv['p99_ms']} / max {iv['max_ms']}")
        L.append(f"     不同间隔取值 {iv['unique_delta_values']} 种 -> "
                 f"{'恒定帧率' if iv['uniform'] else '可变帧率(VFR)'}"
                 f"; 相对中位数抖动 ±{iv['jitter_vs_median_ms']} ms")
        L.append(f"     有效帧率 {iv['effective_fps']} fps, 时长 {iv.get('duration_from_pts_s')} s")
        g = iv["gap_count_gt_2x_median"]
        if g:
            L.append(f"     [WARN] 有 {g} 处间隔 > 2x 中位数 (可能的卡顿/掉帧): "
                     + ", ".join(f"帧{g0['frame_index']}@{g0['delta_ms']}ms"
                                 for g0 in iv["gaps"][:8])
                     + (" ..." if g > 8 else ""))
        else:
            L.append("     无 > 2x 中位数的空档 -> 没有明显卡顿/漏帧")
        L.append("     注: Android screenrecord 是可变帧率(仅画面更新时出帧)，"
                 "间隔不均属正常，不是掉帧证据。")
    else:
        L.append("     只有 1 帧，无法算间隔")

    L.append(" [3] 静止/重复帧 (画面是否卡住)")
    L.append(f"     完全零差异帧(maxabs=={st['identical_threshold_maxabs']}): {st['identical_frames']} 帧"
             f" / {st['diff_frames']} 差值对")
    if st["longest_identical_run"]:
        lr = st["longest_identical_run"]
        L.append(f"     零差异连续帧最长游程: {lr['length']} 帧 "
                 f"(帧 {lr['from_frame']}..{lr['to_frame']})")
        if st["top_identical_runs"][:3]:
            L.append("     top 游程: " + ", ".join(
                f"{t['from_frame']}..{t['to_frame']}({t['length']})"
                for t in st["top_identical_runs"][:3]))
    else:
        L.append("     零差异连续帧最长游程: 0 (每帧都有像素变化)")
    L.append(f"     近静止帧(meanabs<={st['static_threshold_meanabs']}): {st['static_frames']} 帧"
             + (f"; 最长游程 {st['longest_static_run']['length']} 帧 "
                f"(帧 {st['longest_static_run']['from_frame']}..{st['longest_static_run']['to_frame']})"
                if st["longest_static_run"] else "; 最长游程 0"))
    m = st["mean_abs_stats"]
    L.append(f"     帧差统计 meanabs: min {m['min']} / p50 {m['p50']} / max {m['max']} (0-255 灰阶)")

    L.append("-" * 74)
    if r["verdict"] == "PASS":
        L.append(" [VERDICT] PASS   声明帧数 == 解码帧数，且 PTS 逐帧 1:1 对齐")
    else:
        L.append(f" [VERDICT] {r['verdict']}   硬问题: {', '.join(r['problems']) or '无'}")
    if r.get("notes"):
        L.append(f"     观测项(不等于作弊，需人工判读): {', '.join(r['notes'])}")
    L.append("=" * 74)
    print("\n".join(L))


# --------------------------------------------------------------------------------- main
def main(argv: Optional[List[str]] = None) -> int:
    _utf8_stdio()
    ap = argparse.ArgumentParser(
        description="mp4 帧完整性自证：声明帧数 vs 解码帧数 vs PTS 对齐 + 帧差序列",
        formatter_class=argparse.RawDescriptionHelpFormatter,
        epilog="退出码: 0 正常 / 2 打不开或解不出帧 / 3 --strict 且抽帧不完整")
    ap.add_argument("video", help="mp4 路径")
    ap.add_argument("--json", dest="json_out", help="把完整 JSON 写到这个路径")
    ap.add_argument("--quiet", action="store_true", help="不打印人类摘要（配合 --json）")
    ap.add_argument("--strict", action="store_true",
                    help="抽帧不完整/PTS 不一致时退出码 3（默认恒为 0，但摘要仍打印 FAIL）")
    ap.add_argument("--static-thr", type=float, default=0.5,
                    help="近静止阈值: 相邻帧灰度平均绝对差 <= 该值 判为静止 (默认 0.5)")
    ap.add_argument("--identical-thr", type=float, default=0.0,
                    help="完全重复阈值: 相邻帧最大像素差 <= 该值 判为完全重复 (默认 0)")
    ap.add_argument("--changed-thr", type=int, default=8,
                    help="变化像素计数阈值: 像素灰度差 > 该值 记为变化 (默认 8)")
    ap.add_argument("--series-cap", type=int, default=5000,
                    help="JSON 里逐帧序列最多记录多少点 (默认 5000)")
    ap.add_argument("--min-frames", type=int, default=3,
                    help="少于这么多帧就判 TOO_FEW_FRAMES/FAIL（1~2 帧无法证明连续性，默认 3）")
    args = ap.parse_args(argv)

    if not os.path.isfile(args.video):
        print(f"error: 文件不存在: {args.video}", file=sys.stderr)
        return 2
    try:
        r = analyse(args.video, args.static_thr, args.changed_thr,
                    args.identical_thr, args.series_cap, args.min_frames)
    except Exception as exc:
        print(f"error: 解析/解码失败: {type(exc).__name__}: {exc}", file=sys.stderr)
        return 2
    r.pop("_cont", None)

    if not args.quiet:
        print_summary(r)
    if args.json_out:
        os.makedirs(os.path.dirname(os.path.abspath(args.json_out)), exist_ok=True)
        with open(args.json_out, "w", encoding="utf-8") as fh:
            json.dump(r, fh, ensure_ascii=False, indent=2)
            fh.write("\n")
        if not args.quiet:
            print(f"[json] {os.path.abspath(args.json_out)}")
    elif args.quiet:
        json.dump(r, sys.stdout, ensure_ascii=False, indent=2)
        sys.stdout.write("\n")

    if args.strict and r["verdict"] == "FAIL":
        return 3
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
