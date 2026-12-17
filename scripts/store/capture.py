"""Capture raw store screenshots from a running emulator or device, one set per language.

Usage (from the repo root, with a debug build installed and the demo data in place):
    python scripts/store/capture.py                 # all languages
    python scripts/store/capture.py en-US de-DE     # only these Play folders
    python scripts/store/capture.py --resume        # go on after a stop: skip the finished languages
    python scripts/store/capture.py --device=tablet10 en-US   # a tablet: its own output and camera file

With more than one emulator running, set ANDROID_SERIAL to the one to use, for example emulator-5554.

The emulator camera shows a photo: start the emulator with
    emulator -avd <name> -camera-back imagefile:<repo root>/build/store/camera.jpg
(camera-<device>.jpg with --device). Before each camera screen this script writes the photo for that
screen to that file.

Output: build/store/raw/<play folder>/1.png ... 8.png (raw-<device>/ with --device). Run compose.py
after this.
See scripts/store/README.md for the demo data that the screens need.
"""
import io
import os
import re
import statistics
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

from PIL import Image, ImageOps

PACKAGE = "com.primortex.color"
ACTIVITY = PACKAGE + "/.MainActivity"
HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
RES = os.path.join(ROOT, "app", "src", "main", "res")
# The phone by default; --device=<name> (tablet7, tablet10) keeps another device's files apart.
DEVICE = next((a.split("=", 1)[1] for a in sys.argv[1:] if a.startswith("--device=")), "phone")
SUFFIX = "" if DEVICE == "phone" else "-" + DEVICE
OUT = os.path.join(ROOT, "build", "store", "raw" + SUFFIX)
CAMERA_FILE = os.path.join(ROOT, "build", "store", "camera%s.jpg" % SUFFIX)
DONE_FILE = os.path.join(OUT, "done.txt")  # the languages that this run has finished
DEMO_PALETTE = "Sunset"
DEMO_PHOTO = os.path.join(HERE, "assets", "demo_photo.jpg")
LIME_MACARON = (0.64, 0.344)  # where screenshot 5 picks, as a part of the photo's width and height

# Play folder -> (Android resource folder suffix, locale tag for `cmd locale`)
LOCALES = {
    "en-US": ("", "en-US"), "ar": ("ar", "ar"), "bn-BD": ("bn", "bn"), "cs-CZ": ("cs", "cs"),
    "da-DK": ("da", "da"), "de-DE": ("de", "de"), "el-GR": ("el", "el"), "es-ES": ("es", "es"),
    "fi-FI": ("fi", "fi"), "fil": ("fil", "fil"), "fr-FR": ("fr", "fr"), "hi-IN": ("hi", "hi"),
    "hu-HU": ("hu", "hu"), "id": ("in", "id"), "it-IT": ("it", "it"), "iw-IL": ("iw", "he"),
    "ja-JP": ("ja", "ja"), "ko-KR": ("ko", "ko"), "ms": ("ms", "ms"), "nl-NL": ("nl", "nl"),
    "no-NO": ("nb", "nb"), "pl-PL": ("pl", "pl"), "pt-BR": ("pt", "pt"), "ro": ("ro", "ro"),
    "ru-RU": ("ru", "ru"), "sv-SE": ("sv", "sv"), "th": ("th", "th"), "tr-TR": ("tr", "tr"),
    "uk": ("uk", "uk"), "ur": ("ur", "ur"), "vi": ("vi", "vi"), "zh-CN": ("zh-rCN", "zh-CN"),
    "zh-TW": ("zh-rTW", "zh-TW"),
}


def find_adb():
    sdk = os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT") or os.path.join(
        os.environ.get("LOCALAPPDATA", ""), "Android", "Sdk")
    candidate = os.path.join(sdk, "platform-tools", "adb.exe" if os.name == "nt" else "adb")
    return candidate if os.path.exists(candidate) else "adb"


ADB = [find_adb()] + (["-s", os.environ["ANDROID_SERIAL"]] if os.environ.get("ANDROID_SERIAL") else [])


def adb(*args, raw=False):
    result = subprocess.run(ADB + list(args), capture_output=True)
    return result.stdout if raw else result.stdout.decode("utf-8", "replace")


def shell(command):
    return adb("shell", command)


def strings(folder_suffix):
    """The app's UI strings for one language, as the app shows them."""
    path = os.path.join(RES, "values" + ("-" + folder_suffix if folder_suffix else ""), "strings.xml")
    with open(path, encoding="utf-8-sig") as handle:
        root = ET.parse(handle).getroot()
    return {e.get("name"): (e.text or "").replace("\\'", "'").replace('\\"', '"') for e in root.iter("string")}


def nodes():
    """(text, content description, centre x, centre y) of each node on the screen."""
    shell("uiautomator dump /sdcard/store_ui.xml")
    xml = adb("exec-out", "cat", "/sdcard/store_ui.xml")
    found = []
    for node in re.finditer(r"<node [^>]*?>", xml):
        get = lambda key: (re.search(key + r'="([^"]*)"', node.group(0)) or [None, ""])[1]
        box = [int(n) for n in re.findall(r"\d+", get("bounds"))]
        if len(box) == 4:
            text = get("text").replace("&amp;", "&").replace("&apos;", "'").replace("&quot;", '"')
            desc = get("content-desc").replace("&amp;", "&").replace("&apos;", "'").replace("&quot;", '"')
            found.append((text, desc, (box[0] + box[2]) // 2, (box[1] + box[3]) // 2))
    return found


def tap(x, y, wait=1.5):
    shell("input tap %d %d" % (x, y))
    time.sleep(wait)


def tap_label(label, wait=2.0, last=False):
    """Tap the node whose text or content description is `label`."""
    # The screen dump can come back empty while the camera picture moves: try again
    for _ in range(3):
        matches = [n for n in nodes() if label in (n[0], n[1])]
        if matches:
            break
        time.sleep(1.5)
    if not matches:
        raise SystemExit("Screen has no element with the label %r" % label)
    node = matches[-1] if last else matches[0]
    tap(node[2], node[3], wait)


def screen():
    return Image.open(io.BytesIO(adb("exec-out", "screencap", "-p", raw=True))).convert("RGB")


def density():
    """Pixels per dp."""
    return int(re.findall(r"\d+", shell("wm density"))[-1]) / 160


def blank():
    """True while the screen is one flat color: the splash screen, or a camera with no picture yet."""
    pixels = list(screen().resize((54, 96)).getdata())
    top = max(set(pixels), key=pixels.count)
    # A camera screen with a black picture is 78 % black. The splash screen is almost all one color,
    # but a good screen on a tablet can be 77 % background.
    return pixels.count(top) > (0.7 if max(top) < 12 else 0.9) * len(pixels)


def start(*intent_args, wait=5.0, fresh=True):
    if fresh:
        shell("am force-stop " + PACKAGE)
    shell("am start -n %s %s" % (ACTIVITY, " ".join(intent_args)))
    time.sleep(wait)
    # A slow start once put the splash screen into 14 store screenshots.
    for _ in range(10):
        if not blank():
            return
        time.sleep(2)
    raise SystemExit("The app still shows a blank screen after: am start %s" % " ".join(intent_args))


def shot(folder, number):
    # On a busy machine the app sometimes starts again just before the shot: wait out its splash screen
    for _ in range(10):
        if not blank():
            break
        time.sleep(2)
    path = os.path.join(OUT, folder, "%d.png" % number)
    with open(path, "wb") as handle:
        handle.write(adb("exec-out", "screencap", "-p", raw=True))


def demo_mode(on):
    """A fixed clock, a full battery and no notification icons in the status bar."""
    if not on:
        shell("am broadcast -a com.android.systemui.demo -e command exit")
        return
    shell("settings put global sysui_demo_allowed 1")
    for extras in ("enter", "clock -e hhmm 0900", "battery -e level 100 -e plugged false",
                   "network -e wifi show -e level 4", "network -e mobile hide",
                   "notifications -e visible false"):
        shell("am broadcast -a com.android.systemui.demo -e command " + extras)


def prepare():
    """Put the demo photo where the app can read it, and give the camera permission."""
    adb("push", os.path.join(HERE, "assets", "demo_photo.jpg"), "/data/local/tmp/demo_photo.jpg")
    shell("run-as %s sh -c 'mkdir -p files && cp /data/local/tmp/demo_photo.jpg files/demo_photo.jpg'" % PACKAGE)
    shell("pm grant %s android.permission.CAMERA" % PACKAGE)


def camera_photo(name):
    """Emulator only: show the photo assets/<name> in the camera. The emulator reads CAMERA_FILE
    each time the camera opens, and turns it 90 degrees clockwise, so the file is turned back."""
    os.makedirs(os.path.dirname(CAMERA_FILE), exist_ok=True)
    with Image.open(os.path.join(HERE, "assets", name)) as photo:
        photo.rotate(90, expand=True).save(CAMERA_FILE, quality=92)


def open_first_saved_color(text):
    """Open the details of the first saved color; return the x and y of its Harmonies heading.
    On a large screen the details show next to the list. Starts again when the details do not
    show: once the tap came before the list."""
    for _ in range(3):
        start("-a", PACKAGE + ".action.SAVED_COLORS", wait=4)
        tap_label(text["more_details"], wait=3)
        heading = next(((n[2], n[3]) for n in nodes() if n[0] == text["harmonies"]), None)
        if heading:
            return heading
    raise SystemExit("The color details show no %r heading" % text["harmonies"])


def photo_box(image):
    """Left, top, width and height of the photo on the photo screen. The photo fits in a black area:
    with black at the sides it fills the area's height, otherwise its width."""
    width, height = image.size
    dark = lambda x, y: max(image.getpixel((x, y))) < 12
    left = next(x for x in range(width) if not dark(x, height // 2))
    right = next(x for x in range(width - 1, -1, -1) if not dark(x, height // 2))
    with Image.open(DEMO_PHOTO) as photo:
        shown = (right - left + 1, round((right - left + 1) * photo.height / photo.width))
    if left > 2:
        # Down the black side: the status bar, then the light top bar, then the black area
        side = [dark(left - 2, y) for y in range(height)]
        top = side.index(True, side.index(False))
    else:
        top = next(y for y in range(height // 2, height) if dark(2, y)) - shown[1]
    return left, top, shown[0], shown[1]


def capture(folder):
    suffix, tag = LOCALES[folder]
    text = strings(suffix)
    os.makedirs(os.path.join(OUT, folder), exist_ok=True)
    shell("cmd locale set-app-locales %s --locales %s" % (PACKAGE, tag))
    # The new language can reach the app late and start it again: let that happen before the first screen
    shell("am force-stop " + PACKAGE)
    time.sleep(2)
    photo = "file:///data/user/0/%s/files/demo_photo.jpg" % PACKAGE

    # 1 Live camera: the crosshair is on the armchair
    camera_photo("camera_live.jpg")
    start("-a", PACKAGE + ".action.LIVE_CAMERA", wait=7)
    shot(folder, 1)
    # "Add color" puts this color on top of the recent colors of screenshot 3; then empty the new palette
    tap_label(text["palette_bar_add_color"])
    tap_label(text["palette_bar_clear"])
    # 2 Color details of the first saved color: the color that screenshot 1 picks
    open_first_saved_color(text)
    shot(folder, 2)
    # 3 Home
    start()
    shot(folder, 3)
    # 4 Palette details with the copy menu open
    tap_label(DEMO_PALETTE, wait=3)
    tap_label(text["copy"])
    shot(folder, 4)
    # 5 Photo picking: tap the lime macaron
    start("-a", "android.intent.action.SEND", "-t", "image/jpeg", "--eu", "android.intent.extra.STREAM", photo)
    left, top, width, height = photo_box(screen())
    tap(left + LIME_MACARON[0] * width, top + LIME_MACARON[1] * height)
    shot(folder, 5)
    # 6 Harmonies of the first saved color: scroll slowly until the heading is below the top bar
    x, heading = open_first_saved_color(text)
    below_bar = round(126 * density())
    if heading - below_bar > 20:
        start_y = int(screen().height * 0.875)
        shell("input swipe %d %d %d %d 1500" % (x, start_y, x, start_y - (heading - below_bar)))
        time.sleep(1.5)
    shot(folder, 6)
    # 7 Color slider
    start("-a", PACKAGE + ".action.COLOR_SLIDER", wait=4)
    shot(folder, 7)
    # 8 Color-blind enhancer (Drastic mode) on the fruit market
    camera_photo("camera_colorblind.jpg")
    start()
    tap_label(text["camera"], last=True)
    tap_label(text["color_blind_enhancer"], wait=7)
    shot(folder, 8)


def odd_screenshots():
    """Screenshots that look unlike the same screen in most other languages: a wrong or empty screen."""
    done = [f for f in sorted(os.listdir(OUT)) if os.path.exists(os.path.join(OUT, f, "8.png"))]
    odd = []
    for number in range(1, 9) if len(done) > 4 else ():
        small = {}
        for folder in done:
            with Image.open(os.path.join(OUT, folder, "%d.png" % number)) as image:
                small[folder] = image.convert("L").resize((27, 48))
        median = [statistics.median(column) for column in zip(*(i.getdata() for i in small.values()))]

        def distance(image):
            return sum(abs(a - b) for a, b in zip(image.getdata(), median)) / len(median)

        # A right-to-left screen is the mirror image of the others, but its photo is not.
        distances = {f: min(distance(i), distance(ImageOps.mirror(i))) for f, i in small.items()}
        limit = 4 * statistics.median(distances.values()) + 6
        odd += ["%s/%d.png" % (f, number) for f in done if distances[f] > limit]
    return odd


def main():
    resume = "--resume" in sys.argv
    folders = [a for a in sys.argv[1:] if not a.startswith("--")] or list(LOCALES)
    unknown = [f for f in folders if f not in LOCALES]
    if unknown:
        raise SystemExit("Unknown Play folder: %s" % ", ".join(unknown))
    os.makedirs(OUT, exist_ok=True)
    done = set()
    if resume and os.path.exists(DONE_FILE):
        with open(DONE_FILE) as handle:
            done = set(handle.read().split())
    elif not resume:
        open(DONE_FILE, "w").close()
    prepare()
    demo_mode(True)
    try:
        for folder in folders:
            if folder in done:
                continue
            started = time.time()
            capture(folder)
            with open(DONE_FILE, "a") as handle:
                handle.write(folder + "\n")
            print("%s done in %ds" % (folder, time.time() - started), flush=True)
    finally:
        demo_mode(False)
        shell("cmd locale set-app-locales %s --locales ''" % PACKAGE)
        shell("am force-stop " + PACKAGE)
    odd = odd_screenshots()
    if odd:
        raise SystemExit("Look at these screenshots, they differ from the other languages: " + ", ".join(odd))


if __name__ == "__main__":
    main()
