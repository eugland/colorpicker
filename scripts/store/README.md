# Store listing images

These scripts make the Google Play images from the real app: eight phone screenshots with a
caption and one feature graphic for each language, the same eight screens on a 7-inch and a 10-inch
tablet, and one promo video.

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
   screenshots 2 and 6 show. Make it the color that the live camera picks in screenshot 1: open the
   live camera with `assets/camera_live.jpg` as the camera photo, tap the color card and tap the
   heart. Save it last, so that it is the first in the list.
2. Make two or three palettes. One of them must have the name `Sunset`
   (`DEMO_PALETTE` in `capture.py`); screenshot 4 opens it.

The scripts copy `assets/demo_photo.jpg` into the app's private folder and open it through the
share intent, so the photo screen needs no setup.

## Camera photo

The camera screens show a real photo, not the emulator's virtual room. Start the emulator with
the camera file of the build folder:

```
emulator -avd <name> -camera-back imagefile:<repo root>/build/store/camera.jpg
```

Before each camera screen, `capture.py` writes `assets/camera_live.jpg` (screenshot 1) or
`assets/camera_colorblind.jpg` (screenshot 8) to that file. The emulator reads the file each
time the camera opens, and turns it 90 degrees clockwise, so the script turns it back first.

## Photos

All three photos are CC0 (no credit needed, commercial use allowed):

- `camera_live.jpg`: https://stocksnap.io/photo/house-interior-XCOZ3XTV7M
- `camera_colorblind.jpg`: https://stocksnap.io/photo/fruits-market-66TNA0T1AA
- `demo_photo.jpg`: https://wordpress.org/photos/photo/646622f308/

## Run

```
python scripts/store/capture.py                # all languages, about one minute each
python scripts/store/compose.py
python scripts/store/promo_video.py
```

Give Play folder names to do only some languages: `python scripts/store/capture.py en-US ja-JP`.

### Tablets

Each tablet has its own emulator, camera file and output folder. Start them with:

```
emulator -avd Tablet_7in_API_36.1 -port 5558 -camera-back imagefile:<repo root>/build/store/camera-tablet7.jpg
emulator -avd Tablet_10in_API_36.1 -port 5556 -camera-back imagefile:<repo root>/build/store/camera-tablet10.jpg
```

Then, for each tablet (the two can run at the same time):

```
ANDROID_SERIAL=emulator-5558 python scripts/store/capture.py --device=tablet7
python scripts/store/compose.py --device=tablet7
ANDROID_SERIAL=emulator-5556 python scripts/store/capture.py --device=tablet10
python scripts/store/compose.py --device=tablet10
```

The 7-inch runs in portrait (images 1080 × 1920), the 10-inch in landscape (2560 × 1440). Do not run
a Gradle build while the emulators capture: once an emulator froze and crashed.

The tablets need the same demo data as the phone. Copy it from the phone emulator (debug builds on
both, the app closed):

```
adb -s emulator-5554 exec-out run-as com.primortex.color tar -cf - databases shared_prefs files/datastore > build/store/demo_data.tar
adb -s emulator-5558 push build/store/demo_data.tar /data/local/tmp/
adb -s emulator-5558 shell "run-as com.primortex.color sh -c 'rm -rf databases shared_prefs files/datastore && tar -xf /data/local/tmp/demo_data.tar'"
```

Then delete the analytics files that came with it, so that the emulators do not share an analytics
identity: `databases/google_app_measurement_local.db*`, `shared_prefs/FirebaseHeartBeat*.xml` and
`shared_prefs/com.google.android.gms.measurement.prefs.xml`.

Google Play has no Chromebook or XR screenshot type in its API, so fastlane cannot upload them. On a
Chromebook, Play shows the tablet screenshots.

When it ends, `capture.py` compares each screenshot with the same screen in the other languages and
stops with a list of the ones that differ (an empty or a wrong screen). Look at each of them and
capture those languages again.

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
