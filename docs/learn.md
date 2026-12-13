# What to learn from competitors

Notes from a study of color picker apps on Google Play, made on 2026-12-12.
Source: public Play Store search and listing pages (US store, English), 14 search phrases, 158 apps.
"Installs" means lifetime downloads as Play reports them. Play does not publish active users.

## The field

| # | App | Developer | Released | Installs | Per year | Rating |
|---|---|---|---|---|---|---|
| 1 | Color Grab | Loomatix | 2012 | 3.64M | 257K | 4.5 |
| 2 | Color Harmony | Powsty | 2014 | 2.05M | 169K | 4.3 |
| 3 | Color Picker: Find Name & Code | Mikhail Gribanov | 2016 | 1.95M | 190K | 4.2 |
| 4 | Color Gear: Color Wheel | appsvek | 2020 | 1.53M | 255K | 4.4 |
| 5 | Color Detector - Color Picker | Galaxy studio apps | 2019 | 1.06M | 145K | 4.2 |
| 6 | Color Detector - Live Cam Scan | sadens Studio | 2017 | 521K | 53K | 3.1 |
| 7 | Color Palette | Yashas Gowda | 2019 | 428K | 57K | 4.2 |
| 8 | Color Palette: Color Picker | Offbeat Apps | 2019 | 425K | 55K | 3.7 |
| 9 | Color Picker & Generator | appsvek | 2022 | 359K | 74K | 4.5 |
| 10 | Color Detector | Ligrant Apps | 2023 | 272K | 78K | 3.9 |
| 11 | Color & Palette: Color Picker | Ruslan Lepekha | 2022 | 199K | 49K | 4.6 |
| 12 | Color Identifier Color Finder | AppCraftingMinds | 2024 | 98K | 47K | 4.6 |
| - | Color Picker: Peek & Capture (ours) | Primortex | 2026 | 218 | - | none |

There is no giant. The field is small developers. The leader, Color Grab, has had no update since February 2021.

## Why they have many installs

1. **Time.** The million-install apps are 6 to 14 years old. A good app released in the last four years gets
   50K to 80K installs per year. That is the realistic target, not millions.
2. **Search words in the title and listing.** The apps that rank first use the search phrase as their name:
   "Color Picker", "Color Detector", "Color Identifier Color Finder". Their short descriptions are lists of
   search words ("Identify colors via camera & images. Scan HEX & RGB codes. Search in palettes.").
   Their full descriptions are 2,000 to 3,800 characters.
3. **Translated store listings.** All 10 competitors that were checked have a translated short description
   in Spanish, Portuguese, German, Russian, Japanese and Hindi. Most also translate the title into the local
   search words, for example "Detector de colores".
4. **Many ratings.** The leaders have 1,000 to 16,000 ratings. Most apps get 2 to 5 ratings per 1,000
   installs. Color Identifier Color Finder gets 21, which suggests an in-app rating prompt (an inference).
5. **A wider audience than designers.** Reviews come from color-blind people, people who match paint, and
   people who do crafts. The listings name these groups and their needs: "color blind", "paint matching",
   RAL codes, spoken color names.
6. **Rank feeds itself.** Installs and ratings raise the search rank, and the rank brings installs. Color
   Grab still ranks first for "color detector" and "color identifier camera" after almost six years
   without an update.
7. **Quality is not the cause.** Ratings are between 3.1 and 4.5. Color Detector - Live Cam Scan has 39%
   one-star ratings and 521K installs. Reviews of several apps complain about ad walls and a subscription
   of $14.99 per week. Such apps probably buy installs with advertising. Ad spend is not visible, so this
   is a guess.
8. **Press is a weak factor.** A search found only a 2015 how-to article and a 2019 review for Color Grab.

## Where our listing falls short

- The short description is "Pick colors live, build AI-powered palettes, and explore AlterChromatic
  worlds". It does not contain "camera", "HEX", "RGB" or "identify". Nobody searches for "AlterChromatic".
- "AI-powered" does not look true: the palettes come from harmony rules. Misleading listing text is a Play
  policy risk.
- The full description is 996 characters.
- The listing never says: color detector, color identifier, color finder, eyedropper, color blind, paint,
  designer.
- No rating is shown, and the app has no in-app review prompt.
- The app did not appear in the results of any of the 14 searches.

## What to do

1. Rewrite the short description with search words (80 characters at most), for example:
   "Identify colors with camera or photos. Get color name, HEX, RGB. Save palettes."
2. Remove "AI-powered" and "AlterChromatic worlds" from the listing unless the app really has them.
3. Write a longer full description with one section for each audience: color-blind people, paint matching,
   designers, developers.
4. In each translated listing, use the words that people search for in that language, in the title and in
   the short description.
5. Add the Play In-App Review prompt at a good moment, for example after the user saves a color.
6. Choose a position. "Color & Palette: Color Picker" sells "ad-free, zero data collected" and has the best
   rating in the field (4.6, 2% one-star). Our app is also free of ads, but it sends Firebase Analytics
   data, so it cannot claim "zero data" today.
7. Update often. 11 of the 12 apps above had an update in the last 14 months.
8. Plan for years, not months. A new app that ranks well gets tens of thousands of installs per year.

## Features that reviews ask for or praise

- Start in a mode that the user chooses, not always in the camera.
- Save favorite colors and group them.
- Show the same color name everywhere in the app.
- Type a number in place of moving a slider.
- White balance calibration against a white reference object (Color Grab; users trust it for paint).
- Export to design tools and share color cards as an image.
- No ads, a low one-time price for extras, and a developer who answers reviews.

## Limits of this study

- These are correlations from public listings. Ad spend, Play featuring, the split by country and
  retention are not visible.
- Review samples are the 3 or 4 reviews per app that Play shows first, in US English.
- Only Android and only Google Play. No iOS data.
- Our own listing in other languages was not checked on Play.
- Feature overlap was judged from titles, descriptions and reviews. The competitor apps were not used.

## What the top three apps look like inside

Static look at the three APK files from the Downloads folder (APKPure copies), made on 2026-12-12.
Nothing was installed or run. The files were read as archives: manifest, resource strings, bundled
files and the names of code packages.

| | Color Grab 3.9.2 | Color Harmony 3.4.1 | Color Picker (Gribanov) 11.1.1 |
|---|---|---|---|
| Download size | 7.8 MB | 30 MB | 13 MB |
| Min / target Android API | 16 / 29 | 26 / 36 | 29 / 37 |
| UI and language | Views, Java | Views + Navigation, Kotlin | Views, obfuscated |
| Camera | old Camera API | CameraX | CameraX / Camera2 |
| Storage | SQLite | Realm (8.5 MB native library) | not visible |
| Ads | AdMob | AdMob (banner, interstitial, rewarded) | AdMob |
| Purchases | Pro / Premium, "Remove Ads" | subscription, 30-day trial | "Remove ads" |
| Analytics | Firebase, Crashlytics | Firebase, Crashlytics | Firebase, Crashlytics |
| Account and cloud | no | yes (login, sync to own server) | no |
| Play In-App Review | in the package, plus its own "Rate the app" dialogs | yes | not found ("Rate this app" link) |
| Screens (activities) | 10 | 17 | 9 |

### Color Grab

- Built in 2021 with old parts: no Kotlin, the first Camera API, target API 29 (Android 10).
- Features that the strings show: calibration mode, white balance mode, mix colors, color conversions,
  side-by-side and blend full-screen views, paint the wallpaper with a color.
- Export formats: Adobe ASE and ACO, PNG samples, Corel XML, AutoCAD ACB, CSV.
- Color references: RAL Classic, RAL Design, RAL Effect, Federal Standard 595C, and more (see the deep study below).
- Google Play limits apps with an old target API: new users on newer Android versions do not see them.
  With target API 29, the market leader is probably hidden from many new phones. This follows from the
  Play policy; it was not checked on a device.

### Color Harmony

- The heaviest of the three: Realm, RxJava, Retrofit, two JSON libraries, login, cloud sync.
- Four tutorial screens: first run, guide, premium, and "what is new after the upgrade".
- The paywall text says: "Try it all out, and when you're ready to save or share, subscribe to Premium!"
  Saving and sharing are behind the subscription.
- Opens `.aco` swatch files from other apps.
- It is the only one of the three that uses the Play In-App Review prompt.

### Color Picker: Find Name & Code

- Small and focused: 9 screens, no login, no cloud, one purchase to remove ads.
- It is a share target. Another app can share an image to it (opens the image picker screen) or share
  text to it (opens the color database search).
- It has launcher shortcuts (long press on the app icon).
- 8 bundled color sets with 1,821 colors: common names 900, Material Design 256, traditional colors of
  Japan 228, RAL Classic 215, HTML 148, elementary 65, spectrum 7, achromatic 2. Each set has a
  description and a source.
- All color names are translated in full into 39 languages.
- Expert mode: color temperature, dominant wavelength, number of pixels to sample, white balance.
- CSV import and export for palettes and for history. "Similar colors" for each color.
- A sentence that lowers wrong expectations: "Color samples are for reference only. Displayed colors may
  vary from originals. Not intended for high-accuracy matching."
- Target API 37 and an update every few months.

### What this means for our app

1. **Our technology is not behind.** Compose, Room, CameraX and min API 26 are equal to or newer than all
   three. The gap is discovery and a few features, not the code base.
2. **Become a share target.** Our manifest has only the launcher entry. Accepting `ACTION_SEND` with
   `image/*` puts the app in the share sheet of every gallery app. This is a small change.
3. **Add launcher shortcuts** for camera, photo and saved colors.
4. **Group the color catalog into named sets with sources.** We have one list of 1,013 names. All three
   leaders have RAL Classic. Check the license terms of RAL before adding it.
5. **Finish the color name translations.** The search leader translates every name into 39 languages. Our
   localized catalogs are translated word by word and only in part.
6. **Add CSV export, and import if it is cheap.** Both camera leaders have it. We have CSS variables and
   HEX copy only.
7. **White balance or a white reference** is in both camera leaders, and reviews praise it for paint
   matching.
8. **Add the Play In-App Review prompt.** Two of the three do not have it, so this is a way to get ratings
   faster than they do.
9. **Stay small.** The app with the best search rank has 9 screens. Color Harmony pays for login, sync and
   a subscription with 30 MB and one-star reviews about the paywall.
10. **All three show ads and sell "remove ads".** An app with no ads is a real difference. Say it in the
    listing.
11. **Add an accuracy disclaimer** like the one above, in the usage guide.
12. **Color Grab's users are available.** The leader is unmaintained and probably hidden on new phones.
    Its search phrases ("color grab", "color detector", "color identifier camera") are the ones to target.

### Limits of the APK analysis

- The files came from APKPure, not from Google Play. The signing certificates name the expected
  developers (Loomatix Ltd., Powsty Software, Mikhail Gribanov), but they were not compared with Play.
- Static analysis only. A library in the package does not prove that the feature is in use.
- The code of two apps is obfuscated, so features were read from strings and screen names.
- Only structure and visible text were read. Do not copy their code, color lists or translations.

## Deep study: features, killer features, design structure

Made on 2026-12-12. Three sources were used:

- **Running the app** on the Android emulator (API 36, x86_64 with ARM64 translation).
- **Reading the code** with `dexdump` from the Android SDK: class names, method names, string constants
  and calls. This is disassembly, not full Java source. A decompiler (jadx) was not available.
- **Play Store screenshots** of the public listing, where the app could not run.

| App | Ran on the emulator | Code read | Listing screenshots |
|---|---|---|---|
| Color Grab | yes, all main screens | partly (code is obfuscated) | not needed |
| Color Harmony | onboarding only; then the Play license check asks for a Play sign-in | yes (class names are readable) | yes |
| Color Picker: Find Name & Code | no; the file has only a 32-bit ARM split, which the emulator cannot install | little (code is obfuscated and protected) | yes |
| Color & Palette: Color Picker | no APK | no | yes |

### Color Grab (Loomatix) - the measuring instrument

**Structure.** One main screen with two bottom tabs: the live camera and the list of picked colors.
Everything else is a dialog or a full-screen tool on top of that screen. The top bar has: buy Pro, pick
from a photo, export, delete all, settings, and a menu (tell a friend, interpretation language, rate,
about, help). On the color list a second toolbar acts on the selected color: conversions, full screen,
paint wallpaper, share, copy, mix, palettes, edit.

**Camera screen.**
- A strip at the top shows the live color: swatch, a plain-language name ("Yellow → Green"), a catalog
  name ("Clay Creek"), HEX and one more model. The two value cells can be set in the settings.
- Tap anywhere to capture. No shutter button. The first run shows one tip dialog: "Tap everywhere on
  the screen to pick the color in the viewfinder".
- The viewfinder has a target ring and corner marks that show when the reading is locked, with an
  optional beep ("Locking Indication", "Indication Beep Volume").
- Controls at the sides: zoom, exposure up and down, camera switch, flashlight, focus target, white
  balance mode, and white calibration.
- Each new control shows a one-time help dialog with a photo and numbered steps.
- The volume keys can speak the color name (text to speech). This serves blind and color-blind users.

**Color list.** Each row shows the catalog name, the plain-language name, RGB, HEX, HSV and the nearest
color in the chosen reference catalog ("~RAL 7034 \ Yellow grey"). Tap and hold for more options.

**Tools.**
- **Convert & Match.** One page with all values: HEX, RGB, HSV, HSL, Lab, CMYK, greyscale, lightness,
  darkness, web-safe, Hunter-Lab, CIE Lab, LCH. The drop-down at the top switches from conversions to a
  match against a catalog: RAL Classic, RAL Design, RAL Effect, NCS 1950, Federal Std. 595C, Australian
  AS2700, British Standard, CBCC China, JPMA Japan, Sherwin-Williams, PPG, Dulux, Glidden, Behr, Nippon,
  Benjamin Moore, and more below the fold.
- **Mix.** Two colors and a ratio slider give a third color. Any color model.
- **Palettes.** Harmony rules (analogous, complementary, triad, tetrad, monochromatic, compound, shades)
  give five swatches with check boxes; "Pick" adds the checked ones to the list.
- **Edit.** Three tall vertical sliders with step buttons, before and after swatches, "Modify" or "Add".
- **Export.** File name, format (Adobe ASE and others), destination: file or share.
- **Photo tool.** Picks colors or extracts a palette from a photo (it uses the median-cut quantizer of
  the AndroidX Palette library).

**Money.** A banner ad at the bottom of the color list (not on the camera). A full-screen ad after the
user returns from the photo tool. One purchase removes ads; the dialog says "Help Us. Be Pro!" and
apologizes for the ads.

**Ratings.** A "Rate the app" menu item, its own rate dialogs, and the Play review library.

**Killer features.**
1. **Paint and standard catalogs.** The app answers "which paint is this?" with RAL, NCS and brand
   names. This is the reason painters, decorators and car people use it.
2. **White calibration** with a white reference object, explained with a photo. It gives users a reason
   to trust the reading.
3. **Tap anywhere to capture** and a lock indicator. Picking is fast and feels exact.
4. **Export to design tools** (ASE, ACO, ACB, CSV).
5. **Spoken color names** with the volume keys.

**Weak points.** The design is from 2014: small grey icons without labels, dense text, dialogs on
dialogs. Settings are one long dialog. No dark theme. No update since 2021.

### Color Harmony (Powsty) - the palette workshop

**Structure.** A main screen with navigation tabs for palettes, favourites, collections and account. A
"+" menu creates one of four palette types, and each type has its own editor screen:

| Palette type | What it does |
|---|---|
| Harmonic | One base color and one of 10 rules: automatic, analogous, monochromatic, triad, tetradic, pentagon, complementary, left complementary, right complementary, split complementary. An angle slider tunes the rule. |
| Image | Colors from a photo (a histogram method that runs on several CPU cores; the listing calls it "AI-driven"). A slider sets the number of colors, up to 20. |
| Manual | The user adds every color. |
| Advanced (paid) | Mixes colors from several photos, manual colors and matching colors in one palette. It keeps versions (previous, next). |

**Details.**
- The color chooser has four tabs: RGB, HSV, CMYK and RAL. RAL is a first-class way to choose a color.
- Colors can come from the camera inside any editor ("Pocket color picker").
- Palettes: swipe right to make a favourite, swipe to delete, group into collections, pull to refresh.
- Tap and hold a swatch for details, copy HEX, or start a new palette from it.
- Output: save as image, share image, export an Adobe `.aco` file. The app also opens `.aco` files.
- Backup: export and import as a zip file. Cloud sync needs an account.

**Onboarding.** Seven pages: find matching colors, grab the atmosphere, pocket color picker, color data,
like and group, sync and backup, data collection. The last page is a consent check box for analytics,
ticked by default.

**Money.** A banner ad on most screens and ad rows inside the palette list. One purchase removes ads.
A subscription with a 30-day trial unlocks the Advanced palette, sync, and saving or sharing in some
editors. Premium is checked on six screens.

**Ratings.** The Play In-App Review prompt starts when the palette list opens, behind a small threshold
(the code compares against 4; the exact condition was not confirmed). The prompt comes after the user
has made something, not at the first start.

**Analytics.** Every important action is an event with parameters. Saving a palette logs the algorithm,
the color mode and the number of colors. The developer knows which harmony rules people use.

**Structure of the code.** Activities with ViewModels, list adapters with DiffUtil, Realm for data, and
the developer's own small framework for dependency injection and extensions (ads, billing, auth,
analytics, media). The login, sync and billing code is larger than the color code.

**Killer features.**
1. **Ten harmony rules with a live angle slider** and clear rule icons.
2. **Palettes from several photos** in one palette (paid).
3. **Organization**: favourites, collections, versions.
4. **RAL as a color mode.**

**Weak points.** 30 MB. Save and share are behind a subscription in places, and reviews complain. The
app cannot start without a Play account because of the license check.

### Color Picker: Find Name & Code (Mikhail Gribanov) - the search winner

Read from the listing screenshots, the manifest, the strings and the bundled data.

**Structure.** The camera is the home screen and fills it. A small icon row sits at the top: camera
settings, palette choice, history, expert mode, open image, menu. A solid band at the bottom is filled
with the detected color and shows the result: "97% COPPER" and "#AD6E33". Other screens: history, color
details, color database, custom palettes, palette editor, full-screen color, settings.

**Details.**
- **The match is a percentage.** "97% Copper" tells the user how close the name is. Similar colors show
  the difference as ΔE00 with a plain label: "Identical", "Nearly imperceptible". This means the app
  measures color difference with CIEDE2000.
- **Expert mode** overlays live panels on the camera: color temperature in kelvin, dominant wavelength
  in nanometers, luminance, RGB, CMY, CMYK with total ink, HSL. Each panel folds, and the user chooses
  which panels to show.
- **History** rows are filled with the color itself and show the match, HEX, source set and time.
- **Color database**: sets in three groups (general, design, specialized), each with an icon, a
  description, a color count and a strip that previews the colors. Search by name or HEX.
- **Custom palettes**: numbered rows with a name field and a HEX field. CSV import and export.
- **Settings**: the interface language and the database language are two separate settings. Sample area
  shape (circle or square, resizable), refresh rate (250 ms), pixels to sample (1024). Actions after a
  capture: copy to clipboard, take a screenshot, haptic feedback. Dark theme.
- It accepts images and text shared from other apps, and it has launcher shortcuts.
- It can serve the detected color as JSON on the local network.

**Money.** Ads, and one purchase to remove them.

**Killer features.**
1. **Instant answer on the first screen**: name, match percent and code, in a band of that color.
2. **Honest precision**: percent and ΔE00, plus a sentence that the result is for reference only.
3. **Expert mode** for people who want numbers. It is off by default, so the app stays simple.
4. **Named sets with sources** and full translation of names, with a separate database language.
5. **Listing screenshots with one benefit per image**: "Identify color names and codes", "Analyze
   scientific data", "View history of saved colors", "1,000+ colors in built-in palettes".

### Color & Palette: Color Picker (Ruslan Lepekha) - the closest to our concept

Read from the listing screenshots only.

- Three tabs at the top: Camera, Image, Palette.
- The result is a rounded card at the bottom: HEX and "≈ Orange". The "≈" sign says that the name is
  approximate.
- A floating bar under the card holds four icon actions.
- Palettes are thumbnails in a row; the colors of the open palette are a list below, each with delete,
  adjust and copy.
- The details sheet lists many models (also binary, XYZ, RYB, wavelength and frequency) and then shows
  harmonies as rows of swatches: complementary, split complementary, tetradic, triadic, analogous.
- A color wheel with a lightness slider and scheme icons.
- Soft pastel look, no ads, "zero data collected". Rating 4.6.

### Patterns that all of them share

1. **The answer is on the first screen.** Camera, color name and code are visible at once. No menu comes
   before the camera.
2. **A name is never bare.** It comes with a percent, a "≈" sign, or a catalog reference.
3. **Reference catalogs matter**, RAL first. Three of the four apps have RAL.
4. **The picked color fills the surface**: band, row or card. The color is the interface.
5. **Every model on one details page**, with copy for each line.
6. **History or a list is automatic.** A capture is saved without a question.
7. **Help comes at the moment of use**: one tip for one control, shown once.
8. **Money is ads plus "remove ads".** Only Color Harmony sells a subscription, and it is the one with
   paywall complaints.

### What this adds to our plan

Our home screen is a menu with four cards (live picking, gallery, color slider, color-blind enhancer).
The leaders open on the camera. Our own camera-on-open setting already goes in this direction.

1. **Show how close the name is.** Add a match percent or "≈" next to the color name, and compute the
   difference with CIEDE2000. Small change, high trust.
2. **Add an accuracy note** in the guide: screens and cameras change colors; the result is a reference.
3. **Plan reference catalogs** as named sets with a source. Start with free sets (HTML, Material). For
   RAL, NCS and paint brands, check the license first: these are trademarks, and several brands appear
   in Color Grab with a "®" sign.
4. **Consider a white reference step** for users who match paint. It is the most praised feature of
   Color Grab and nobody has rebuilt it in a modern design.
5. **Add an optional "expert" panel** (color temperature, luminance, CMYK) that is off by default.
6. **Add post-capture actions** as settings: copy to clipboard, haptic feedback.
7. **Speak the color name** as an accessibility action. Our color-blind enhancer shows that we already
   serve this group, and none of the modern apps does this well.
8. **Ask for a rating after a success**, the way Color Harmony does: after the user has saved a few
   colors or palettes.
9. **Make listing screenshots with one benefit per image** and a large caption.
10. **Keep the cozy look.** Color Grab is dated and Gribanov's app is plain. Color & Palette shows that a
    soft, ad-free app gets the best rating. Design is our advantage once people find the app.

### Limits of the deep study

- Only Color Grab was used in full. Color Harmony stopped at the license check, and Gribanov's app could
  not be installed on this emulator. A Play sign-in on the emulator, or a 64-bit copy of the APK, would
  allow both.
- The emulator camera shows a synthetic scene, so color accuracy was not compared.
- Code reading used disassembly. Statements about Color Harmony's rules for ads, premium and the review
  prompt come from method names and calls; the exact conditions were not all confirmed.
- CIEDE2000 in Gribanov's app is inferred from the "ΔE00" label in its listing screenshot.
- Nothing was done to get around the license check or the code protection.
- Use these notes for ideas. Do not copy code, catalogs, translations, icons or screen designs.
