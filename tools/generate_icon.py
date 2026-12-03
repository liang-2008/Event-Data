"""Generate the Day Monster launcher icon and preview images."""
from pathlib import Path
import math
import random

from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "app" / "src" / "main" / "res"
S = 2048  # supersampled canvas


def px(v):
    return v * S / 108.0


def point(x, y):
    return (px(x), px(y))


def draw_icon(round_icon=False):
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    # 方形底 / 圆形底
    if round_icon:
        d.ellipse((0, 0, S - 1, S - 1), fill=(25, 20, 31, 255))
    else:
        d.rounded_rectangle((0, 0, S - 1, S - 1), radius=px(22), fill=(25, 20, 31, 255))

    # 背景圆形与细网格
    bg = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    bd = ImageDraw.Draw(bg)
    bd.ellipse((px(7), px(7), px(101), px(101)), fill=(36, 28, 44, 255))
    for v in (17, 38, 59, 80):
        bd.line((px(v), 0, px(v), S), fill=(51, 40, 62, 190), width=max(1, int(px(0.45))))
        bd.line((0, px(v), S, px(v)), fill=(51, 40, 62, 190), width=max(1, int(px(0.45))))
    bd.ellipse((px(78), px(12), px(98), px(32)), fill=(201, 244, 92, 45))
    bd.ellipse((px(14), px(76), px(23), px(89)), fill=(109, 92, 124, 130))

    mask = Image.new("L", (S, S), 0)
    md = ImageDraw.Draw(mask)
    if round_icon:
        md.ellipse((0, 0, S - 1, S - 1), fill=255)
    else:
        md.rounded_rectangle((0, 0, S - 1, S - 1), radius=px(22), fill=255)
    img.alpha_composite(Image.composite(bg, Image.new("RGBA", (S, S)), mask))

    # 不规则骨白色的“日历头”
    cx, cy = px(54), px(54)
    rx, ry = px(30), px(32)
    blob = []
    random.seed(7)
    for i in range(180):
        t = 2 * math.pi * i / 180
        wobble = 1.0 + 0.035 * math.sin(3 * t + 0.9) + 0.025 * math.sin(5 * t - 1.4)
        x = cx + rx * math.cos(t) * wobble
        y = cy + ry * math.sin(t) * wobble + px(1)
        blob.append((x, y))
    # 影子
    shadow = [(x + px(1.7), y + px(2.5)) for x, y in blob]
    d.polygon(shadow, fill=(15, 11, 19, 130))
    d.polygon(blob, fill=(239, 228, 210, 255))

    # 下缘的阴影与污渍
    d.arc((cx - rx * 0.78, cy - ry * 0.1, cx + rx * 0.8, cy + ry * 1.18),
          start=30, end=145, fill=(210, 194, 173, 255), width=max(2, int(px(1.3))))
    d.arc((cx - rx * 0.5, cy + ry * 0.45, cx + rx * 0.55, cy + ry * 1.04),
          start=30, end=140, fill=(214, 199, 178, 255), width=max(2, int(px(0.9))))

    # 一只发光的酸橙眼睛
    ex, ey = px(54), px(54)
    erx, ery = px(20), px(13)
    eye = []
    for i in range(70):
        t = math.pi * i / 69
        eye.append((ex - erx + 2 * erx * (i / 69), ey - ery * math.sin(t)))
    for i in range(70, -1, -1):
        t = math.pi * i / 69
        eye.append((ex - erx + 2 * erx * (i / 69), ey + ery * math.sin(t)))
    d.polygon(eye, fill=(201, 244, 92, 255), outline=(23, 20, 27, 255), width=max(2, int(px(1.1))))

    # 瞳孔：一道不太友善的竖缝
    pupil = []
    for i in range(60):
        t = 2 * math.pi * i / 60
        x = ex + px(4.2) * math.cos(t) * (0.7 + 0.3 * abs(math.sin(t)))
        y = ey + px(9.2) * math.sin(t)
        pupil.append((x, y))
    d.polygon(pupil, fill=(23, 20, 27, 255))
    d.ellipse((px(49.2), px(48.3), px(52.7), px(52.1)), fill=(255, 255, 255, 235))

    # 从下边缘滴下来的两点棕色
    drip = [(px(55.5), px(83)), (px(54.6), px(89)), (px(55.6), px(95.5)),
            (px(58.5), px(98.4)), (px(62.0), px(94.5)), (px(61.5), px(89.2)),
            (px(59.2), px(85.5))]
    d.polygon(drip, fill=(138, 90, 53, 255))
    d.ellipse((px(66.7), px(80.5), px(72.2), px(87.7)), fill=(138, 90, 53, 255))

    # 环绕的小色块们
    dots = [
        (82, 33, 4.2, (226, 62, 87)),
        (27, 67, 3.2, (49, 91, 255)),
        (77.5, 72, 3.1, (155, 92, 255)),
        (33.5, 35.5, 2.5, (217, 119, 6)),
    ]
    for x, y, r, color in dots:
        d.ellipse((px(x - r), px(y - r), px(x + r), px(y + r)), fill=(*color, 255))

    # 边缘的刻度和神经质小线条
    tick = (23, 20, 27, 255)
    for a, b in [((25, 44), (21, 42)), ((84, 63), (88, 65)), ((43, 18), (44, 22))]:
        d.line((*point(*a), *point(*b)), fill=tick, width=max(2, int(px(1.1))))

    # 细颗粒，让它像被生活磨过
    noise = Image.effect_noise((S, S), 36).convert("L")
    noise = noise.filter(ImageFilter.GaussianBlur(0.4))
    grain = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    grain.putalpha(noise.point(lambda n: 10 if n > 128 else 0))
    img.alpha_composite(grain)

    return img


def save_sizes(full, round_img):
    sizes = {
        "mipmap-mdpi": 48,
        "mipmap-hdpi": 72,
        "mipmap-xhdpi": 96,
        "mipmap-xxhdpi": 144,
        "mipmap-xxxhdpi": 192,
    }
    for folder, size in sizes.items():
        out = RES / folder
        out.mkdir(parents=True, exist_ok=True)
        full.resize((size, size), Image.LANCZOS).save(out / "ic_launcher.png", optimize=True)
        round_img.resize((size, size), Image.LANCZOS).save(out / "ic_launcher_round.png", optimize=True)


def main():
    full = draw_icon(False)
    round_img = draw_icon(True)
    # 保留一张显示预览
    full.resize((1024, 1024), Image.LANCZOS).save(ROOT / "icon_preview.png", optimize=True)
    round_img.resize((512, 512), Image.LANCZOS).save(ROOT / "icon_round_preview.png", optimize=True)
    save_sizes(full, round_img)
    print("icon generated", full.size)


if __name__ == "__main__":
    main()
