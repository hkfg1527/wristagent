"""把若干已抽出的帧裁切放大拼成一条对照图，用于逐帧核验动效细节。

用法:
  python tools/frame_zoom.py <frames_dir> <ids> <y0> <y1> [scale] [x0:x1] [out]

示例:
  python tools/frame_zoom.py .dsh-shots/v317-frames 26,27,28 210 384 2.4 20:364 .dsh-shots/z1.png
"""
import os
import sys

import cv2
import numpy as np

frames_dir = sys.argv[1]
ids = [int(x) for x in sys.argv[2].split(",")]
y0, y1 = int(sys.argv[3]), int(sys.argv[4])
scale = float(sys.argv[5]) if len(sys.argv) > 5 else 2.0
sel = sys.argv[6] if len(sys.argv) > 6 else "x0"
out = sys.argv[7] if len(sys.argv) > 7 else os.path.join(frames_dir, "zoom.png")

tiles = []
for i in ids:
    path = os.path.join(frames_dir, "f%04d.png" % i)
    img = cv2.imread(path)
    if img is None:
        print("missing", path)
        continue
    if sel == "x0":
        crop = img[y0:y1, :]
    else:
        a, b = [int(v) for v in sel.split(":")]
        crop = img[y0:y1, a:b]
    crop = cv2.resize(crop, None, fx=scale, fy=scale, interpolation=cv2.INTER_NEAREST)
    cv2.putText(crop, str(i), (6, 22), cv2.FONT_HERSHEY_SIMPLEX, 0.7, (0, 255, 0), 2)
    tiles.append(crop)
    tiles.append(np.full((crop.shape[0], 6, 3), 40, np.uint8))

if not tiles:
    raise SystemExit("no frames found")
sheet = np.hstack(tiles[:-1])
cv2.imwrite(out, sheet)
print("wrote", out, sheet.shape)
