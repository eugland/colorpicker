# App Critique TODO

Updated: 2026-12-17

## Large screens: tablets and Chromebooks

On a 10-inch tablet the app shows the phone layout stretched to the full width. Android 16 (API 36,
our target) ignores orientation locks on screens 600 dp and wider, so every screen must work at any
size and in both orientations. Layouts follow the window size class, not the device:
compact (phones, below 600 dp), medium (7-inch, 10-inch portrait: 600 to 839 dp),
expanded (10-inch landscape, Chromebook: 840 dp and wider). Goal: Google's tier 2,
"large screen optimized". Work through the items in order.

Foundation
- [x] 1. Window size class: compute it once at the top of the UI and give it to all screens.
  - Done when: any screen can read compact, medium or expanded; it changes when the window is resized.
  - Code: `ui/util/WindowSize.kt` (`windowWidthClass()`, `widthClassOf()`), tested in `WindowSizeUnitTest`.
    Checked on the 10-inch tablet: turning it switches between medium and expanded layouts.
- [x] 2. Maximum content width (about 640 dp, centered) on one-column screens: settings, language,
  theme, crosshair, info.
  - Done when: no search bar, card or list row stretches past 640 dp on a tablet.
  - `ScreenScaffold(contentMaxWidth = ...)`; lists and two-column screens pass `WideContentMaxWidth`.
- [x] 3. Dialogs and bottom sheets keep a sensible width on large screens.
  - Material already limits them: bottom sheet 640 dp, alert dialog 560 dp. Checked on the tablet.

Navigation
- [x] 4. Medium keeps the "My colors / Picker" pill at the bottom; expanded uses a navigation rail
  on the left.
  - Decided against the rail (2026-12-17): with two tabs it left a mostly empty column at the left
    edge and pushed the content right. The floating pill stays at the bottom, centered, on every size.

Home (My colors)
- [x] 5. Saved colors, palettes and recent colors use grids that add columns as the width grows.
  - The "See more" lists use `LazyVerticalGrid(GridCells.Adaptive(ListCellMinWidth))`.
- [x] 6. Expanded: two columns, saved colors on the left and palettes on the right.

List and details side by side (expanded)
- [x] 7. Saved colors on the left, color details on the right; a tap changes the right pane.
  - `ColorDetailsPane`; the chosen color has an outline.
- [x] 8. The same for the palette list and palette details.

Color details
- [x] 9. Expanded: left column swatch, HEX/RGB/HSV/HSL and contrast; right column harmonies and
  matching colors.

Camera, live picking, color-blind view
- [x] 10. Landscape: the preview fills the screen; the color card and dock move to the side.
  - Changed after a look on the tablet: the dock stays at the bottom, centered and no wider than
    640 dp; the preview fills the rest. The same for the color-blind filter bar and its sheet.
- [x] 11. The preview keeps its proportions on tablet cameras (often 4:3).
  - Already so: `PreviewView.ScaleType.FILL_CENTER` crops and never stretches.

Photo picking
- [x] 12. Expanded: large photo with the picked colors in a side panel.
  - Changed after a look on the tablet: no side panel needed. The photo fills the space, the dock
    below it is centered and no wider than 640 dp.

Color slider
- [x] 13. Landscape: preview swatch on the left, sliders on the right.
  - The screen now also scrolls, for short windows.

Explore (color catalog)
- [x] 14. More swatches per row on wider screens.
  - Not needed: the app has no color catalog screen. "Explore" is the settings list (item 2).

Chromebook: mouse and keyboard
- [ ] 15. Hover effects, visible keyboard focus, Ctrl+C copies the HEX, Enter searches.
  - Ctrl+C in color details: done and checked on the tablet. Enter searches on the home screen:
    already so. Hover comes from the Material components.
  - Open: keyboard focus (Tab) shows only a faint gray layer, for example on the recent color dots.
    Tier 2 asks for a clearly visible focus indicator.
- [x] 16. Correct layout when the window is resized freely or split.
  - Checked on the Chromebook-size emulator by changing the display size: expanded to medium and back,
    the layout follows each time.

Checking
- [ ] 17. Compose previews at phone, tablet and desktop sizes.
  - The app has no previews yet, and the screens get their state from Hilt view models, which
    previews cannot create. Proposal: drop this item and rely on the emulator checks of item 18.
- [ ] 18. Run on the 7-inch, 10-inch (both orientations) and Chromebook-size emulators
  (`Tablet_7in_API_36.1`, `Tablet_10in_API_36.1`, `Chromebook_API_36.1`).
  - Done: 10-inch and 7-inch in both orientations, Chromebook size.
- [ ] 19. Check against Google's large screen app quality checklist, tier 2.

Store screenshots (after the layout work)
- [x] 20. `scripts/store/capture.py`: find tap targets by label instead of fixed phone positions;
  one output folder per device type; one camera photo file per emulator.
  - `--device=tablet7` or `--device=tablet10`: output in `build/store/raw-<device>/`, camera photo
    `build/store/camera-<device>.jpg`. English done on both tablets (2026-12-17).
  - The demo data was copied from the phone emulator (databases, `shared_prefs`, `files/datastore`,
    without the Firebase and analytics files).
  - Not yet run again on the phone: the first saved color, the photo tap and the scroll now work out
    their positions from the screen.
- [ ] 21. `scripts/store/compose.py`: tablet canvases, 9:16 portrait for 7-inch and 16:9 landscape
  for 10-inch and Chromebook; upload with `sevenInchScreenshots` and `tenInchScreenshots`.
  Chromebook screenshots cannot go through fastlane; Play shows the tablet ones on Chromebooks.

## Right-to-left languages (Arabic, Hebrew, Urdu)

Found in the store screenshots of 2026-12-17. Both show in the `ar`, `iw-IL` and `ur` screenshots,
so take those three sets again after the fix.
- [x] Color slider: the thumb moves right to left, but the gradient track is still drawn left to
  right. Blue 237 puts the thumb on the dark end of the track.
  - File: `app/src/main/java/com/primortex/color/features/colorslider/ColorSliderScreen.kt`
    (`LabeledSlider`, the `Brush.horizontalGradient` in the track `Canvas`).
  - Done when: in a right-to-left language each track's color under the thumb is the slider's value.
  - Fixed: the track colors are reversed in right-to-left layouts. Checked in the `ar`, `iw-IL` and
    `ur` screenshots.
- [x] HEX codes show as `B5AD23#` in the pick dock, with the `#` at the end.
  - File: `app/src/main/java/com/primortex/color/ui/components/PickDock.kt`; check every place that
    shows `argbToHex`.
  - Done when: HEX codes always read `#B5AD23`, left to right, in every language.
  - Fixed: `ltr()` in `ui/util/Bidi.kt` puts a left-to-right mark before each code that is shown
    (not before copied text). The RGB, HSV and HSL rows in the color details use it too.
  - Not released yet: version 1.1.2 still shows the old behavior.

## Critical
- [ ] Fix potential crash on Android versions below API 33 in color blind enhancer.
  - Issue: `RuntimeShader` is instantiated without guarding for unsupported API levels.
  - Files:
    - `app/src/main/java/com/primortex/color/features/colorblind/ColorBlindEnhancerScreen.kt` (around lines 255, 280)
  - Done when:
    - Screen no longer crashes below API 33.
    - Feature is either hidden/disabled below API 33 or has a working fallback path.

## High
- [ ] Remove debug signing from release builds.
  - Issue: Release build currently uses debug signing config.
  - File:
    - `app/build.gradle.kts` (line 35)
  - Done when:
    - Release uses a proper release signing config.
    - CI/release process can produce correctly signed artifacts.

- [ ] Make language/catalog refresh deterministic after language changes.
  - Issue: Catalog refresh is async fire-and-forget, so stale colors can be read immediately after switching.
  - File:
    - `app/src/main/java/com/primortex/color/service/ColorCatalogService.kt` (around lines 48, 60)
  - Done when:
    - UI paths that depend on catalog data wait for/observe completion.
    - Post-language-switch reads are consistent.

## Medium
- [ ] Replace silent camera binding failure catches with observability and handling.
  - Issue: `catch (_: Exception) {}` hides camera startup failures.
  - Files:
    - `app/src/main/java/com/primortex/color/features/livecamera/LiveCameraScreen.kt` (around line 502)
    - `app/src/main/java/com/primortex/color/features/colorblind/ColorBlindEnhancerScreen.kt` (around line 1052)
  - Done when:
    - Failures are logged with context and surfaced to UI where appropriate.
    - Recovery path exists (retry/back/permission guidance).

- [ ] Make unit test suite green and stable.
  - Current state: `42 tests completed, 4 failed` on `:app:testDebugUnitTest`.
  - Failures seen:
    - `ColorCatalogJsonIntegrityTest.everyValuesLocale_hasMatchingRawLocaleCatalog`
    - `ColorCatalogServicesUnitTest.coordinator_appliesLoadedCatalog_toColorService`
    - `RecentPicksServiceUnitTest.addPick_deduplicatesAndPlacesMostRecentFirst`
    - `RecentPicksServiceUnitTest.toggleSaved_addsAndRemovesSavedColor`
  - Files:
    - `app/src/test/java/com/primortex/color/service/ColorCatalogJsonIntegrityTest.kt`
    - `app/src/test/java/com/primortex/color/service/ColorCatalogServicesUnitTest.kt`
    - `app/src/test/java/com/primortex/color/service/RecentPicksServiceUnitTest.kt`
    - `app/src/main/java/com/primortex/color/service/ColorCatalogService.kt`
    - `app/src/main/java/com/primortex/color/service/RecentPicksService.kt`
  - Done when:
    - `:app:testDebugUnitTest` passes consistently.
    - Tests no longer rely on timing sleeps/polling for async DB/coordinator behavior.

- [ ] Define explicit backup/data-extraction policy.
  - Issue: `allowBackup=true` with sample/default backup rule files.
  - Files:
    - `app/src/main/AndroidManifest.xml` (application backup flags)
    - `app/src/main/res/xml/backup_rules.xml`
    - `app/src/main/res/xml/data_extraction_rules.xml`
  - Done when:
    - Include/exclude rules match product privacy/data-retention intent.
    - Behavior is validated on supported Android versions.

## Product Decisions Needed
- [ ] Decide API support policy for color blind enhancer:
  - Option A: API 33+ only (hide/disable on lower versions)
  - Option B: Provide fallback implementation for lower versions

- [ ] Decide backup scope:
  - Include/exclude palettes, recent picks, saved picks, and settings explicitly.
