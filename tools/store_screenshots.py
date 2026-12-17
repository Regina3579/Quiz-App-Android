#!/usr/bin/env python3
"""
Builds the Google Play phone screenshots (1080 x 1920, 9:16, 24-bit PNG, no
alpha) from real game captures.

1. Capture the game:
       ./gradlew :app:testDebugUnitTest -Pscreenshots --tests '*StoreScreenshotTest*'
   (writes app/build/store-captures/*.png at 1179 x 2556)
2. Add the captions:
       python3 tools/store_screenshots.py
   (writes store/screenshots/01_*.png ... 08_*.png)

Each picture is an unedited capture of the app with a short caption above it.
Captions only describe what the screen shows; every number comes from the
game's data (10 islands, 1,000 level questions, 64 awards).
"""
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent
CAPTURES = ROOT / "app/build/store-captures"
OUT = ROOT / "store/screenshots"
FONT = ROOT / "app/src/main/res/font/nunito_black.ttf"
FONT_SUB = ROOT / "app/src/main/res/font/nunito_bold.ttf"

W, H = 1080, 1920
# (capture, title, subtitle, top colour, bottom colour)
SHOTS = [
    ("map", "Explore 10 Magical Islands", "From Jungle Kingdom to Champion's Summit", "#2E9BD6", "#7C4DDB"),
    ("quiz", "1,000 Fun Trivia Questions", "Animals, space, dinosaurs, science & more", "#6A3FD9", "#D9468F"),
    ("quiz_answered", "Learn Something New", "A \"Did you know?\" fact with every answer", "#1FA67A", "#2E7FD6"),
    ("result", "Win Stars & Gems", "Bonus gems for streaks and perfect rounds", "#F29A1F", "#E0456B"),
    ("mistakes", "Learn From Mistakes", "See the right answers, then try again", "#E2672A", "#B83FC4"),
    ("sticker_book", "Fill Your Sticker Book", "Collect stickers and decorate your pages", "#E0559A", "#8F52E0"),
    ("trophy_room", "Win 64 Trophies & Badges", "Celebrate every step of the adventure", "#C9461F", "#7A2FB8"),
    ("trail", "10 Levels on Every Island", "Get 5 right to open the next level", "#3446C9", "#9A3FD1"),
]


def hex_rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def gradient(top, bottom):
    a, b = hex_rgb(top), hex_rgb(bottom)
    g = Image.new("RGB", (1, H))
    for y in range(H):
        t = y / (H - 1)
        g.putpixel((0, y), tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3)))
    return g.resize((W, H))


def fit_font(draw, text, path, size, max_w):
    while size > 20:
        f = ImageFont.truetype(str(path), size)
        if draw.textlength(text, font=f) <= max_w:
            return f
        size -= 2
    return ImageFont.truetype(str(path), size)


def build(name, title, sub, top, bottom, index):
    canvas = gradient(top, bottom)
    draw = ImageDraw.Draw(canvas)

    # Caption.
    tf = fit_font(draw, title, FONT, 84, W - 110)
    sf = fit_font(draw, sub, FONT_SUB, 44, W - 130)
    ty = 92
    for dx, dy in ((0, 5),):  # soft drop shadow
        draw.text((W / 2 + dx, ty + dy), title, font=tf, fill=(0, 0, 0, 70), anchor="mt")
    draw.text((W / 2, ty), title, font=tf, fill="white", anchor="mt")
    draw.text((W / 2, ty + 112), sub, font=sf, fill=(255, 255, 255), anchor="mt")

    # The capture, whole, with rounded corners, a white rim and a shadow.
    shot = Image.open(CAPTURES / f"{name}.png").convert("RGB")
    top_y, bottom_pad = 300, 56
    sh = H - top_y - bottom_pad
    sw = round(shot.width * sh / shot.height)
    shot = shot.resize((sw, sh), Image.LANCZOS)
    radius, rim = 48, 10
    x = (W - sw) // 2

    shadow = Image.new("L", (W, H), 0)
    ImageDraw.Draw(shadow).rounded_rectangle((x - rim, top_y - rim + 14, x + sw + rim, top_y + sh + rim + 14),
                                             radius + rim, fill=110)
    shadow = shadow.filter(ImageFilter.GaussianBlur(22))
    canvas.paste((20, 10, 40), (0, 0), shadow)

    ImageDraw.Draw(canvas).rounded_rectangle((x - rim, top_y - rim, x + sw + rim, top_y + sh + rim),
                                             radius + rim, fill="white")
    mask = Image.new("L", (sw, sh), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, sw - 1, sh - 1), radius, fill=255)
    canvas.paste(shot, (x, top_y), mask)

    OUT.mkdir(parents=True, exist_ok=True)
    path = OUT / f"{index:02d}_{name}.png"
    canvas.save(path, optimize=True)
    return path


def main():
    for i, (name, title, sub, top, bottom) in enumerate(SHOTS, start=1):
        p = build(name, title, sub, top, bottom, i)
        im = Image.open(p)
        assert im.size == (W, H) and im.mode == "RGB", (p, im.size, im.mode)
        print(f"{p.relative_to(ROOT)}  {im.size[0]}x{im.size[1]}  {p.stat().st_size // 1024} KB")


if __name__ == "__main__":
    main()
