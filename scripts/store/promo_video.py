"""Record a short demo of the app on the emulator and build a 1920 x 1080 promo video from it.

Usage (from the repo root, English demo data in place, see README.md):
    python scripts/store/promo_video.py

Output: build/store/promo.mp4. Google Play takes a YouTube link, so upload this file to YouTube
and put the link in fastlane/metadata/android/en-US/video.txt.
Needs ffmpeg, Google Chrome and Pillow.
"""
import html
import os
import subprocess
import tempfile
import time

import capture
import compose

OUT = os.path.join(capture.ROOT, "build", "store")
RAW_ON_DEVICE = "/sdcard/promo_raw.mp4"
P = capture.PACKAGE

PAGE = """
<div style="width:1920px;height:1080px;background:#F3EADB;position:relative;overflow:hidden">
  <div style="position:absolute;left:140px;top:0;bottom:0;width:900px;display:flex;flex-direction:column;
              justify-content:center;gap:34px">
    <img src="%(icon)s" style="width:150px;height:150px;border-radius:36px">
    <h1 style="font-size:84px;line-height:1.1;font-weight:600">%(title)s</h1>
    %(lines)s
  </div>
  <div style="position:absolute;left:1290px;top:50px;width:473px;height:980px;border-radius:52px;
              background:#3B2A22;box-shadow:0 30px 60px rgba(59,42,34,.28)"></div>
</div>
"""
# The video sits inside the dark phone shape of PAGE.
VIDEO_X, VIDEO_Y, VIDEO_W, VIDEO_H = 1304, 64, 445, 952


def demo():
    """The flow that the video shows. Each step stays long enough to read."""
    text = capture.strings("")
    photo = "file:///data/user/0/%s/files/demo_photo.jpg" % P
    capture.start(wait=3.5)
    capture.start("-a", P + ".action.LIVE_CAMERA", wait=4, fresh=False)
    capture.tap_label(text["palette_bar_add_color"], wait=2)
    capture.start("-a", "android.intent.action.SEND", "-t", "image/jpeg", "--eu", "android.intent.extra.STREAM",
                  photo, wait=3, fresh=False)
    for x, y in ((540, 933), (300, 1456), (545, 1310)):
        capture.tap(x, y, wait=1.0)
        capture.tap_label(text["palette_bar_add_color"], wait=1.0)
    time.sleep(1.5)
    capture.start("-a", P + ".action.SAVED_COLORS", wait=2.5, fresh=False)
    capture.tap(540, 494, wait=3)
    capture.shell("input swipe 540 1900 540 760 1200")
    time.sleep(2.5)
    capture.start("-a", P + ".action.COLOR_SLIDER", wait=2.5, fresh=False)
    capture.shell("input swipe 524 1338 900 1338 900")
    time.sleep(2.5)


def main():
    os.makedirs(OUT, exist_ok=True)
    capture.prepare()
    capture.shell("cmd locale set-app-locales %s --locales en-US" % P)
    capture.demo_mode(True)
    recorder = subprocess.Popen(capture.ADB + ["shell", "screenrecord", "--bit-rate", "12000000",
                                               "--time-limit", "120", RAW_ON_DEVICE])
    try:
        time.sleep(1)
        demo()
    finally:
        capture.shell("pkill -INT screenrecord")
        recorder.wait(timeout=30)
        time.sleep(2)
        capture.demo_mode(False)
        capture.shell("cmd locale set-app-locales %s --locales ''" % P)
    raw = os.path.join(OUT, "promo_raw.mp4")
    capture.adb("pull", RAW_ON_DEVICE, raw)

    captions = compose.json.load(open(os.path.join(compose.HERE, "captions.json"), encoding="utf-8"))["en-US"]
    lines = "".join('<p style="font-size:44px;opacity:.85">%s</p>' % html.escape(captions[i]) for i in (0, 1, 4))
    with tempfile.TemporaryDirectory() as work:
        background = os.path.join(work, "background.png")
        compose.render(compose.page("en-US", PAGE % {
            "icon": compose.url(compose.ICON), "title": "Color Picker:<br>Peek &amp; Capture", "lines": lines,
        }), 1920, 1080, background, work)
        # Skip the first seconds (app start), then put the recording on the background.
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-loop", "1", "-i", background, "-ss", "2.5", "-i", raw,
                        "-filter_complex",
                        "[1:v]scale=%d:%d,fps=30[v];[0:v][v]overlay=%d:%d:shortest=1,format=yuv420p" % (
                            VIDEO_W, VIDEO_H, VIDEO_X, VIDEO_Y),
                        "-c:v", "libx264", "-crf", "20", "-movflags", "+faststart", "-an",
                        os.path.join(OUT, "promo.mp4")], check=True)
    print("Wrote", os.path.join(OUT, "promo.mp4"))


if __name__ == "__main__":
    main()
