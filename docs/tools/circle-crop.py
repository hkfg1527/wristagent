"""把方形表盘截图裁成圆形（表圈之外不可见，越界内容本来就不在屏上）。

用法：
    python circle-crop.py <输入.png> <输出.png> [--bg 0,0,0] [--feather 1]

- 默认把圆外像素涂成 `--bg`（默认纯黑），便于直接看图与量尺寸；
- `--bg none` 输出带透明通道的 PNG（圆外 alpha=0）；
- `--feather` 是圆边抗锯齿的过渡像素数，0 = 硬边。

判据来源：`docs/HANDOFF.md` §5「每屏横竖都不得越过圆屏安全区」——
圆外的像素在真机上根本看不见，所以验收和看图都应当先裁圆。
"""

import sys

from PIL import Image, ImageDraw


def main() -> int:
    if len(sys.argv) < 3:
        print("usage: circle-crop.py <in.png> <out.png> [--bg r,g,b|none] [--feather N]")
        return 2
    src, dst = sys.argv[1], sys.argv[2]
    bg = "none"
    feather = 1
    args = sys.argv[3:]
    i = 0
    while i < len(args):
        if args[i] == "--bg":
            bg = args[i + 1]
            i += 2
        elif args[i] == "--feather":
            feather = int(args[i + 1])
            i += 2
        else:
            i += 1

    img = Image.open(src).convert("RGBA")
    w, h = img.size
    # 圆形遮罩按较短的边算，保证正圆；表盘是正方形，两者相等
    size = min(w, h)
    scale = 4  # 4 倍超采样，圆边才不锯齿
    mask = Image.new("L", (size * scale, size * scale), 0)
    draw = ImageDraw.Draw(mask)
    inset = feather * scale
    draw.ellipse((inset, inset, size * scale - 1 - inset, size * scale - 1 - inset), fill=255)
    mask = mask.resize((size, size), Image.LANCZOS)

    square = img.crop((0, 0, size, size))
    if bg == "none":
        square.putalpha(mask)
        out = square
    else:
        r, g, b = (int(v) for v in bg.split(","))
        plate = Image.new("RGBA", (size, size), (r, g, b, 255))
        plate.paste(square, (0, 0), mask)
        out = plate

    out.save(dst)
    print(f"{dst}: {size}x{size} 圆形已裁（bg={bg}, feather={feather}）")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
