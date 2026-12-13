"""Capture raw store screenshots from a running emulator or device, one set per language.

Usage (from the repo root, with a debug build installed and the demo data in place):
    python scripts/store/capture.py                 # all languages
    python scripts/store/capture.py en-US de-DE     # only these Play folders
    python scripts/store/capture.py --scene en-US   # also set the emulator camera scene first

Output: build/store/raw/<play folder>/1.png ... 8.png. Run compose.py after this.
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
OUT = os.path.join(ROOT, "build", "store", "raw")
DEMO_PALETTE = "Sunset"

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
    matches = [n for n in nodes() if label in (n[0], n[1])]
    if not matches:
        raise SystemExit("Screen has no element with the label %r" % label)
    node = matches[-1] if last else matches[0]
    tap(node[2], node[3], wait)


def blank():
    """True while the screen is one flat color: the splash screen, or a camera with no picture yet."""
    image = Image.open(io.BytesIO(adb("exec-out", "screencap", "-p", raw=True))).convert("RGB").resize((54, 96))
    pixels = list(image.getdata())
    # A good screen has at most 54 % of one color; a camera screen with a black picture has 78 %.
    return max(pixels.count(color) for color in set(pixels)) > 0.7 * len(pixels)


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


def set_scene():
    """Emulator only: hang the flower poster on the wall of the virtual camera scene and walk to it."""
    adb("emu", "virtualscene-image", "wall", os.path.join(HERE, "assets", "poster.png"))
    macro = os.path.join(os.path.dirname(os.path.dirname(ADB[0])), "emulator", "resources", "macros",
                         "Walk_to_image_room")
    start("-a", PACKAGE + ".action.LIVE_CAMERA", wait=4)
    adb("emu", "automation", "play", macro)
    time.sleep(25)


def capture(folder):
    suffix, tag = LOCALES[folder]
    text = strings(suffix)
    os.makedirs(os.path.join(OUT, folder), exist_ok=True)
    shell("cmd locale set-app-locales %s --locales %s" % (PACKAGE, tag))
    photo = "file:///data/user/0/%s/files/demo_photo.jpg" % PACKAGE

    # 1 Live camera
    start("-a", PACKAGE + ".action.LIVE_CAMERA", wait=7)
    shot(folder, 1)
    # 2 Photo picking: tap a petal of the flower
    start("-a", "android.intent.action.SEND", "-t", "image/jpeg", "--eu", "android.intent.extra.STREAM", photo)
    tap(540, 933)
    shot(folder, 2)
    # 3 Color details, 4 harmonies: the first saved color
    start("-a", PACKAGE + ".action.SAVED_COLORS", wait=4)
    tap(540, 494, wait=3)
    shot(folder, 3)
    shell("input swipe 540 1900 540 760 600")
    time.sleep(1.5)
    shot(folder, 4)
    # 5 Home
    start()
    shot(folder, 5)
    # 6 Palette details with the copy menu open
    tap_label(DEMO_PALETTE, wait=3)
    tap_label(text["copy"])
    shot(folder, 6)
    # 7 Color slider
    start("-a", PACKAGE + ".action.COLOR_SLIDER", wait=4)
    shot(folder, 7)
    # 8 Color-blind enhancer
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
    args = sys.argv[1:]
    scene = "--scene" in args
    folders = [a for a in args if not a.startswith("--")] or list(LOCALES)
    unknown = [f for f in folders if f not in LOCALES]
    if unknown:
        raise SystemExit("Unknown Play folder: %s" % ", ".join(unknown))
    prepare()
    if scene:
        set_scene()
    demo_mode(True)
    try:
        for folder in folders:
            started = time.time()
            capture(folder)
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
