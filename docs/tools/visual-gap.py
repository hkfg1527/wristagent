#!/usr/bin/env python3
"""从**圆屏截图**量底部留白（像素）。

为什么需要它：uiautomator 的 bounds 对"被等比缩放的风格"与视觉位置对不上
（0.0.0.277 实测：ARC 到底时 uiautomator 报距屏底 286px，而截图目视约 160px）。
留白是给人看的，所以就从像素量。

做法：在竖直中线附近取若干列，从上往下扫，找最后一行"明显亮于背景"的像素，
再算它到屏幕底边的距离。圆屏边缘那一圈细描边会被忽略（亮度阈值 + 只取中线±80px）。

用法：
    python docs/tools/visual-gap.py docs/device/v2five/arc-end-true.png
    python docs/tools/visual-gap.py docs/device/v2five/*.png
"""
import sys
from PIL import Image

CENTER = 233
HALF_WINDOW = 80          # 只在中线 ±80px 内取样，避开圆边描边
BRIGHT = 60               # RGB 三通道之和的阈值（纯黑背景约 0..20）


def last_content_row(path):
    im = Image.open(path).convert("RGB")
    w, h = im.size
    px = im.load()
    for y in range(h - 1, -1, -1):
        for x in range(CENTER - HALF_WINDOW, CENTER + HALF_WINDOW):
            r, g, b = px[x, y]
            if r + g + b > BRIGHT:
                return y
    return 0


def main(paths):
    if not paths:
        print("用法: python docs/tools/visual-gap.py <png> [png...]")
        return 1
    for p in paths:
        try:
            y = last_content_row(p)
        except Exception as e:  # noqa: BLE001
            print(f"{p}: 读不了（{e}）")
            continue
        im = Image.open(p)
        gap = im.size[1] - 1 - y
        print(f"{p.split('/')[-1]:32s} 最后内容行 y={y:3d}  底部留白={gap:3d}px")


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
