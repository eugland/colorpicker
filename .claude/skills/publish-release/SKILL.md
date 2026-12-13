---
name: publish-release
description: Publish a new version of the app to Google Play - version number, release notes, release build checks, update test, upload to internal testing, then production. Use when the user asks to release, publish, ship or upload a new version of the app.
---

# Publish a release

The lanes are in `fastlane/Fastfile`. A release to production cannot be taken back, so do every
check below first, and ask the user before each upload unless they already asked for it.

## What you need

- fastlane. On Windows, run it from PowerShell with Ruby on the `Path`, not from Git Bash.
- Environment variables (never print their values, never read the files they point to):
  - `PLAY_JSON_KEY`: path of the Google Play service account key.
  - `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_PASSWORD`: release signing
    (`app/build.gradle.kts`).
  A variable that was set after the shell started is not visible in it. Start a new shell, or
  on Windows load it: `$env:PLAY_JSON_KEY = [Environment]::GetEnvironmentVariable('PLAY_JSON_KEY', 'User')`.
- An emulator for the tests.

## Steps

1. **Version.** In `app/build.gradle.kts`, set `versionName` and raise `versionCode`. The code
   must be higher than every code that Google Play has seen, in any track. A gap is fine.
   Play Console lists the used codes: Test and release > Latest releases and bundles >
   App bundle explorer. A code that is not in a track can still be used up
   (error: "Version code N has already been used").
2. **Release notes.** Write `fastlane/metadata/android/en-US/changelogs/<version code>.txt`
   (500 characters at most). Other languages are optional.
3. **Release build.** `./gradlew :app:assembleRelease :app:bundleRelease`. The debug build does
   not run R8, so only this build finds a missing keep rule. If R8 reports a missing class, read
   `app/build/outputs/mapping/release/missing_rules.txt` and add the rule to
   `app/proguard-rules.pro` when the class is not needed at run time.
4. **Smoke test the release APK** on the emulator: install
   `app/build/outputs/apk/release/app-release.apk`, open home, live camera, photo picking, color
   details, a palette and the slider, save a color, and check `adb logcat -s AndroidRuntime:E`
   for `FATAL`. A debug build of the same package must be uninstalled first (different
   signature); back up its demo data with `run-as … tar` if the screenshots need it.
5. **Update test.** Do this when the release changes how data is stored: a Room entity, the
   database name or version, a DataStore or SharedPreferences key.
   1. Find the commit of the version that is in production now, and check it out in a separate
      worktree: `git worktree add --detach <folder> <commit>`. Copy `local.properties` into it.
   2. Build its release APK, install it, and add data: save a color and make a palette.
   3. Install the new release APK over it: `adb install -r …`.
   4. Open the app. The saved color and the palette must still be there, and there must be no
      crash. Then remove the worktree.
   Version 1.1.0 failed this test at first: the database had a new file name and no import
   (`LegacyDatabaseImport` fixes it).
6. **Commit** the version, the notes and the fixes.
7. **Listing**, only when texts, images or the video changed: `fastlane check_listing`, then
   `fastlane listing`. The upload goes to Google review at once.
8. **Internal testing.** `fastlane internal` builds the signed bundle and uploads it to the
   internal testing track with the release notes.
9. **Production.** One of:
   - `fastlane promote` moves the internal release to production for 20% of users. The service
     account needs the app permission "Release to production" in Play Console.
   - In Play Console: Test and release > Testing > Internal testing > the release >
     Promote release > Production > Next > Save. Then Publishing overview >
     "Submit … for review". This is a full rollout unless you set a percentage. If a listing
     review is in progress, Play Console asks to restart the review; then the listing and the
     app go live together.
   Google reviews the release before users get it. Tell the user that this takes from some hours
   to some days.

## Rules

- Never lower a version code. Google Play refuses a code that it has seen before.
- Do not use `--no-verify`, do not skip the release build, and do not skip the update test when
  storage changed.
- If a lane fails, read the first error in its output. Do not retry with another version code
  before you know why it failed.
