"""圆屏安全区探针：逐行量出"非背景像素"的左右边界，并和该行的圆弦对比。

用法： python circle-fit-probe.py <png> [--tol 12] [--bg 0,0,0]
输出：每 8 行一条，以及"越界行"清单（内容超出圆弧弦长的行）。
判据来自 docs/HANDOFF.md §5：每屏横竖都不得越过圆屏安全区。
"""
import sys
from PIL import Image

def main() -> int:
    path = sys.argv[1]
    tol = 12
    bg = (0, 0, 0)
    args = sys.argv[2:]
    i = 0
    while i < len(args):
        if args[i] == "--tol":
            tol = int(args[i + 1]); i += 2
        elif args[i] == "--bg":
            bg = tuple(int(v) for v in args[i + 1].split(",")); i += 2
        else:
            i += 1

    img = Image.open(path).convert("RGB")
    w, h = img.size
    px = img.load()

    def is_bg(p):
        return all(abs(p[c] - bg[c]) <= tol for c in range(3))

    rows = []
    for y in range(h):
        left = None
        right = None
        for x in range(w):
            if not is_bg(px[x, y]):
                if left is None:
                    left = x
                right = x
        rows.append((left, right))

    used = [y for y, (l, r) in enumerate(rows) if l is not None]
    print(f"image = {w}x{h}")
    if not used:
        print("整屏没有非背景像素")
        return 0
    print(f"content band = y[{used[0]}..{used[-1]}]  ({len(used)} 行有内容)")
    top_gap = used[0]
    print(f"顶部空白 {top_gap}px，底部空白 {h - 1 - used[-1]}px")

    r = w / 2.0
    worst = []
    for y in used:
        left, right = rows[y]
        dy = y + 0.5 - r
        if abs(dy) >= r:
            continue
        chord_half = (r * r - dy * dy) ** 0.5
        # 该行圆弧内的左右边界
        arc_left = r - chord_half
        arc_right = r + chord_half
        over_left = arc_left - left
        over_right = right - arc_right
        if over_left > 1 or over_right > 1:
            worst.append((y, left, right, round(over_left, 1), round(over_right, 1)))

    print()
    print("=== 每 8 行内容边界 ===")
    for y in used:
        if y % 8:
            continue
        left, right = rows[y]
        dy = y + 0.5 - r
        chord = 0.0 if abs(dy) >= r else 2 * ((r * r - dy * dy) ** 0.5)
        print(f"y={y:3d}  x=[{left:3d}..{right:3d}]  width={right-left+1:3d}  圆弦={chord:6.1f}")

    print()
    if worst:
        print(f"=== 越界行 {len(worst)} 条（内容超出圆弧）===")
        for y, left, right, ol, orr in worst[:40]:
            print(f"y={y:3d}  x=[{left:3d}..{right:3d}]  左超 {ol}  右超 {orr}")
    else:
        print("=== 无越界行：所有非背景像素都在圆内 ===")
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
