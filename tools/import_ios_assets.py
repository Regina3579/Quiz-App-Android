#!/usr/bin/env python3
"""
Import Quiz Island's artwork, sounds and game data from the iOS repository
into this Android project.

    python3 tools/import_ios_assets.py  /path/to/ios/Quiz

What it does (all names come from docs/android/data/assets.json in the iOS repo,
so they match the Android port guide):

  * Images   -> app/src/main/res/drawable-nodpi/<android_name>.webp
               "nodpi" because every picture is placed at fixed fractions of the
               screen, never at a density-bucketed size.
               Converted to WebP (lossy, quality 90; transparent images keep a
               lossless alpha channel). The 29 images the app never uses are
               skipped. The Timed Challenge icon (1254 px, shown ~70 dp wide) is
               scaled down to 600 px; everything else keeps its full size.
  * Sounds   -> app/src/main/res/raw/
  * Data     -> app/src/main/assets/data/*.json  (questions, hints, stickers, ...)
  * App icon -> adaptive-icon foreground (app/src/main/res/drawable-nodpi/
               ic_launcher_art.webp) plus the 512 px Play Store icon
               (store/play_store_icon_512.png).

Needs Pillow:  python3 -m pip install pillow
"""
import json
import os
import shutil
import sys

from PIL import Image, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__))
PROJECT = os.path.abspath(os.path.join(HERE, ".."))
MAIN = os.path.join(PROJECT, "app", "src", "main")

# Images drawn far smaller than their canvas: (android name -> max edge in px).
DOWNSCALE = {"timed_challenge_icon": 600}

DATA_FILES = ["questions.json", "pro_questions.json", "hints.json",
              "stickers.json", "achievements.json", "game_rules.json"]


def save_webp(src: str, dst: str, max_edge: int | None) -> None:
    im = Image.open(src)
    has_alpha = im.mode in ("RGBA", "LA") or (im.mode == "P" and "transparency" in im.info)
    im = im.convert("RGBA" if has_alpha else "RGB")
    if max_edge and max(im.size) > max_edge:
        scale = max_edge / max(im.size)
        im = im.resize((round(im.width * scale), round(im.height * scale)), Image.LANCZOS)
    if has_alpha:
        im.save(dst, "WEBP", quality=90, alpha_quality=100, method=6)
    else:
        im.save(dst, "WEBP", quality=90, method=6)


def main() -> int:
    if len(sys.argv) != 2:
        print(__doc__)
        return 2
    ios = os.path.abspath(sys.argv[1])
    data_dir = os.path.join(ios, "docs", "android", "data")
    with open(os.path.join(data_dir, "assets.json"), encoding="utf-8") as f:
        catalog = json.load(f)

    drawable = os.path.join(MAIN, "res", "drawable-nodpi")
    raw = os.path.join(MAIN, "res", "raw")
    assets = os.path.join(MAIN, "assets", "data")
    for d in (drawable, raw, assets):
        os.makedirs(d, exist_ok=True)

    unused = set(catalog.get("unreferenced", []))
    copied = 0
    for image in catalog["images"]:
        if image["name"] in unused:
            continue
        src = os.path.join(ios, catalog["assetCatalog"], image["name"] + ".imageset", image["file"])
        name = image["android"]
        save_webp(src, os.path.join(drawable, name + ".webp"), DOWNSCALE.get(name))
        copied += 1

    for sound in catalog["sounds"]:
        shutil.copyfile(os.path.join(ios, sound["file"]),
                        os.path.join(MAIN, sound["android"]))

    for name in DATA_FILES:
        shutil.copyfile(os.path.join(data_dir, name), os.path.join(assets, name))

    # App icon. An adaptive-icon layer is 108 dp, but the launcher shows only
    # the centre 72 dp, cut to its own shape (circle, squircle, ...). So the
    # whole iOS picture goes in that centre 72 dp (288 of 432 px), not across
    # the full layer, or launchers would show only a zoomed-in middle.
    # The iOS art has a thin purple frame with dark rounded corners baked in;
    # trim the outer 3 % so the mask cuts the painting, never the frame.
    # The 72 px margin around it is seen only while the launcher animates the
    # layers, so it holds a soft, enlarged copy of the art instead of a hard edge.
    icon = Image.open(os.path.join(ios, catalog["appIcon"]["file"])).convert("RGB")
    inset = round(icon.width * 0.03)
    art = icon.crop((inset, inset, icon.width - inset, icon.height - inset))
    layer, view = 432, 288
    fg = art.resize((layer, layer), Image.LANCZOS).filter(ImageFilter.GaussianBlur(10))
    fg.paste(art.resize((view, view), Image.LANCZOS), ((layer - view) // 2,) * 2)
    fg.save(os.path.join(drawable, "ic_launcher_art.webp"), "WEBP", quality=95, method=6)
    # Play Store icon: a full 512 px square with no rounded corners or frame,
    # because Play cuts its own corners. Same trimmed art as the launcher.
    store = os.path.join(PROJECT, "store")
    os.makedirs(store, exist_ok=True)
    art.resize((512, 512), Image.LANCZOS).convert("RGBA").save(
        os.path.join(store, "play_store_icon_512.png"), optimize=True)

    print(f"{copied} images -> {drawable}")
    print(f"{len(catalog['sounds'])} sounds -> {raw}")
    print(f"{len(DATA_FILES)} data files -> {assets}")
    print("app icon -> ic_launcher_art.webp + store/play_store_icon_512.png")
    return 0


if __name__ == "__main__":
    sys.exit(main())
