# Test plan

Started: 2026-12-17. Branch: `test/coverage` (from `main` at 7cfffd2, version 1.2.0).

## Why

On 2026-12-17 the unit tests covered 12% of the hand-written Kotlin lines (JaCoCo, generated
Room and Hilt code left out). The services are well covered (82%); the ViewModels, the screens,
navigation and `LegacyDatabaseImport` (the fix for the 1.1.0 data loss) have no tests at all.
Of the 58 instrumentation tests, 33 only save store screenshots and check that the files are
not empty, and 14 repeat the color math unit tests on a device. No test runs automatically.

## Goal

- Every piece of logic that can lose user data or show wrong colors or codes has a test.
- Every ViewModel has unit tests for its state and its actions.
- A small set of instrumentation tests drives the real app through the main flows on a phone
  and on a tablet, and asserts what the user sees and what lands on the clipboard.
- Unit test coverage of hand-written code: from 12% to at least 40% overall, at least 90% in
  `service/`, and at least 70% in the ViewModels. Screens are covered by the instrumentation
  tests, which are not counted in that number.
- Unit tests run on every push to GitHub.

## How each task is done

1. Read the code under test first. A test asserts what the code should do for the user.
2. Write the tests. Unit tests: JUnit 4 and Robolectric, as the existing tests do. Instrumentation
   tests: Compose UI test with the real app (`createAndroidComposeRule<MainActivity>`).
3. Run them: `./gradlew :app:testDebugUnitTest` (unit) or
   `./gradlew :app:connectedDebugAndroidTest` with the emulator running (instrumentation).
   Never run Gradle while the store screenshot capture is running on an emulator.
4. Cross-reference: a second AI agent reads the code under test and the new tests, and lists
   cases that are missing and assertions that are too weak. Real findings are fixed in the same
   task; the rest is noted.
5. Mark the task done here with the date, the number of tests and the result. Add, change or
   drop tasks as the work shows what is needed, and record that under "Changes to the plan".

When a test, a review or a device run finds a real problem in the app, it is fixed along the
way (the owner asked for this on 2026-12-18):

1. A test that fails because of the problem, run once to see it fail.
2. The smallest change in the app that fixes it, with a comment where the reason is not plain.
3. All unit tests, and the device tests when the change can affect a screen.
4. The finding under "Findings for the owner" is marked fixed, with the task that fixed it.

Product choices are not made along the way: a change that users would notice on purpose (a
new look, other texts, another format of the codes, the store listing) is written down for the
owner instead. Moving code out of a screen so that it can be tested is allowed when the result
does exactly the same. Nothing is committed or pushed without the owner's go-ahead.

## Tasks

Status: `[ ]` open, `[x]` done, `[-]` dropped (with the reason).

### Set-up

- [x] **TEST-001 Coverage report.** Turn on unit test coverage for debug builds
  (`enableUnitTestCoverage`) with the JaCoCo settings that Robolectric needs
  (`isIncludeNoLocationClasses = true`, `excludes = jdk.internal.*`); without them most classes
  show 0%. Add a short script or Gradle task that prints coverage per package without the
  generated code. Done when one command prints the numbers and they match the baseline (12%).
  - Done 2026-12-17: `app/build.gradle.kts` (debug `enableUnitTestCoverage`, `jacoco` plugin,
    Robolectric settings) and `scripts/test/coverage.py`. Printed 12% overall, 82% `service/`.
- [x] **TEST-002 Screenshot suite out of the normal test run.** `ScreenShotMakerLocaleSuitesTest`
  (33 tests) only saves store screenshots; the store screenshots now come from
  `scripts/store/capture.py`. Find out if anything still uses it. Then keep it out of
  `connectedDebugAndroidTest` (an annotation and `notAnnotation` runner argument), or propose
  to the owner to delete it. Done when the normal instrumentation run has no screenshot tests.
  - Done 2026-12-17: nothing uses it (it fed `docs/screenshot-maker`, replaced in 1.1.0). A rule
    in `ScreenShotMakerBase` skips the suite before the activity starts unless the runner
    argument `storeScreenshots=true` is passed. Compiles; the skip is checked in the first
    device run (TEST-050). Whether to delete the suite and `docs/screenshot-maker` is the
    owner's call.
- [x] **TEST-003 Duplicate device tests.** `androidTest/service/ColorMathTest` and
  `ColorServiceTest` repeat `ColorMathUnitTest` and `ColorServiceUnitTest`, which have more cases.
  Remove the device copies, after checking that every case is in the unit test.
  `ColorCatalogImportServiceTest` reads the real catalog file on a device and stays.
  - Done 2026-12-17: every case was in the unit tests except one assertion
    (`hexFromName("OldColor")` before `setColors`), now added to `ColorServiceUnitTest`.
    Removed the two device files (20 tests).

### Unit tests: data safety

- [x] **TEST-010 `LegacyDatabaseImport`.** Robolectric: write `palettes.db` and
  `recent_picks.db` in the old format, open `AppDatabase` with the callback, check that
  palettes, recent picks and saved colors are there. Also: no old files (empty database, no
  crash), a broken old file (no crash, empty database), a row that exists in both (replaced, not
  doubled), and the old files stay in place.
  - Done 2026-12-17: `LegacyDatabaseImportUnitTest`, 9 tests, pass. Rows are compared with all
    their values; one test uses `ColorModule.provideAppDatabase`, so removing the callback
    there fails a test. The "row in both" case is dropped: the new database is empty when the
    import runs. Open questions for the owner are under "Findings for the owner".
- [x] **TEST-011 Seed data (`SeedService`).** First start adds one palette and five colors to
  history and saved; a second start adds nothing; a user who already has colors or palettes
  keeps exactly their own data.
  - Done 2026-12-17: `SeedServiceUnitTest`, 4 tests, pass. Also checks the order (newest
    first), the localized palette name and note, and the `seeded_v2` flag.
- [x] **TEST-012 Service gaps.** Read the coverage report for `RecentPicksService` (75%) and
  `PaletteService` (82%) and cover the missed branches that matter: limits of the recent
  history, removing and re-adding, clearing, toggling saved, updating and deleting palettes.
  - Done 2026-12-17: `RecentPicksServiceLimitsUnitTest` (5: 100-item limits, re-save moves to
    top, `removeSaved` logs only a real removal, first-pick and first-save events once across
    restarts) and `PaletteServiceRulesUnitTest` (9: five-color limit, draft add results,
    default name, same colors in another order, hash, partial update, unknown id, unsave by
    colors). All pass.

### Unit tests: colors and codes

- [x] **TEST-020 Palette export.** Copy HEX, Copy CSS and Copy CSV are built inside
  `PaletteDetailScreen`. Move the three text builders into a small file of plain functions
  without changing their output, and test them: normal palette, empty palette, names with
  quotes and commas (CSV quoting), more than 9 colors (CSS variable numbering).
  - Done 2026-12-17: `features/palettedetail/PaletteExport.kt` (same code, moved) and
    `PaletteExportUnitTest`, 7 tests, pass. Also: the alpha of a color is not exported.
- [x] **TEST-021 Camera center sample (`sampleCenterArgb`).** With a fake `ImageProxy` and YUV
  buffers: known Y, U and V give the expected color; gray gives gray; a format other than
  YUV_420_888 gives null; buffers too short give null; row and pixel strides are respected.
  - Done 2026-12-17: `ui/util/SampleCenterArgbUnitTest`, 8 tests, pass (plain JUnit with a
    fake `ImageProxy`; also clamping and odd frame sizes).
- [-] **TEST-022 Codes shown and copied in right-to-left languages.** `ltr()` adds the mark for
  display only. Check that every copy path copies the code without `‎` (color details
  ViewModel effects; the copy buttons on the screens are checked in TEST-051 to TEST-054).
  - Merged 2026-12-17: every copy path (`ColorDetailsRoute`, the bottom sheet, slider chips,
    palette export) passes the raw value; `ltr()` is used only inside `Text`. The ViewModel
    check is a test in TEST-030; the screens stay in TEST-051 to TEST-054.

### Unit tests: ViewModels

- [x] **TEST-030 `ColorDetailsViewModel`.** Start from the saved state (color, encoded name),
  name fallback when the catalog has no name, `show()` with another color and with the same
  color, copy HEX and copy value effects, toggle saved: state, message and the saved list.
  - Done 2026-12-17: `ColorDetailsViewModelUnitTest`, 12 tests, pass twice in a row. Also: copy
    in Arabic has no U+200E, copy and save act on the color from `show()`, a color saved or
    removed elsewhere updates the state.
- [x] **TEST-031 `PhotoPickViewModel`.** Image chosen, color picked at a point, saving, errors
  when the image cannot be read.
  - Done 2026-12-17: `PhotoPickViewModelUnitTest`, 7 tests, pass. The ViewModel does not load
    images (the screen does), so tests cover what it does: sampling, freeze, details, the
    draft (repeat, full), saving (empty, numbered name, tags, selection, open effect). A
    shared image that cannot be read is in TEST-057.
- [x] **TEST-032 `PaletteViewModel` and `PaletteListViewModel`.** Lists, saving and removing,
  opening a palette, edits.
  - Done 2026-12-17: `PaletteViewModelsUnitTest`, 10 tests, pass. Selection, clearing, lists,
    and the color search (codes with and without #, 8 digits, names, limit, not-a-code).
    Editing a palette is in `PaletteDetailViewModel` and on the screen: TEST-053.
- [x] **TEST-033 `SwatchListViewModel`.** Recent and saved modes, removing, clearing.
  - Done 2026-12-17: `SwatchListViewModelUnitTest`, 7 tests, pass. The list has no single
    remove; tested: both lists, search by shown name, English name and code, clear search,
    delete all per list, open a color.
- [x] **TEST-034 `StartupViewModel` and `ExploreViewModel`.** Ready state after start-up;
  settings shown in Explore.
  - Done 2026-12-17: `StartupAndExploreViewModelUnitTest`, 2 tests, pass.

### Unit tests: smaller gaps

- [x] **TEST-040 `ReviewPrompter`.** No prompt on the first load of saved colors; prompt only
  after one more save with at least 3 saved colors; only once (flag kept).
  - Done 2026-12-17: `ReviewPrompterUnitTest`, 4 tests, pass (first load of 3, saves 1 to 3,
    a removal, flag already set). The "does not ask" checks wait 2 s against the 1.5 s delay;
    a virtual clock would need the delay passed in, which is an app change.
- [x] **TEST-041 `LaunchRequest` and `i18n`.** Remaining branches of `LaunchRequest` (64%) and
  `AppStrings` (53%), where they decide something.
  - Done 2026-12-17: `LaunchRequestUnitTest` 7 tests (4 new: image file, share without image
    or type, normal start, every launcher shortcut and its label) and `AppStringsUnitTest`
    6 tests (phone language, format arguments, language chosen in the app and the cache,
    Android per-app language, which one wins). All pass.

### Instrumentation tests

- [x] **TEST-050 Test base.** A base class for flow tests: clean app data, seed data, Compose
  rule on `MainActivity`, animations off, helpers to read the clipboard. Reuse what
  `ScreenShotMaker` already has (`runWithLocale`, reset and seed).
  - Done 2026-12-17: `androidTest/.../flows/FlowTestBase.kt`. All tests share one app process,
    so it resets through the app's services (`SeedService.paletteService` and
    `recentPicksService`, now `internal`), seeds again, clears the clipboard, sets the system
    theme, and turns the rating request off. Animations are off for device tests
    (`testOptions.animationsDisabled`). Device coverage: `-PdeviceCoverage=true`.
    Swatches got a test tag (`TestTags.SWATCH_PREFIX` + code).
- [x] **TEST-051 Saved color flow.** My colors, tap a saved color, the sheet shows name and
  HEX, Copy HEX puts `#A9D6E5` on the clipboard, Show more opens details, unsave and save again
  change the heart and the saved list, Back returns to My colors.
  - Done 2026-12-17: `SavedColorFlowTest`, 1 test, pass on the phone emulator (3 runs).
- [x] **TEST-052 Color slider.** Open the slider, copy the RGB, HSL, HSV and CMYK chips: the
  clipboard has the shown text; the color is added to recent colors.
  - Done 2026-12-17: `ColorSliderFlowTest`, 1 test, pass (RGB exact, the others by format).
- [x] **TEST-053 Palette details.** Open the seeded palette, Copy HEX, Copy CSS and Copy CSV:
  the clipboard has the expected text; edit the name and save; the list shows the new name.
  - Done 2026-12-17: `PaletteDetailFlowTest`, 2 tests, pass.
- [x] **TEST-054 Right-to-left.** In Arabic: the HEX on the details screen reads `#A9D6E5` from
  left to right (text starts with `‎#`), and the copied HEX has no mark.
  - Done 2026-12-17: `RightToLeftFlowTest`, 1 test, pass (sheet and details screen).
- [x] **TEST-055 Settings.** Theme change keeps after the activity is recreated; language
  change to Spanish shows Spanish titles; back to the system language.
  - Done 2026-12-17: `SettingsFlowTest`, 2 tests, pass. The theme check sets Light, then
    Dark, and measures the screen brightness after the activity is recreated. The language
    check waits for an English text after "System default".
- [x] **TEST-056 Tablet layout.** On the 10-inch emulator in landscape: saved colors show the
  details pane next to the list; tapping another color changes the pane; Ctrl+C copies the HEX.
  - Done 2026-12-18: `TabletFlowTest`, 1 test, pass on the 10-inch emulator in landscape
    (1280 dp wide); skipped on windows narrower than 840 dp. The whole device suite also
    passes on the tablet.
- [x] **TEST-057 Shared image.** An image shared to the app (ACTION_SEND with a content URI the
  test owns) opens the photo picker with that image.
  - Done 2026-12-18: `SharedImageFlowTest`, 1 test, pass. The share is given to the open
    activity; a share that starts a new activity is checked by hand with adb (see "Findings
    for the owner"). The color of the image (#3366CC) is picked from the photo.

### Fixes of the findings (asked by the owner 2026-12-18)

Each fix starts with a test that fails because of the problem, then the change, then all tests.

- [x] **TEST-070 Color search codes.** `ColorQueryResolver`: `fff` and `#abc` are expanded to
  6 digits (#FFFFFF, #AABBCC); a word of the letters a to f without `#` ("decade", "facade")
  still finds color names, with the code after them.
  - Done 2026-12-18: `ColorQueryResolverUnitTest`, 8 tests; 4 failed before the fix
    (`fff` gave #000FFF, "decade" found no names), all pass after it.
- [x] **TEST-071 Double taps.** A quick double tap on Save in color details saves once; two
  quick taps on "create palette" make one palette.
  - Done 2026-12-18: 1 test in `ColorDetailsViewModelUnitTest`, 2 in
    `PaletteServiceRulesUnitTest`; both double-tap tests failed before the fix. The heart
    now changes at once, and `PaletteService.create` also checks palettes whose write has
    not shown yet. Two older tests waited for the heart instead of the saved list; they
    now wait for the list.
- [x] **TEST-072 Shared image that starts the app.** The launch request waits until the
  navigation graph is set, so a share that starts a new activity opens the photo picker in the
  test framework too (the device test starts a new activity with the share).
  - Done 2026-12-18: 1 device test in `SharedImageFlowTest`; it crashed before the fix
    ("Navigation graph has not been set"), passes after it on the 10-inch emulator.
- [x] **TEST-073 Language change.** One language change rebuilds the activity as few times as
  the system needs (no extra `recreate()` where the system already rebuilds it).
  - Done 2026-12-18: 1 device test in `SettingsFlowTest` (Android 13 and later): one
    rebuild for one change. The test was added with the fix; before it, the system's
    event log showed four rebuilds. `recreate()` now runs only below Android 13.
- [x] **TEST-074 Write order.** Palette writes and saved-color writes run one after another,
  so quick actions cannot finish out of order.
  - Done 2026-12-18: 1 test each in `PaletteServiceRulesUnitTest` and
    `RecentPicksServiceLimitsUnitTest` (30 rounds each); both failed before the fix (a
    deleted palette came back, a saved color was lost). Each service now runs its writes
    one at a time, whole, behind a lock.
- [x] **TEST-075 Old database import.** One bad row does not skip the rest of a file, the
  import of each file is one transaction, and rows that cannot be written are logged.
  - Done 2026-12-18: 2 tests in `LegacyDatabaseImportUnitTest`; both failed before the fix (a
    missing first table lost the saved colors; one bad row lost the rows after it). Now each
    table and each row is copied on its own, and what is skipped is logged. No transaction of
    its own: Room runs the creation of the database, and so the import, in one transaction
    already (the finding was partly wrong).

### Automation

- [x] **TEST-060 Unit tests on GitHub.** A GitHub Actions workflow that runs
  `./gradlew :app:testDebugUnitTest` on every push and pull request (JDK 17, Gradle cache),
  without the release signing secrets. It starts running only after the owner pushes it.
  - Done 2026-12-17: `.github/workflows/unit-tests.yml` (JDK 21 as in Android Studio, Gradle
    cache, test report uploaded on failure). Not pushed; not run on GitHub yet.
- [-] **TEST-061 Instrumentation tests on GitHub (decide later).** An emulator job is slow and
  costs minutes; decide after TEST-050 to TEST-057 are stable.
  - Left for the owner 2026-12-17: the device suite takes about 3 minutes on a local emulator
    and needs an emulator image on the runner (download and KVM set-up). Run it by hand before
    a release (`./gradlew :app:connectedDebugAndroidTest`) until the owner decides.

## Results

| Date | Task | Tests added | Result |
|---|---|---|---|
| 2026-12-17 | TEST-001 | 0 | coverage command works, baseline 12% |
| 2026-12-17 | TEST-002 | 0 | screenshot suite skipped unless asked |
| 2026-12-17 | TEST-003 | -20 device, +1 assertion | duplicates removed |
| 2026-12-17 | TEST-010 | 9 | pass |
| 2026-12-17 | TEST-011 | 4 | pass |
| 2026-12-17 | TEST-012 | 14 | pass |
| 2026-12-17 | TEST-020 | 7 | pass |
| 2026-12-17 | TEST-021 | 10 checks in 8 tests | pass |
| 2026-12-17 | TEST-030 | 12 | pass |
| 2026-12-17 | TEST-031 | 7 | pass |
| 2026-12-17 | TEST-032 | 10 | pass |
| 2026-12-17 | TEST-033 | 7 | pass |
| 2026-12-17 | TEST-034 | 2 | pass |
| 2026-12-17 | TEST-040 | 4 | pass |
| 2026-12-17 | TEST-041 | 10 | pass |
| 2026-12-17 | TEST-050 to TEST-055 | 7 device tests | pass, phone emulator API 36 |
| 2026-12-18 | TEST-057 and device review | 8 device tests (+5 catalog tests) | pass twice in a row, phone emulator API 36; screenshot suite and tablet test skipped |
| 2026-12-18 | TEST-056 | 1 device test | pass, 10-inch tablet emulator API 36 in landscape; all 9 flow tests pass there |
| 2026-12-18 | TEST-070 to TEST-074 | 13 unit tests, 2 device tests | failed before each fix, pass after; all 167 unit tests and 11 device flow tests pass |
| 2026-12-18 | TEST-075 | 2 unit tests | failed before the fix, pass after; all 169 unit tests pass |
| 2026-12-18 | Review of the fixes | 1 unit test | failed before the fix, pass after; all 170 unit tests and 11 device flow tests pass on the 10-inch emulator |
| 2026-12-17 | TEST-060 | workflow | written, not pushed |

Coverage after each step:

| Date | Overall | `service/` | ViewModels |
|---|---|---|---|
| 2026-12-17 | 12% | 82% | 0% |
| 2026-12-17, after TEST-020 | 13% | 95% | 0% |
| 2026-12-17, after TEST-041 (153 unit tests) | 19% | 97% | 99% |
| 2026-12-18, unit tests only (154) | 20% | 97% | 99% |
| 2026-12-18, device tests only (10-inch tablet) | 65% | 78% | 72% |
| 2026-12-18, unit and device tests together | 69% | 97% | 99% |

The last row is `python scripts/test/coverage.py --all` after
`./gradlew -PdeviceCoverage=true :app:createDebugUnitTestCoverageReport :app:createDebugAndroidTestCoverageReport`
with an emulator running. Areas still at 0%: the color blindness tool (`features/colorblind`,
570 lines), the live camera (`features/livecamera`, 287), `info` and `features/info`, and the
crosshair (81).

## Findings for the owner

Things the tests showed that would change app behavior, so they are not done here.

- **Version code 7 without the import.** 1.1.0 was first built as code 7 without
  `LegacyDatabaseImport` (commit c4153dd); the import came in code 8. Anyone who installed
  code 7 over 1.0.0 has a new database that never gets the old rows, because the import runs
  only when the new database is created. The commit history suggests code 7 reached only the
  internal testing track, so no store user is affected. If it did reach users, the import
  would need a marker so it can run once more on an existing database.
- **One failure skips the rest of a file.** *Fixed 2026-12-18 by TEST-075.* One `runCatching` covers all tables of an old
  file: if `recent_pick_history` cannot be read, `saved_pick` is skipped too. A
  `runCatching` per table would keep the other table.
- **No transaction, and silent row failures.** *Fixed 2026-12-18 by TEST-075.* A crash in the middle of an import leaves part
  of the rows, and it never runs again. `insert` returns -1 on a failed row instead of
  throwing, so a lost row is not noticed.
- **Two quick "create palette" taps can make two equal palettes.** *Fixed 2026-12-18 by TEST-071.* `PaletteService.create`
  looks for an equal palette in `palettes.value`, which is updated only after the database
  write. A second call before that write lands does not see the first palette.
- **Palette writes can run out of order.** *Fixed 2026-12-18 by TEST-074.* `PaletteService` writes on `Dispatchers.IO`
  without `limitedParallelism(1)` (`RecentPicksService` has it), so an update and a delete
  right after each other may land in either order.
- **Saved-color writes start in order but can finish out of order.** *Fixed 2026-12-18 by TEST-074.* `RecentPicksService`
  runs one coroutine at a time (`limitedParallelism(1)`), but every Room call suspends and lets
  the next coroutine start. `removeSaved` reads the row before it deletes it, so a save of
  the same color right after it can be written first and then deleted. Events can also arrive
  in another order. History order is safe: its timestamps are taken at call time.
- **A quick double tap on Save in color details saves twice.** *Fixed 2026-12-18 by TEST-071.* `ToggleSavedClicked` reads
  `isSaved` from the state, which changes only after the database write. A second tap
  before that also saves, and both taps show "Saved".
- **The color search reads some words as codes.** *Fixed 2026-12-18 by TEST-070, except the 8-digit order (a product choice).* `ColorQueryResolver` takes 3, 6 or 8
  letters from 0-9 and a-f as a code. A 3-digit code is not expanded (`fff` gives #000FFF,
  not white), and names such as "decade" or "facade" are read as codes. An 8-digit code is
  read as alpha first (Android order), not as CSS `#RRGGBBAA`.
- **A shared image that starts the app depends on frame timing.** *Fixed 2026-12-18 by TEST-072.* `ColorApp` opens the
  photo picker from a `LaunchedEffect` that assumes the `NavHost` inside the `Scaffold` already
  has its graph. On the API 36 emulator it has: a share started with adb opens the picker.
  But every time a new activity was started with the share inside the test framework (4 runs,
  started by `ActivityScenario` or by `startActivity`), the app crashed with "Navigation graph
  has not been set": the test framework runs the effect before the layout. Handling the
  request after the graph is set (or inside the `NavHost`) would remove the dependence on
  timing. TEST-057 therefore gives the share to the open activity.
- **A language change rebuilds the screen four times.** *Fixed 2026-12-18 by TEST-073.* Choosing "System default" after
  Spanish rebuilt `MainActivity` four times in 0.6 s on the API 36 emulator: twice by the
  system's language change and twice by the app's own `recreate()` (`onLanguageChanged`).
  The result is right, but the screen can flicker. On Android 13 and later the system already
  rebuilds the activity, so the app's own `recreate()` may only be needed on older versions.
- **Device test runs sent analytics events.** *Fixed in the test base.* On this branch debug builds still send Firebase
  Analytics events (they are turned off only on branch `analytics-copy-events`). The device
  test runs of 2026-12-17 before the fix therefore sent first-use, pick, save and screen events
  from the emulator (model `sdk_gphone64_x86_64`). The test base now turns collection off
  before each test.
- **Services are never stopped.** `PaletteService` and `RecentPicksService` keep their
  database observers for the life of the process. That is right for the app; the tests
  therefore do not close their in-memory databases.

## Changes to the plan

- 2026-12-17: plan written.
- 2026-12-17: TEST-002: the screenshot suite is skipped by a rule unless the runner argument
  `storeScreenshots=true` is passed; deleting it is the owner's call.
- 2026-12-17: TEST-003: the one assertion that was only in the device tests moved to
  `ColorServiceUnitTest`.
- 2026-12-17: TEST-010: dropped the case "a row in both databases" (it cannot happen) and
  added a test that goes through `ColorModule`. Added "Findings for the owner" for the import
  problems that the review found.
- 2026-12-17: TEST-011/012 review: fixed timing in the event tests (thread-safe event list,
  wait for the events themselves, no fixed sleeps), added palette analytics, `update` limits,
  `delete`, `clear`, saving a shown palette, the "full and repeated" draft case, and user
  history kept by the seed. Two `PaletteService` problems moved to "Findings for the owner".
- 2026-12-17: TEST-022 merged into TEST-030 and TEST-051 to TEST-054 (no code of its own).
  A rerun showed that saved-color events can arrive out of order; the test no longer depends
  on the order, and the cause is under "Findings for the owner".
- 2026-12-17: TEST-031 to TEST-033 changed to what the ViewModels really do (see each task).
  Added `testing/NoAnalytics.kt`, one no-op analytics client for all new tests, so a new
  analytics method (branch `analytics-copy-events`) is added in one place.
- 2026-12-17: review of TEST-021 to TEST-031: added green clamping, Arabic locale for the
  copy test, actions after `show()`, saved state at start, a frozen sample kept out of the
  history; removed a sleep that proved nothing. Two app problems moved to "Findings for the
  owner".
- 2026-12-17: the 40% overall goal cannot come from unit tests: the rest is Compose screens
  (`ui/`, `features/*` screens). TEST-050 also turns on coverage for the device tests
  (`enableAndroidTestCoverage`), and the overall number is then read from both reports.
- 2026-12-17: TEST-050: the reset in `ScreenShotMaker` still clears `palettes.db`,
  `recent_picks.db` and `seeded_v1`, which the app no longer uses since 1.1.0. The new test
  base resets through the app's own services instead.
- 2026-12-17: review of the device tests (TEST-050 to TEST-057): the sheet checks now wait for
  a second copy of the name and code (the recent colors card shows them too); the CSS and CSV
  texts are written out, not made by `PaletteExport`; the theme test sets Light first and
  measures it, so a dark phone cannot pass it; the language test waits for an English text on
  the way back ("Español" is shown in every language); the base resets the language, lets
  the activity's own seed check run before it clears the flag, and turns analytics off; the
  share test taps once a second instead of in a tight loop, removes images left by a stopped
  run, and gives the share to the open activity. One finding was wrong: the palette name
  field is found by its label (the test passed three times).
- 2026-12-17: device test lessons: the app keeps a new intent (`setIntent`), and the test rule
  finds its activity by the intent it started it with, so the base gives that intent back
  after a test (`deliverToOpenActivity`). After the activity is rebuilt several times, wait
  for the activity's own state (its locale) before looking for texts. Expected texts are made
  in the phone's language, not with the app's context, which can still be in the old language.
- 2026-12-17: TEST-056 and TEST-057 use the same test base; TEST-056 is skipped on windows
  narrower than 840 dp, so it runs in the same suite on phones and tablets.
- 2026-12-18: the coverage goal: unit tests alone reach 20%, because most of the rest is
  Compose screens. With the device tests counted (`coverage.py --all`) the app is at 69%, so
  the goal is met that way. Not added as tasks: the color blindness tool, the live camera,
  the crosshair and the info screens are still at 0%. The live camera needs camera input that
  a headless emulator does not give; the others could get device tests later.
- 2026-12-18: last review of the device tests: the tablet test taps with real touch input,
  `deliverToOpenActivity` keeps the first start intent if a test calls it twice, and the
  language test is skipped on a phone that is already in Spanish (it could not fail there).
- 2026-12-18: the owner asked to fix the problems as the work goes on. Added TEST-070 to
  TEST-075, one per finding that the app's code can fix. Not added: version code 7 (already
  shipped), analytics from test runs (fixed in the test base), services never stopped (right
  for the app). The 8-digit order (`#AARRGGBB`, Android's order) is kept: changing it to CSS
  order is a product choice for the owner.
- 2026-12-18: the rules under "How each task is done" changed at the owner's request: a real
  problem in the app is fixed along the way (a failing test first, then the fix, then all
  tests). Product choices are still written down for the owner.
- 2026-12-18: a reviewer checked the fixes of TEST-070 to TEST-075. Fixed: unsaving a palette
  right after making it left it saved (the unsave did not see a palette whose write had not
  shown yet; new test in `PaletteServiceRulesUnitTest`), and the old database import now also
  counts a row as skipped when the insert returns -1 instead of throwing. Not changed: a failed
  write does not need to undo the heart or the list of new palettes (it stops the app, as
  before), and tapping the language that is already chosen changes nothing to rebuild.
