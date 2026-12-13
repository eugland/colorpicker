---
name: promo-video
description: Make the Google Play promo video from the real app, upload it to YouTube, and link it in the store listing. Use when the user asks for a new promo or preview video, or when the app looks different from the current video.
---

# Promo video

Google Play shows a promo video only as a YouTube link. The video file is not in the repository.

## Steps

1. Prepare the emulator and the debug build as for the screenshots (skill `store-screenshots`,
   steps 1 to 3). You also need `ffmpeg`.
2. Build the video: `python scripts/store/promo_video.py`. It records one short demo in English
   for each scene and writes `build/store/promo.mp4` (1920 × 1080, about 35 seconds): a title
   card, five feature scenes with their own caption and color, and an end card. To change only
   texts, colors or layout, build again from the last recordings:
   `python scripts/store/promo_video.py --compose`.
3. Watch the file, or look at some frames, before you upload it. Check each scene: the recording
   must show the feature that the caption names, and its corners must fit the phone frame.
4. Upload it to the user's YouTube channel in YouTube Studio (Create > Upload videos). Ask the
   user first if they did not ask for the upload. Use these settings:
   - Title: the store title plus a short benefit. Description: one or two sentences and the
     Google Play link `https://play.google.com/store/apps/details?id=com.primortex.color`.
   - Audience: "No, it's not made for kids".
   - Visibility: **Unlisted** or Public. Google Play does not accept a private video.
   - No age restriction. Monetization off: Google Play asks for a video without ads.
5. Put the link in `fastlane/metadata/android/en-US/video.txt`, one line, in this form:
   `https://www.youtube.com/watch?v=<video id>`.
6. Upload the listing: `fastlane check_listing`, then `fastlane listing` (ask the user first).

## Notes

- A new upload gets a new YouTube id, so update `video.txt` each time. YouTube cannot replace the
  file of a video that is already there.
- The video is for all languages unless a language folder has its own `video.txt`.
