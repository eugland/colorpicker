---
name: store-screenshots
description: Make the Google Play screenshots and feature graphics again for all 33 languages from the real app, check them, and upload them. Use when the UI, a caption, a store title or a translation changed, or when the user asks for new store screenshots or listing images.
---

# Store screenshots

The scripts are in `scripts/store/`. Read `scripts/store/README.md` first: it lists the tools you
need, the demo data that must be in the app, and what each script writes.

## Steps

1. Start an emulator with a visible window and a photo as the camera, Android 13 or later:
   `emulator -avd <name> -camera-back imagefile:<repo root>/build/store/camera.jpg`
   (README, section "Camera photo"). Do not use a headless emulator: if its window closes during
   a run, the capture stops.
2. Install the debug build: `./gradlew :app:installDebug`. The scripts use `run-as`, so a release
   build does not work.
3. Make sure the demo data is in the app (README, section "Demo data"). The palette `Sunset`
   must exist, and the first saved color must be the color that the live camera picks.
4. Capture and compose. Set `ANDROID_SERIAL` if more than one device is connected.
   ```
   python scripts/store/capture.py
   python scripts/store/compose.py
   ```
   One language takes about one minute. To do only some languages, give their Play folder names:
   `python scripts/store/capture.py ja-JP zh-TW` and the same for `compose.py`.
5. Check the result. Each folder `fastlane/metadata/android/<language>/images/` must have
   `phoneScreenshots/1.jpg` … `8.jpg` (1080 × 1920) and `featureGraphic.jpg` (1024 × 500).
   Look at some sets yourself, and always at one right-to-left set (`ar`, `iw-IL` or `ur`) and
   one Chinese set (`zh-CN` and `zh-TW` must differ).
6. Validate: `fastlane check_listing`. This changes nothing on Google Play.
7. Upload: `fastlane listing`. This replaces the live texts and images in all languages. Ask the
   user before you run it.

## If capture stops with "Screen has no element with the label …"

The script finds buttons by their translated text. This error means that the screen is not in
the language that the script expects. It is usually a real bug in the app, not in the script.
Bugs that this error found before:

- Android reads Hebrew and Indonesian resources from `values-iw` and `values-in`, not from
  `values-he` and `values-id`.
- `zh-TW` and `zh-HK` must resolve to Traditional Chinese
  (`SettingsService.findLanguageForTag`).

Check the language by hand before you change the script:
`adb shell cmd locale set-app-locales com.primortex.color --locales <tag>`, then open the app.

## Texts

- Captions: `scripts/store/captions.json` (eight for each Play folder).
- Store title, short and full description: `fastlane/metadata/android/<language>/*.txt`.
  Limits: title 30 characters, short description 80, full description 4000.
- The feature graphic shows the text of `title.txt`.
