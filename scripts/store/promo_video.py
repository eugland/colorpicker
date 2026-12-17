"""Record short demos of the app on the emulator and build a 1920 x 1080 promo video from them.

The video is a title card, one scene for each feature (its own caption, background color and
screen recording in a phone frame), and an end card.

Usage (from the repo root, English demo data in place, see README.md):
    python scripts/store/promo_video.py             record on the emulator, then build the video
    python scripts/store/promo_video.py --compose   build the video again from the last recordings

Output: build/store/promo.mp4. Google Play takes a YouTube link, so upload this file to YouTube
and put the link in fastlane/metadata/android/en-US/video.txt.
Needs ffmpeg, Google Chrome and Pillow.
"""
import html
import json
import os
import subprocess
import sys
import tempfile
import time

from PIL import Image, ImageDraw, ImageFilter

import capture
import compose

OUT = os.path.join(capture.ROOT, "build", "store")
RAW = os.path.join(OUT, "promo_raw")
P = capture.PACKAGE
PHOTO = "file:///data/user/0/%s/files/demo_photo.jpg" % P

WIDTH, HEIGHT, FPS = 1920, 1080, 30
# The phone: a dark frame around the recording. The recording gets round corners that fit the frame.
SCREEN_W, SCREEN_H, SCREEN_RADIUS = 414, 920, 46
BEZEL, SHADOW = 14, 70
FRAME_W, FRAME_H = SCREEN_W + 2 * BEZEL, SCREEN_H + 2 * BEZEL
PHONE_Y = (HEIGHT - FRAME_H) // 2
PHONE_X = {"right": 1290, "left": 188}
TEXT_X = {"right": 170, "left": 820}  # the caption is on the other side
CROSS = 0.5  # seconds that two scenes overlap
ICON_SIZE = 240

STYLE = """
<style>
.video { width: 1920px; height: 1080px; position: relative; overflow: hidden; }
.blob { position: absolute; border-radius: 50%%; filter: blur(8px); opacity: .55; }
.text { position: absolute; top: 0; bottom: 0; width: 930px; display: flex; flex-direction: column;
        justify-content: center; gap: 30px; }
.text h1 { font-size: 92px; line-height: 1.1; font-weight: 600; text-wrap: balance; }
.text p { font-size: 46px; line-height: 1.25; opacity: .8; text-wrap: balance; }
.dots { display: flex; gap: 14px; }
.dots i { width: 18px; height: 18px; border-radius: 9px; background: %(cocoa)s; opacity: .22; }
.dots i.on { width: 56px; opacity: 1; }
.card { position: absolute; inset: 0; display: flex; flex-direction: column; align-items: center;
        justify-content: center; gap: 30px; text-align: center; }
.card .icon { width: %(icon)dpx; height: %(icon)dpx; }
.card h1 { font-size: 112px; line-height: 1.1; font-weight: 600; }
.card p { font-size: 50px; opacity: .8; }
</style>
""" % {"cocoa": compose.COCOA, "icon": ICON_SIZE}
BLOBS = ('<div class="blob" style="width:520px;height:520px;left:%dpx;top:-190px;background:%s"></div>'
         '<div class="blob" style="width:420px;height:420px;left:%dpx;top:820px;background:%s"></div>')


# ---------- The demo: one recording for each scene

FOUND = []  # where each tapped button was in the rehearsal, in tap order
RECORDING = False


def tap_label(label, wait):
    """Tap a button by its text. The rehearsal finds the button; the recording taps the same places
    without a search, because a search takes two seconds in which nothing moves."""
    if RECORDING:
        position = FOUND.pop(0)
    else:
        position = next((n[2], n[3]) for n in capture.nodes() if label in (n[0], n[1]))
        FOUND.append(position)
    capture.tap(*position, wait=wait)


def camera():
    time.sleep(1.0)
    tap_label(TEXT["palette_bar_add_color"], 2.0)


def photo():
    for x, y in ((540, 933), (300, 1456), (545, 1310)):
        capture.tap(x, y, wait=0.8)
        tap_label(TEXT["palette_bar_add_color"], 0.7)


def details():
    capture.tap(540, 494, wait=1.8)
    capture.shell("input swipe 540 1900 540 760 1500")
    time.sleep(1.4)


def palettes():
    time.sleep(0.6)
    tap_label(capture.DEMO_PALETTE, 1.8)
    tap_label(TEXT["copy"], 1.6)


def sliders():
    for swipe in ("524 1338 900 1338 900", "880 1533 420 1533 900", "950 1728 600 1728 900"):
        capture.shell("input swipe " + swipe)
        time.sleep(0.4)


TEXT = capture.strings("")
CAPTIONS = json.load(open(os.path.join(compose.HERE, "captions.json"), encoding="utf-8"))["en-US"]
# name, intent that opens the screen, the actions that the video shows, caption, second line, phone side
SCENES = [
    ("camera", ("-a", P + ".action.LIVE_CAMERA"), camera, CAPTIONS[0], "", "right"),
    ("photo", ("-a", "android.intent.action.SEND", "-t", "image/jpeg", "--eu", "android.intent.extra.STREAM", PHOTO),
     photo, CAPTIONS[4], "", "left"),
    ("details", ("-a", P + ".action.SAVED_COLORS"), details, CAPTIONS[1], CAPTIONS[5], "right"),
    ("palettes", (), palettes, CAPTIONS[2], CAPTIONS[3], "left"),
    ("sliders", ("-a", P + ".action.COLOR_SLIDER"), sliders, CAPTIONS[6], "", "right"),
]
TINTS = [compose.TINTS[i] for i in (0, 1, 2, 3, 7)]
ACCENTS = ["#FFB3AB", "#FFD166", "#8ECAE6", "#C3B1E1", "#B8D8B8"]


def record():
    global RECORDING
    os.makedirs(RAW, exist_ok=True)
    capture.prepare()
    capture.camera_photo("camera_live.jpg")
    capture.shell("cmd locale set-app-locales %s --locales en-US" % P)
    capture.demo_mode(True)
    capture.shell("settings put system show_touches 1")  # the video shows where the finger taps
    try:
        for name, intent, actions, *_ in SCENES:
            FOUND.clear()
            RECORDING = False
            capture.start(*intent, wait=3)
            actions()  # rehearsal, not recorded
            RECORDING = True
            capture.start(*intent, wait=3)  # the screen is ready before the recording starts
            on_device = "/sdcard/promo_%s.mp4" % name
            recorder = subprocess.Popen(capture.ADB + ["shell", "screenrecord", "--bit-rate", "12000000",
                                                       "--time-limit", "60", on_device])
            time.sleep(1.2)  # screenrecord needs about a second to start
            try:
                actions()
                time.sleep(0.8)
            finally:
                capture.shell("pkill -INT screenrecord")
                recorder.wait(timeout=30)
            time.sleep(1.5)
            capture.adb("pull", on_device, os.path.join(RAW, name + ".mp4"))
            print("recorded", name, flush=True)
    finally:
        capture.shell("settings put system show_touches 0")
        capture.demo_mode(False)
        capture.shell("cmd locale set-app-locales %s --locales ''" % P)
        capture.shell("am force-stop " + P)


# ---------- The video

def ffmpeg(*args):
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error"] + list(args), check=True)


def seconds(path):
    return float(subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", path],
                                check=True, capture_output=True, text=True).stdout)


def rounded(size, radius):
    """A white rounded rectangle on black, with smooth edges."""
    big = Image.new("L", (size[0] * 4, size[1] * 4), 0)
    ImageDraw.Draw(big).rounded_rectangle((0, 0, big.width - 1, big.height - 1), radius * 4, fill=255)
    return big.resize(size, Image.LANCZOS)


def phone_parts(work):
    """The phone frame with its shadow, and the mask that rounds the corners of the recording."""
    frame = Image.new("RGBA", (FRAME_W + 2 * SHADOW, FRAME_H + 2 * SHADOW), (0, 0, 0, 0))
    body = rounded((FRAME_W, FRAME_H), SCREEN_RADIUS + BEZEL)
    shadow = Image.new("L", frame.size, 0)
    shadow.paste(body.point(lambda value: value * 0.3), (SHADOW, SHADOW + 26))
    frame.paste((59, 42, 34), mask=shadow.filter(ImageFilter.GaussianBlur(26)))
    frame.paste(compose.COCOA, (SHADOW, SHADOW), body)
    frame.save(os.path.join(work, "frame.png"))
    rounded((SCREEN_W, SCREEN_H), SCREEN_RADIUS).save(os.path.join(work, "mask.png"))


def render(body, name, work):
    path = os.path.join(work, name + ".png")
    compose.render(compose.page("en-US", STYLE + body), WIDTH, HEIGHT, path, work)
    return path


def scene_clip(index, work):
    name, _, _, caption, second, side = SCENES[index]
    dots = "".join('<i class="%s"></i>' % ("on" if i == index else "") for i in range(len(SCENES)))
    text_x, accent = TEXT_X[side], ACCENTS[index]
    background = render(
        '<div class="video" style="background:%s">%s<div class="text" style="left:%dpx">'
        '<div class="dots">%s</div><h1>%s</h1>%s</div></div>' % (
            TINTS[index], BLOBS % (text_x + 560, accent, text_x - 260, accent), text_x, dots, html.escape(caption),
            "<p>%s</p>" % html.escape(second) if second else ""), name, work)
    raw = os.path.join(RAW, name + ".mp4")
    length = seconds(raw) - 0.4
    clip = os.path.join(work, name + ".mp4")
    # The phone comes up from below in the first 0.7 seconds.
    ffmpeg("-loop", "1", "-t", str(length), "-i", background,
           "-loop", "1", "-t", str(length), "-i", os.path.join(work, "frame.png"),
           "-loop", "1", "-t", str(length), "-i", os.path.join(work, "mask.png"),
           "-ss", "0.3", "-i", raw,
           "-filter_complex",
           "[3:v]fps=%d,scale=%d:%d,tpad=stop_mode=clone:stop_duration=3,format=rgba[video];"
           "[2:v]format=gray[mask];[video][mask]alphamerge[screen];"
           "[1:v]format=rgba[frame];[frame][screen]overlay=%d:%d:format=auto[phone];"
           "[0:v][phone]overlay=x=%d:y='%d+160*pow(1-min(t/0.7,1),3)':format=auto,format=yuv420p" % (
               FPS, SCREEN_W, SCREEN_H, SHADOW + BEZEL, SHADOW + BEZEL, PHONE_X[side] - SHADOW, PHONE_Y - SHADOW),
           "-t", str(length), "-r", str(FPS), "-c:v", "libx264", "-crf", "16", "-an", clip)
    return clip, length


def card_clip(name, title, line, length, work):
    """Title card or end card: the icon comes in first, then the text."""
    blobs = BLOBS % (1500, ACCENTS[2], 80, ACCENTS[1])
    page = '<div class="video" style="background:#F3EADB">%s<div class="card"><div class="icon"></div>%s</div></div>'
    empty = render(page % (blobs, ""), name + "_empty", work)
    full = render(page % (blobs, "<h1>%s</h1><p>%s</p>" % (html.escape(title), html.escape(line))), name, work)
    icon = os.path.join(work, "icon.png")
    with Image.open(compose.ICON) as image:
        image = image.convert("RGBA").resize((ICON_SIZE, ICON_SIZE), Image.LANCZOS)
        image.putalpha(rounded(image.size, 56))
        image.save(icon)
    # The icon is in the empty box at the top of the column: above the title (112px) and the line (50px).
    icon_y = (HEIGHT - (ICON_SIZE + 30 + 123 + 30 + 62)) // 2
    clip = os.path.join(work, name + ".mp4")
    ffmpeg("-loop", "1", "-t", str(length), "-i", empty, "-loop", "1", "-t", str(length), "-i", full,
           "-loop", "1", "-t", str(length), "-i", icon,
           "-filter_complex",
           "[0:v]fps=%d,format=yuv420p[a];[1:v]fps=%d,format=yuv420p[b];"
           "[a][b]xfade=transition=fade:duration=0.5:offset=0.5[text];"
           "[2:v]fps=%d,format=rgba,fade=t=in:st=0.1:d=0.4:alpha=1[icon];"
           "[text][icon]overlay=x=%d:y='%d+60*pow(1-min(t/0.6,1),3)':format=auto,format=yuv420p" % (
               FPS, FPS, FPS, (WIDTH - ICON_SIZE) // 2, icon_y),
           "-t", str(length), "-r", str(FPS), "-c:v", "libx264", "-crf", "16", "-an", clip)
    return clip, length


def build():
    with open(os.path.join(compose.META, "en-US", "title.txt"), encoding="utf-8") as handle:
        title = handle.read().strip()
    with tempfile.TemporaryDirectory() as work:
        phone_parts(work)
        clips = [card_clip("intro", title, "Pick, capture and save any color", 2.8, work)]
        clips += [scene_clip(index, work) for index in range(len(SCENES))]
        clips.append(card_clip("outro", title, "Free on Google Play", 3.6, work))
        # Join the clips. Scenes slide, the two cards fade.
        inputs, chain, offset, last = [], [], 0.0, "0:v"
        for number, (clip, length) in enumerate(clips):
            inputs += ["-i", clip]
            if number:
                kind = "slideleft" if 1 < number < len(clips) - 1 else "fade"
                chain.append("[%s][%d:v]xfade=transition=%s:duration=%s:offset=%.3f[x%d]" % (
                    last, number, kind, CROSS, offset, number))
                last = "x%d" % number
            offset += length - CROSS
        ffmpeg(*inputs, "-filter_complex", ";".join(chain), "-map", "[%s]" % last, "-c:v", "libx264", "-crf", "20",
               "-pix_fmt", "yuv420p", "-movflags", "+faststart", "-an", os.path.join(OUT, "promo.mp4"))
    print("Wrote %s, %.0f seconds" % (os.path.join(OUT, "promo.mp4"), seconds(os.path.join(OUT, "promo.mp4"))))


if __name__ == "__main__":
    if "--compose" not in sys.argv:
        record()
    build()
