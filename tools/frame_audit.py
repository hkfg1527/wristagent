"""真机录屏逐帧审计工具（无 ffmpeg 环境下的替代方案）。

用法:
  python tools/frame_audit.py extract <video> <outdir> [--max N]
      逐帧导出 PNG（f0000.png...）并生成 contact sheet（contact_sheet.png，每格标注帧号）。
  python tools/frame_audit.py stats <video>
      输出每帧与上一帧的平均像素差，用来判断动画是否连续、总帧数、估算 fps。
  python tools/frame_audit.py sheet <outdir> <start> <end> [cols]
      只对 outdir 中 start..end 帧重新拼一张接触表。

设计取舍：
- 不做任何插帧/抽帧跳步：extract 默认导出全部帧，让"有没有跳帧"可以直接数。
- 帧差用灰度绝对差均值，阈值判定静态/运动段，避免把"画面静止"误读成"掉帧"。
"""
import sys
import os
import cv2
import numpy as np


def read_frames(path):
    cap = cv2.VideoCapture(path)
    if not cap.isOpened():
        raise SystemExit(f"cannot open {path}")
    fps = cap.get(cv2.CAP_PROP_FPS) or 0.0
    frames = []
    while True:
        ok, frame = cap.read()
        if not ok:
            break
        frames.append(frame)
    cap.release()
    return frames, fps


def cmd_extract(path, outdir, max_frames=None):
    os.makedirs(outdir, exist_ok=True)
    frames, fps = read_frames(path)
    n = len(frames)
    if max_frames:
        n = min(n, max_frames)
    for i in range(n):
        cv2.imwrite(os.path.join(outdir, f"f{i:04d}.png"), frames[i])
    print(f"frames={len(frames)} extracted={n} fps={fps:.2f}")
    if n:
        sheet(frames, list(range(n)), os.path.join(outdir, "contact_sheet.png"))


def sheet(frames, indices, out_path, cols=6, cell=192):
    rows = (len(indices) + cols - 1) // cols
    canvas = np.zeros((rows * (cell + 18), cols * cell, 3), np.uint8)
    for k, idx in enumerate(indices):
        img = cv2.resize(frames[idx], (cell, cell), interpolation=cv2.INTER_AREA)
        r, c = divmod(k, cols)
        y = r * (cell + 18)
        x = c * cell
        canvas[y + 18:y + 18 + cell, x:x + cell] = img
        cv2.putText(canvas, str(idx), (x + 4, y + 14),
                    cv2.FONT_HERSHEY_SIMPLEX, 0.45, (0, 255, 255), 1, cv2.LINE_AA)
    cv2.imwrite(out_path, canvas)
    print("sheet:", out_path, canvas.shape)


def cmd_stats(path):
    frames, fps = read_frames(path)
    print(f"frames={len(frames)} fps={fps:.2f} duration={len(frames)/fps:.2f}s" if fps else f"frames={len(frames)}")
    prev = None
    motion = []
    for i, f in enumerate(frames):
        g = cv2.cvtColor(f, cv2.COLOR_BGR2GRAY).astype(np.float32)
        if prev is None:
            d = 0.0
        else:
            d = float(np.mean(np.abs(g - prev)))
        motion.append(d)
        prev = g
    # 运动段（帧差 > 0.6）连续帧统计
    segs = []
    start = None
    for i, d in enumerate(motion):
        moving = d > 0.6
        if moving and start is None:
            start = i
        if not moving and start is not None:
            segs.append((start, i - 1))
            start = None
    if start is not None:
        segs.append((start, len(motion) - 1))
    print("motion segments (start,end,frames):")
    for a, b in segs:
        print(f"  {a}-{b}  {b - a + 1} frames")
    peak = max(motion) if motion else 0
    print(f"peak frame-diff={peak:.2f}  static_frames={sum(1 for d in motion if d <= 0.6)}")
    print("per-frame diff:", " ".join(f"{d:.1f}" for d in motion))


def cmd_sheet(outdir, start, end, cols=6):
    files = sorted(f for f in os.listdir(outdir) if f.startswith("f") and f.endswith(".png"))
    frames = [cv2.imread(os.path.join(outdir, f)) for f in files[start:end + 1]]
    frames = [f for f in frames if f is not None]
    sheet_frames = frames
    _sheet_raw(sheet_frames, list(range(start, start + len(frames))), os.path.join(outdir, f"sheet_{start}_{end}.png"), cols)


def _sheet_raw(frames, indices, out_path, cols=6, cell=192):
    sheet(frames, list(range(len(frames))), out_path, cols)


if __name__ == "__main__":
    cmd = sys.argv[1]
    if cmd == "extract":
        mx = None
        if "--max" in sys.argv:
            mx = int(sys.argv[sys.argv.index("--max") + 1])
        cmd_extract(sys.argv[2], sys.argv[3], mx)
    elif cmd == "stats":
        cmd_stats(sys.argv[2])
    elif cmd == "sheet":
        cmd_sheet(sys.argv[2], int(sys.argv[3]), int(sys.argv[4]),
                  int(sys.argv[5]) if len(sys.argv) > 5 else 6)
    else:
        raise SystemExit(__doc__)
