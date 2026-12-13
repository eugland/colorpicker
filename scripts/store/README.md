# Store listing images

These scripts make the Google Play images from the real app: eight phone screenshots with a
caption and one feature graphic for each language, and one promo video.

| Script | What it does | Output |
| --- | --- | --- |
| `capture.py` | Drives a debug build with `adb` and takes eight raw screenshots in each language. | `build/store/raw/<play folder>/1.png` … `8.png` |
| `compose.py` | Puts each raw screenshot in a phone frame with its caption. Makes the feature graphic. | `fastlane/metadata/android/<play folder>/images/` |
| `promo_video.py` | Records a short demo (English) for each scene and builds a 1920 × 1080 video. `--compose` builds it again from the last recordings. | `build/store/promo.mp4` |

`captions.json` holds the eight captions for each language. Its keys are the Play folder names.

## What you need

- An emulator (or device) that runs, with a **debug** build installed: `./gradlew :app:installDebug`.
  The scripts use `run-as`, which only works on a debug build.
- Python 3 with Pillow, Google Chrome, and `ffmpeg` (video only).
- Android 13 or later on the emulator. The scripts change the app language with
  `cmd locale set-app-locales`, and the color-blind enhancer screen needs Android 13.
- If more than one device is connected, set `ANDROID_SERIAL`.

## Demo data

The screenshots show the data that is in the app. Put it there one time, by hand, in English:

1. Save a few colors (open a color and tap the heart). The first saved color is the one that
   screenshots 3 and 4 show.
2. Make two or three palettes. One of them must have the name `Sunset`
   (`DEMO_PALETTE` in `capture.py`); screenshot 6 opens it.

The scripts copy `assets/demo_photo.jpg` into the app's private folder and open it through the
share intent, so the photo screen needs no setup.

## Run

```
python scripts/store/capture.py --scene        # all languages, about one minute each
python scripts/store/compose.py
python scripts/store/promo_video.py
```

Give Play folder names to do only some languages: `python scripts/store/capture.py en-US ja-JP`.

When it ends, `capture.py` compares each screenshot with the same screen in the other languages and
stops with a list of the ones that differ (an empty or a wrong screen). Look at each of them and
capture those languages again.

`--scene` is for the emulator. It hangs `assets/poster.png` on the wall of the virtual camera
scene and walks the camera to it, so that the live camera screens show the flower and not an
empty room. The emulator must use the virtual scene for the back camera
(`-camera-back virtualscene`, the default). The scene stays until the emulator stops.

## Upload

`fastlane check_listing` sends the texts and images to Google Play to check them and changes
nothing. `fastlane listing` uploads them (see `fastlane/Fastfile`).

Both need a Google Play service account key. Keep the key file outside the repository and set
the environment variable `PLAY_JSON_KEY` to its path. In Play Console the service account needs
the app permission "Manage store presence". On Windows, run fastlane from PowerShell.

`fastlane internal` builds a signed release bundle with the version code of
`app/build.gradle.kts` and uploads it to the internal testing track. It needs the signing variables that `app/build.gradle.kts` reads
(`KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_PASSWORD`) and the app permission "Release apps to
testing tracks". `fastlane promote` moves that release to production for 20% of users; it needs
the app permission "Release to production". Without that permission, promote the release in
Play Console (see `.claude/skills/publish-release/SKILL.md`).

Google Play takes the
promo video as a YouTube link: upload `build/store/promo.mp4` to YouTube and put the link in
`fastlane/metadata/android/en-US/video.txt`.
