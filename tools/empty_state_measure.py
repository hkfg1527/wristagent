"""量 192dp 圆屏空态：问候卡底边到主球顶边的实际间距（px 与 dp）。

用法: python tools/empty_state_measure.py .dsh-shots/home-fresh.png [density=2.0]
"""
import sys
import cv2
import numpy as np

p = sys.argv[1] if len(sys.argv) > 1 else ".dsh-shots/home-fresh.png"
density = float(sys.argv[2]) if len(sys.argv) > 2 else 2.0

img = cv2.imread(p)
if img is None:
    raise SystemExit("cannot read " + p)
h, w = img.shape[:2]
g = cv2.cvtColor(img, cv2.COLOR_BGR2GRAY).astype(np.int16)

bright = (g > 150).astype(np.uint8)
num, _, stats, _ = cv2.connectedComponentsWithStats(bright, 8)
orb = None
for i in range(1, num):
    x, y, ww, hh, area = stats[i]
    if area > 2000 and abs((x + ww / 2) - w / 2) < 40:
        orb = (int(x), int(y), int(ww), int(hh), int(area))
        break

card_mask = ((g > 8) & (g < 60)).astype(np.uint8)
num2, _, stats2, _ = cv2.connectedComponentsWithStats(card_mask, 8)
card = None
for i in range(1, num2):
    x, y, ww, hh, area = stats2[i]
    if area > 15000 and ww > w * 0.5:
        if card is None or area > card[4]:
            card = (int(x), int(y), int(ww), int(hh), int(area))

print("image %dx%d density=%.2f" % (w, h, density))
if orb:
    print("orb   x=%d y=%d w=%d h=%d area=%d top=%d" % (orb[0], orb[1], orb[2], orb[3], orb[4], orb[1]))
else:
    print("orb   : not found")
if card:
    bottom = card[1] + card[3]
    print("card  x=%d y=%d w=%d h=%d area=%d bottom=%d"
          % (card[0], card[1], card[2], card[3], card[4], bottom))
else:
    print("card  : not found")

if orb and card:
    gap_px = orb[1] - (card[1] + card[3])
    print("gap   %dpx = %.1fdp" % (gap_px, gap_px / density))
