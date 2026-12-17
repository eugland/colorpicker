"""Turn the raw captures into Play Store images: framed screenshots with a caption, and the feature graphic.

Usage (from the repo root, after capture.py):
    python scripts/store/compose.py                 # all languages that have raw captures
    python scripts/store/compose.py en-US de-DE
    python scripts/store/compose.py --device=tablet10 en-US   # from capture.py --device=tablet10

Output, under fastlane/metadata/android/<play folder>/images/:
    phoneScreenshots/1.jpg ... 8.jpg       1080 x 1920
    featureGraphic.jpg                     1024 x 500 (phone run only)
    sevenInchScreenshots/1.jpg ... 8.jpg   1080 x 1920 (--device=tablet7)
    tenInchScreenshots/1.jpg ... 8.jpg     2560 x 1440 (--device=tablet10)

Chrome draws the text, so that every script (Arabic, Hindi, Thai, ...) has the correct shapes.
Needs Google Chrome and Pillow.
"""
import html
import json
import os
import shutil
import subprocess
import sys
import tempfile

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
# Device: raw folder (see capture.py --device), fastlane folder, width and height of one image
DEVICES = {
    "phone": ("raw", "phoneScreenshots", 1080, 1920),
    "tablet7": ("raw-tablet7", "sevenInchScreenshots", 1080, 1920),
    "tablet10": ("raw-tablet10", "tenInchScreenshots", 2560, 1440),
}
DEVICE = next((a.split("=", 1)[1] for a in sys.argv[1:] if a.startswith("--device=")), "phone")
RAW = os.path.join(ROOT, "build", "store", DEVICES[DEVICE][0])
META = os.path.join(ROOT, "fastlane", "metadata", "android")
FONT = os.path.join(ROOT, "app", "src", "main", "res", "font", "fredoka.ttf")
ICON = os.path.join(ROOT, "app", "src", "main", "ic_launcher-playstore.png")
RTL = {"ar", "iw-IL", "ur"}
# One soft background color per screenshot, in the app's own pastel colors.
TINTS = ["#F9D9D2", "#FBE3C2", "#CFE6EE", "#DDD6F3", "#F3EADB", "#FBEFC8", "#D9E6F7", "#D5EAD8"]
COCOA = "#3B2A22"

CHROME_PATHS = [
    os.environ.get("CHROME", ""),
    r"C:\Program Files\Google\Chrome\Application\chrome.exe",
    r"C:\Program Files (x86)\Google\Chrome\Application\chrome.exe",
    "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome",
    shutil.which("google-chrome") or "",
    shutil.which("chromium") or "",
]

CSS = """
@font-face { font-family: Brand; src: url('%(font)s'); }
* { margin: 0; padding: 0; box-sizing: border-box; }
body { font-family: Brand, 'Segoe UI', 'Nirmala UI', 'Leelawadee UI', 'Yu Gothic UI', 'Microsoft YaHei UI',
       'Malgun Gothic', 'Noto Sans', sans-serif; color: %(cocoa)s; display: flex; }
.shot { width: 1080px; height: 1920px; flex: none; position: relative; overflow: hidden; }
.shot h1 { position: absolute; top: 70px; left: 70px; right: 70px; height: 200px; display: flex;
           align-items: center; justify-content: center; text-align: center; font-size: 68px;
           line-height: 1.18; font-weight: 600; text-wrap: balance; }
.phone { position: absolute; left: 50%%; top: 300px; width: 734px; height: 1596px; margin-left: -367px;
         border-radius: 64px; background: %(cocoa)s; padding: 16px;
         box-shadow: 0 30px 60px rgba(59, 42, 34, .28); }
.phone img { width: 702px; height: 1564px; border-radius: 50px; display: block; object-fit: cover; }
.tablet7 .phone { top: 300px; width: 968px; height: 1530px; margin-left: -484px; border-radius: 48px; }
.tablet7 .phone img { width: 936px; height: 1498px; border-radius: 34px; }
.shot.tablet10 { width: 2560px; height: 1440px; }
.tablet10 h1 { top: 50px; left: 200px; right: 200px; font-size: 76px; }
.tablet10 .phone { top: 280px; width: 1728px; height: 1092px; margin-left: -864px; border-radius: 48px; }
.tablet10 .phone img { width: 1696px; height: 1060px; border-radius: 34px; }
.feature { width: 1024px; height: 500px; position: relative; overflow: hidden; background: #F3EADB; }
.feature .text { position: absolute; top: 0; bottom: 0; inset-inline-start: 56px; width: 430px; display: flex;
                 flex-direction: column; justify-content: center; gap: 20px; }
.feature .icon { width: 100px; height: 100px; border-radius: 24px; }
.feature h1 { font-size: 40px; line-height: 1.15; font-weight: 600; text-wrap: balance; }
.feature p { font-size: 25px; line-height: 1.3; opacity: .85; text-wrap: balance; }
.feature .phone { top: 56px; width: 236px; height: 514px; margin-left: 0; padding: 7px; border-radius: 26px; }
.feature .phone img { width: 222px; height: 500px; border-radius: 20px; }
.feature .a { left: auto; inset-inline-end: 262px; transform: rotate(-5deg); top: 92px; }
.feature .b { left: auto; inset-inline-end: 34px; transform: rotate(4deg); }
"""


def url(path):
    return "file:///" + os.path.abspath(path).replace("\\", "/").replace(" ", "%20")


def chrome():
    for path in CHROME_PATHS:
        if path and os.path.exists(path):
            return path
    raise SystemExit("Google Chrome not found. Set the CHROME environment variable to its path.")


def render(page, width, height, out_png, work):
    page_path = os.path.join(work, "page.html")
    with open(page_path, "w", encoding="utf-8") as handle:
        handle.write(page)
    subprocess.run([chrome(), "--headless=new", "--disable-gpu", "--hide-scrollbars",
                    "--force-device-scale-factor=1", "--allow-file-access-from-files",
                    "--user-data-dir=" + os.path.join(work, "profile"),
                    "--window-size=%d,%d" % (width, height), "--screenshot=" + out_png, url(page_path)],
                   check=True, capture_output=True, timeout=180)


def page(folder, body):
    style = CSS % {"font": url(FONT), "cocoa": COCOA}
    # The page itself stays left to right, so that panel 1 is always the leftmost one.
    direction = "rtl" if folder in RTL else "ltr"
    return '<!doctype html><html lang="%s"><meta charset="utf-8"><style>%s</style><body>%s</body></html>' % (
        folder, style, body.replace("<div class=\"shot", "<div dir=\"%s\" class=\"shot" % direction)
                           .replace("<div class=\"feature\"", "<div dir=\"%s\" class=\"feature\"" % direction))


def compose(folder, captions, work):
    raw = os.path.join(RAW, folder)
    images = os.path.join(META, folder, "images")
    _, kind, width, height = DEVICES[DEVICE]
    shots_dir = os.path.join(images, kind)
    os.makedirs(shots_dir, exist_ok=True)

    panels = "".join(
        '<div class="shot %s" style="background:%s"><h1>%s</h1><div class="phone"><img src="%s"></div></div>' % (
            DEVICE, TINTS[i], html.escape(captions[i]), url(os.path.join(raw, "%d.png" % (i + 1))))
        for i in range(8))
    # Eight panels in a row, or two rows of four when one row would be too wide for Chrome
    columns = 8 if width * 8 <= 9000 else 4
    sheet_png = os.path.join(work, "sheet.png")
    render(page(folder, panels).replace("display: flex;", "display: flex; flex-wrap: wrap; width: %dpx;"
                                        % (width * columns), 1),
           width * columns, height * (8 // columns), sheet_png, work)
    with Image.open(sheet_png) as sheet:
        for i in range(8):
            x, y = width * (i % columns), height * (i // columns)
            sheet.crop((x, y, x + width, y + height)).convert("RGB").save(
                os.path.join(shots_dir, "%d.jpg" % (i + 1)), quality=90)
    if DEVICE != "phone":
        return

    with open(os.path.join(META, folder, "title.txt"), encoding="utf-8") as handle:
        title = handle.read().strip()
    feature = ('<div class="feature"><div class="text"><img class="icon" src="%s"><h1>%s</h1><p>%s</p></div>'
               '<div class="phone a"><img src="%s"></div><div class="phone b"><img src="%s"></div></div>') % (
        url(ICON), html.escape(title), html.escape(captions[0]),
        url(os.path.join(raw, "3.png")), url(os.path.join(raw, "5.png")))
    feature_png = os.path.join(work, "feature.png")
    render(page(folder, feature), 1024, 500, feature_png, work)
    with Image.open(feature_png) as image:
        image.convert("RGB").save(os.path.join(images, "featureGraphic.jpg"), quality=92)


def main():
    with open(os.path.join(HERE, "captions.json"), encoding="utf-8") as handle:
        captions = json.load(handle)
    folders = [a for a in sys.argv[1:] if not a.startswith("--")] or sorted(f for f in os.listdir(RAW) if os.path.exists(os.path.join(RAW, f, "8.png")))
    for folder in folders:
        with tempfile.TemporaryDirectory() as work:
            compose(folder, captions[folder], work)
        print(folder, "composed", flush=True)


if __name__ == "__main__":
    main()
