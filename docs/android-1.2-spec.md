# GitaVani Android 1.2: Spec

**Status:** draft for review, Dec 8, 2026  
**Task:** CenterEye #739  
**Inputs:** three reviews from Dec 8, 2026, each reading every file in full:
- [docs/reviews/2026-12-08-android-code-review.md](reviews/2026-12-08-android-code-review.md) (the code review, "CR")
- [docs/reviews/2026-12-08-ios-parity-target.md](reviews/2026-12-08-ios-parity-target.md) (the parity target, "PT")
- [docs/reviews/2026-12-08-android-platform-research.md](reviews/2026-12-08-android-platform-research.md) (the research, "RS")

---

## 1. Goal

Android 1.2.0 matches the iOS app on `main` (1.2 plus the Dec 8 readability fixes) feature for feature. It targets Android 17 and goes live on Google Play from the OmSpark LLC organization account, and on F-Droid and GitHub Releases at the same version.

It is the first app through the Android playbook. What we learn gets written down for ClearNews, AmritBani and the others.

Done when:
1. Google Play has 1.2.0 in production from the OmSpark account.
2. GitHub Releases and F-Droid have 1.2.0.
3. Every check in section 12 passes and the breaker pass findings are answered.
4. Nikhil's personal Play account is closed.

## 2. Decisions (Nikhil, Dec 8, 2026)

1. Keep the app. Rebuild two parts fresh: audio and the chapter screen. Fix the rest in place.
2. Media3 for audio. No `media3-cast`, which pulls in proprietary Play services.
3. Target and compile against Android 17 (API 37). The lowest supported version stays Android 8 (API 26).
4. Split `gita_data.json` at build time.
5. The version is 1.2.0, versionCode 3. 1.1.0 is skipped; it was never released.
6. GitaVani moves to the OmSpark Play account by app transfer (requested and accepted Dec 8; Google support reviews next). The personal Play account closes after.

## 3. How parity works

1. **The iOS code is the reference.** PT describes it with file and line citations. Where iOS docs and iOS code differ, the code wins.
2. **Exact strings, sizes, orders and defaults come from PT.** This spec cites PT sections instead of copying them. It says how Android builds each piece and where Android differs.
3. **Odd but deliberate iOS behaviors are copied** (PT 5.2):
   - The verse screen and share show translations raw, with leading verse numbers and placeholders.
   - The verse screen's English and Hindi switch is local and resets on every verse. Android already does this, so CR defect 9 is not a defect: the iOS code resets it too.
   - Home search matches all 12 translator and language pairs.
   - Share uses the app's default language, not the verse screen's switch.
   - The Favorites sort resets to Recent on every visit.
4. **iOS bugs are fixed on both sides, not copied** (section 14).
5. **Android conventions apply where the platforms differ.** Each one is named in section 13.

## 4. Platform and build

### 4.1 Versions

All read on Google's and JetBrains' pages on Dec 8, 2026 (RS 2). Pin the exact versions in `gradle/libs.versions.toml`.

| Piece | Now | 1.2 |
|---|---|---|
| Android Gradle Plugin | 8.9.1 | 9.4.1 |
| Gradle | 8.11.1 | 9.8.1 |
| Kotlin (and the Compose and serialization plugins) | 2.1.10 | 2.5.0 |
| compileSdk / targetSdk / minSdk | 35 / 35 / 26 | 37 / 37 / 26 |
| Compose BOM | 2024.12.01 | 2026.12.00 (Compose 1.13.1, Material3 1.5.0) |
| Navigation Compose | 2.8.5 | 2.10.2 |
| Lifecycle | 2.8.7 | 2.11.1 |
| activity-compose | 1.9.3 | 1.13.0 |
| core | core-ktx 1.15.0 | core 1.19.1 (core-ktx is now an empty artifact) |
| kotlinx-serialization-json | 1.7.3 | 1.13.0 |
| Media3 (exoplayer, session) | none | 1.11.1, or 1.12.0 if it is stable when step 4 starts (it raises Media3's minSdk to 24, below our 26) |

Why AGP 9.4.1 and not 9.5.3, the newest: Kotlin's compatibility table lists Kotlin 2.5.0 as supported with AGP up to 9.4.1 and Gradle up to 9.8.1. It doesn't list AGP 9.5 yet (RS 2). AGP 9.4.1 compiles against API 37 and 37.2. Move to 9.5 when Kotlin's table covers it.

### 4.2 Build changes

1. AGP 9 has Kotlin built in. Drop the `org.jetbrains.kotlin.android` plugin. Keep the Compose and serialization plugins at 2.5.0, which aligns the built-in Kotlin to 2.5.0 (RS 2).
2. Move `kotlinOptions` to `compilerOptions`. Java toolchain 17.
3. Remove unused dependencies: `datastore-preferences`, `ui-tooling-preview` and the debug `ui-tooling` (CR 4.1). Delete the unreferenced `res/drawable/ic_launcher_*.xml` and the dead code CR 4.1 lists.
4. Add test-only AndroidX libraries: `compose-ui-test-junit4` (with `ui-test-manifest` in debug), `androidx.test:runner`, `androidx.test.ext:junit`. They don't ship in the app.
5. Add an adaptive launcher icon with a monochrome layer for Android 13 themed icons (CR 21). Same artwork.
6. Version: `versionName = "1.2.0"`, `versionCode = 3`. Add `fastlane/metadata/android/en-US/changelogs/3.txt`.
7. Terminal builds use Android Studio's bundled JDK: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"` (RS 6). Android Studio Rabbit 3 (2026.2.3) is installed and supports AGP up to 9.5.

### 4.3 CI

`.github/workflows/release.yml` keeps building the signed APK and AAB on `v*` tags. Add:
1. Unit tests and lint on every push to `main` and on tags. Today CI never runs the scorer tests (CR 5).
2. A Gradle cache.

### 4.4 Store rules this brings

1. **Edge to edge** can't be turned off at target 36+ (RS 3). Every screen handles insets (section 7.1).
2. **Predictive back** is on by default. Nothing may rely on `onBackPressed` (RS 3).
3. **Any window size.** At target 37 the app must work resizable on large screens, with no orientation lock (RS 3). From April 2027 Play also requires foldable quality: fill the display and keep state, playback included, across rotation, fold and resize (RS 3).
4. **Background audio on Android 17** needs a foreground service started from a user action while the app is visible. Media3's `MediaSessionService` covers it (RS 3, RS 4).
5. **16 KB pages** are required for updates from Feb 1, 2027. The app has two small native libraries from AndroidX. Check every release build (section 12).
6. **Size.** Play's base limit is 500 MB. The APK is about 141 MB. No Play Asset Delivery, whose library F-Droid can't take (RS 3).

### 4.5 F-Droid

1. Every dependency stays open source. Media3 is Apache-2.0 and brings Guava, also Apache-2.0 (RS 4).
2. The release build must still succeed without the keystore, as F-Droid builds it unsigned.
3. The data task in section 5 reads from the repo's `data/` folder. F-Droid clones the whole repo, so the path works. Confirm against the fdroiddata recipe before tagging.
4. Check which tag pattern the recipe reads (`v1.0.0` and `v1.0.0-android` both exist).

## 5. Data: split at build time

1. **One source.** `data/gita_data.json`, `data/chant_data.json` and `data/word_times.json` are the only copies Android uses. The Android assets stop carrying their own copies of `gita_data.json` and `chant_data.json`. The iOS app keeps its own copies and doesn't change.
2. **A Gradle task** in `app/build.gradle.kts` generates the assets into the build folder on every build:
   - `gita_core.json`: metadata, chapters and verses, with each verse's `commentaries` removed.
   - `commentary/1.json` to `commentary/18.json`: one file per chapter, mapping each verse id to its commentaries.
   - `chant_data.json` and `word_times.json`, copied unchanged. Android gets word timings for the first time.
   - The task uses Groovy's JSON parser, which ships with Gradle. No new build dependency.
   - It declares inputs and outputs, so Gradle skips it when nothing changed.
   - It checks its own output: 18 chapters, 701 verses, and the same number of commentaries out as in. It fails the build otherwise.
3. **Loading.** At startup, off the main thread: `gita_core.json`, then `chant_data.json` and `word_times.json` (each optional, as on iOS, PT 0). A chapter's commentary file loads the first time a verse in that chapter opens, then stays cached for the session.
4. **A crash guard.** If loading still runs out of memory, show the error screen instead of crashing (CR 11).
5. **Proof.** Measure cold start time and peak memory before and after, on a low-end emulator (Android 8, small RAM) and on the Pixel 8a. Record the numbers in this doc.
6. `scripts/build_word_timings.py` keeps writing `data/word_times.json` and the iOS copy. Android reads `data/` directly, so the script needs no Android copy.

## 6. Audio: rebuilt on Media3

Two players, as on iOS (PT 2.1). The old `AudioService` goes away.

### 6.1 The verse player

An in-app ExoPlayer with no media session and no notification. It serves the verse screen's Play and Learn's reciter.
1. Behavior per PT 2.1.1:
   - Tap Play on the playing verse to pause. Tap on a paused verse to resume. Tap on another verse to start it from the top.
   - Always 1x.
   - It stops on a verse change, on leaving the screen by any route (the system back gesture included, which fixes CR defect a), and on opening Learn.
   - It pauses when the app goes to the background, when another app takes audio focus (a call), and when headphones come out.
2. Audio focus and headphones: ExoPlayer's own handling, with `handleAudioFocus = true`, `setHandleAudioBecomingNoisy(true)`, usage media and content type speech. Google says speech should pause, not duck (RS 3).
3. Learn's reciter plays a stretch of the verse with Media3's clipping on the media item. It returns when the stretch ends or is stopped. Cleanup runs in a `finally`, which fixes CR defect c.

### 6.2 The chapter player

A `MediaSessionService` (`PlaybackService`) owns an ExoPlayer and a MediaSession. The reading view talks to it through a `MediaController`.
1. The playlist is the chapter's verses in order, one media item per verse.
2. Behavior per PT 2.1.2: Play, pause and resume; the start index rule; Play from This Verse; Previous with the 2-second listening rule; Next; moving keeps playing or paused; the end of the chapter unloads it and remembers it ended.
3. It unloads on leaving the chapter screen in any direction and on opening the chapter's search (PT 2.1.7).
4. Speed per PT 2.1.2: seven speeds, saved as `playbackSpeed`, applied at once, pitch held at 1.0.
5. The screen stays on while playing.
6. While loaded, the verse being recited (or stepped to) is saved as the reading place, with screen "chapter" (PT 2.5).
7. **Lock screen and notification.** Media3 builds them from the session (RS 4).
   - Title "Chapter 2, Verse 47", album "Bhagavad Gita", artist "GitaVani", artwork the app icon (PT 2.1.5).
   - Commands: play, pause, next, previous. Next is off on the last verse. No seeking, as on iOS: remove the seek commands from the session's available commands.
   - Headset and Bluetooth buttons work through the session.
8. **Interruptions** per PT 2.1.6. ExoPlayer pauses on focus loss and resumes after a short loss only if it was playing. Headphones out pause it.
9. **Manifest.** Permissions `FOREGROUND_SERVICE` and `FOREGROUND_SERVICE_MEDIA_PLAYBACK`. The service with `foregroundServiceType="mediaPlayback"` and the Media3 intent filters (RS 4). No notification permission is needed: media notifications are exempt (RS 3).
10. **The task swiped away.** Media3's default: playing continues, paused stops the service.

### 6.3 Word follow

1. While the reading view is visible and a verse is loaded, read the player's position ten times a second.
2. The lit word comes from the rules in PT 2.1.4: line spans from `chant_data.json`, word starts from `word_times.json`, and the token matching against the displayed Sanskrit and Roman text.
3. The reading view draws the lit word in the theme background color on a `highlightBarColor` fill, with an `AnnotatedString` background span.
4. Nothing is computed while the reading view isn't visible. It catches up on return, as on iOS.

## 7. Screens

### 7.1 App shell

1. **Insets on every screen.** The verse screen's Previous and Next bar (CR 5), onboarding (CR 6), the player bar and any custom bottom bar pad for the system navigation bar. Landscape handles the display cutout.
2. **System bar icons** are dark on the three light themes and light on Dusk (PT 0).
3. **No white flash.** Four window themes, one per app theme. The activity picks the saved one before drawing, so Dusk doesn't start white (CR 12). The loading and error screens use the theme's colors and PT 0's texts.
4. **Routes** per PT 0: a chapter place with an optional verse and an "open the verse" flag; "settings", "help", "about", "favorites"; any other route is a verse id. Navigation Compose 2.10.2 with string routes.
5. **Back.** Predictive back on. Leaving a screen by the system gesture does the same cleanup as the top bar's arrow.
6. **Keyboard.** Every navigation hides the keyboard and clears focus, as on iOS (PT 0).
7. **Top bars** per the table in PT 0.
8. **Window sizes.**
   - The reading view's content is capped at 720 dp and Learn's at 700 dp, centered. The theme background fills the rest of the screen.
   - The default font size is 22 on screens 600 dp wide or more, 18 otherwise (PT 2.7).
   - In landscape on a phone, the player bar is one row (PT 1.3).
9. **State survives rotation, fold and resize:** search text, expansions, the Favorites sort within a visit, a Learn take in progress, and playback (the service owns it). Use `rememberSaveable` where `remember` is used today (CR 10, CR 4.6).

### 7.2 Onboarding

PT 1.1: four pages, their text, Next and Get Started, Skip. Fix "12 scholars" to 11 on both platforms (section 14). Pager with dots. Skip and the button clear the navigation bar.

### 7.3 Home

PT 1.2:
1. The cover header, the Continue Reading banner and the 18 chapter rows.
2. Search: a search field opened from the top bar, prompt "Search verses...".
   - The matching and snippet rules from PT 2.3, with the query trimmed (section 14).
   - Fewer than 2 characters on leaving closes and clears the search. A real search stays, with its results, for coming back from a verse.
   - Filtering runs off the main thread after the 300 ms debounce (CR 4.4).
   - Snippet cuts count characters as people see them, not code units, using `BreakIterator` (PT 4.22).

### 7.4 Chapter: the reading view (rebuilt)

PT 1.3 entire. On Android:
1. A `LazyColumn` with the header, then one row per verse. iOS uses a non-lazy stack; lazy is fine here and faster.
2. **Header:** title, subtitle, summary with Read more and Show less, and the translation menu. The menu is a dropdown with "English" and "Hindi" sections, the current one checked (PT 1.3).
3. **Verse rows:** "Verse N" and a chevron, Sanskrit, Roman letters when on, one translation by the reading-view rule (PT 2.12), and the caption when the translator differs.
4. **The current verse:** the highlight fill, the 4 dp bar at the start edge, and the lit word (section 6.3).
5. **Tap** opens the verse screen. **Long press** opens a menu with "Play from This Verse", also offered as a TalkBack custom action. It is hidden while searching.
6. **Player bar** (PT 1.3): position text, the speed menu, Previous, Play or Pause, Next, Follow. Every control at least 48 dp. Compact landscape layout.
7. **Search:** a field always visible at the top, prompt "Search this chapter...".
   - Opening it hides the header and the player bar and unloads the player.
   - It scrolls to the first match on each new query.
   - Closing returns to the verse that was at the top before search opened.
   - Matching per PT 2.3.
8. **Follow:** when the current verse changes and Follow is on, scroll it to the top over 0.35 s. Jump instead when the system's animations are off (PT 2.1.3).
9. **Coming and going** per PT 1.3: open at a starting verse for Continue Reading, push the verse screen when its flag is set, and the three return-from-verse cases.
10. **Re-anchoring:** a change of text size, Roman letters, language, translator or width puts the verse at the top back at the top. Use the list state's first visible item.

### 7.5 Verse screen

Keep the pager and the sections. Fix and align with PT 1.4:
1. The bottom bar clears the navigation bar (CR 5).
2. Audio stops on leaving the screen by any route, except when Learn covers it (CR defect a).
3. The translator shown first follows the verse-screen rule (PT 2.12): the saved author if the verse has it, else Prabhupada or Tejomayananda, else the first alphabetically. Today Android picks the first alphabetically (CR defect d).
4. The action bar: equal-width buttons that show words when all of them fit, icons alone when not (PT 1.4, CR 22). At least 52 dp tall.
5. Learn shows only when the device can learn and the verse's `learn` flag is set.
6. Commentary per PT 1.4: the language order Hindi, English, Sanskrit; the saved language and author; the 1,500-character cut counted as people see characters, with Read more.
7. Previous and Next and the swipe step through all 701 verses across chapters. Every change stops the audio and saves the place with screen "verse".
8. Every chip, switch and button is at least 48 dp tall.

### 7.6 Learn

Keep it (CR 6). Fixes:
1. Buttons on the accent color use `textOnAccentColor`, so Dusk's Learn buttons stop failing contrast (CR 7).
2. Android 13 shows the indeterminate download bar, not one stuck at 0% (CR 13).
3. Catch every exception in calibration, recording and Hear My Try, and show PT 2.2's messages instead of crashing (CR 14).
4. Rotation keeps a take and doesn't restart the Listen step (CR 15). On Android a rotation isn't the app going inactive.
5. Disabled buttons look disabled (CR 16).
6. Granting the microphone runs setup once (CR 17).
7. The reciter plays on the verse player (section 6.1).

### 7.7 Favorites, Settings, About, Help

1. **Favorites** per PT 1.6. The snippet follows the reading-view rule with the verse number removed, cut at 120 characters as people see them. The remove heart is 48 dp with the label "Remove from favorites".
2. **Settings** per PT 1.7. The theme tiles, the language switch and the Roman letters switch report their selected state to TalkBack. The slider and the switch have labels (section 14 fixes the same gap on iOS).
3. **About** per PT 1.8. The version comes from the build. The license line waits on section 14's check.
4. **Help** per PT 1.9, the 15 items, with Android wording where iOS names its own pieces: "Dynamic Type", "iOS 27" and "a one-time download from Apple". The Share item describes the image card (CR defect d). Drafted in chat for Nikhil's OK before it's built (writing rule 28).

### 7.8 Share

PT 2.6:
1. The image card, 1,440 px wide, fixed sizes, on the current theme.
2. The translator: the default language, then the saved author, else Prabhupada or Tejomayananda, else the first alphabetically. Raw text.
3. The image alone, with PT 2.6's text format only if the image fails.
4. Render and encode off the main thread. A new cache file name per share (CR 19).

## 8. Shared logic

1. A new `ReadingLogic.kt` ports iOS's `Services/ReadingLogic.swift`: both translator rules with the usability filter and number stripping, chapter search matching, the start index and Previous rules, the speeds and their labels, the lit-word rule and token matching, and reading `lastReadScreen`.
2. Unit tests port every case in `ios/ReadingLogicTests`, so both apps are held to the same answers.
3. Character counting for cuts uses `java.text.BreakIterator`.

## 9. Settings and storage

Android's keys already use iOS's names (`gitavani_settings` and `gitavani_progress`). Keep them; nothing migrates.

Add, with PT 2.7's defaults:
- `followAlong` (true)
- `playbackSpeed` (1)
- `lastReadScreen` ("" reads as "verse")
- `learnSeenNotCheckedNote` (false), if Android doesn't store it yet

`fontSize` defaults to 18, or 22 on screens 600 dp wide or more.

## 10. Themes, type and accessibility

1. **Colors:** port PT 2.8's values exactly, including `highlight`, `highlightBar` (the accent) and `textOnAccent` (the background). Fill the Material color scheme from them, so Material buttons get readable text (CR 7).
2. **One check for both apps:** extend `scripts/check_theme_contrast.py` to read `AppTheme.kt` too. It fails if the two apps' colors differ or any pair drops below its ratio.
3. **Font size:** the slider value is used as sp. Android's sp already includes the system font scale, so it isn't applied twice (PT 4.14). Offsets per PT 2.9.
4. **Large text:** the action bar drops its words when they don't fit. The speed label is capped. Follow goes icon-only at large font scales.
5. **TalkBack:** labels and values mirror PT 2.10's VoiceOver strings. Switches, chips and theme tiles report their selected state. Each verse row reads as one item with PT 1.3's label.
6. **Touch targets** at least 48 dp.
7. **Test tags** match iOS's identifiers: `chapter.row.N`, `chapter.summary`, `player.bar`, `favorite.preview`.

## 11. Build order

Each step ends with its tests passing, a commit and push, a checkpoint and a comment on #739.

1. **Toolchain:** the versions in 4.1, target 37, dependencies cleaned. The app builds and runs unchanged on the API 37 and API 26 emulators.
2. **Data split** (section 5), with the before and after numbers.
3. **Shell and fixes:** insets, window themes, colors, keyboard, back. Then the small fixes: chapter search hiding, the share and verse-screen translator rules, Learn's hardening.
4. **Verse player** on Media3. Learn's reciter moves to it. `AudioService` is deleted.
5. **ReadingLogic** port with its tests.
6. **Chapter player and reading view:** the playback service, the reading view, the player bar, word follow, chapter search.
7. **Home search, Continue Reading, Favorites, Settings keys.** The Help, About and onboarding text, drafted for Nikhil's OK.
8. **Large screens and state:** tablet and foldable layouts, rotation and resize.
9. **Tests, sweeps, the breaker pass, docs.**
10. **Release** (section 15).

## 12. Testing

The Android version of the ios-testing card's method.

1. **Unit:** the ReadingLogic tests, the scorer fixtures (already there), and the data task's checks.
2. **UI tests** (Compose, on emulators), walking through:
   - onboarding;
   - Home search: open, close, return from a result;
   - a chapter: Play, Pause, Next, Previous, speed, Follow, Play from This Verse;
   - opening a verse and going back by gesture, with the audio stopped;
   - Continue Reading to both screens;
   - Favorites, Settings, the share intent firing;
   - rotation keeping state.
3. **Accessibility checks** in the UI tests with Compose's accessibility checks.
4. **Screenshot sweep:** 4 themes, font scales 1.0, 1.3 and 2.0, phone, tablet and foldable, gesture and 3-button navigation. Look at every image for clipped text and overlap, as AmritBani's sweep does.
5. **Audio:**
   - The lock screen and notification controls.
   - Headset buttons sent with adb.
   - Another app's audio taking focus.
   - Android 17's background audio check: `adb shell cmd audio set-enable-hardening throw` (RS 3).
   - Headphones out, on the Pixel if a wired or Bluetooth set is at hand. Otherwise this one is marked not tested.
6. **Memory and startup**, before and after the split (section 5).
7. **16 KB:** `zipalign -c -P 16` on the release APK, and a run on the 37.2 16 KB emulator image.
8. **Devices:** emulators at API 37 (phone, tablet, foldable), API 26, and the 37.2 16 KB image. The Pixel 8a over adb when Nikhil connects it. Nikhil doesn't test Android himself (Nov 10).
9. **Breaker pass:** a separate agent attacks the finished app and the docs. Every finding is fixed or answered under `docs/reviews/`.

## 13. Where Android differs from iOS, and why

1. **Touch targets** are 48 dp, Android's guideline, against iOS's 44 pt.
2. **Icons** are Material icons chosen one by one for each SF Symbol.
3. **Search** is an Android search field. Its open, close and return rules match iOS.
4. **The lock screen and notification** are Android's system media controls, built by Media3 from the session.
5. **Learn** uses Android's on-device recognizer, Android 13 and up. Its "Not checked" results differ from iOS's, because the recognizer differs.
6. **Rotation keeps a Learn take.** iOS discards a take when the app goes inactive; a rotation on Android is not that.
7. **The reading view is a lazy list.** It looks and behaves the same.

## 14. Fixes found on the iOS side

The parity target found these. They get fixed right away on `main` and ship in the next iOS release. Android gets the same fix.
1. Learn: "Try Again" after "Learn isn't available on this device." leaves a spinner forever (`LessonModel.swift:68-71, 85, 117-120`).
2. Settings: the Roman letters switch and the font slider have no VoiceOver labels.
3. Onboarding and About say "12 scholars". The data has 11 translators (12 translator and language pairs). The store text and README already say 11.
4. Home search matches the untrimmed query, so a trailing space becomes part of it. Trim it on both platforms.
5. The data license: About and the store text say LGPL-3.0; `gita_data.json` and `docs/architecture.md` say GPL-3.0. Check the upstream project's license, then make every place agree.
6. The docs errors in PT 5.1: `docs/chant-coach-spec.md` (background audio, headphones, the 10 s check, the data format) and `docs/architecture.md` (diagrams, the iPad font default, the commentary order).

## 15. Release

1. **Google Play** (OmSpark account, after the transfer completes):
   - Internal testing, checked on the Pixel.
   - Recreate testers; test groups didn't move with the transfer.
   - App content: confirm the app's trader status, add the terms link, the foreground service declaration with a video of starting chapter playback, data safety (no data collected), content rating, target audience, ads (none).
   - Store listing: text and screenshots for 1.2, drafted for Nikhil's OK.
   - Production on Nikhil's go.
2. **A terms page** at gitavani.app/terms, drafted for Nikhil's OK.
3. **GitHub Releases and F-Droid:** tag v1.2.0 on `main`. The release workflow builds the APK and AAB. F-Droid picks up the tag; check its listing shows 1.2.0.
4. **Developer verification:** confirm com.nikhilsi.gitavani sits with the OmSpark account after the transfer. Register Nikhil's own key (the GitHub APK) and F-Droid's key.
5. **Close the personal Play account** and ask support to refund its fee.
6. **The playbook:** a CenterEye card, readable from every area (Nikhil, Dec 8, 2026). It records each step this release took and what it taught, for ClearNews, AmritBani and the others. docs/android-playbook.md points to it.

## 16. Open questions for Nikhil

1. The terms page wording, when its draft is ready.

Decided: the Android playbook lives in a CenterEye card (Nikhil, Dec 8, 2026).
