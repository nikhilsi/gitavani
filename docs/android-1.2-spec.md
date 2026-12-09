# GitaVani Android 1.2: Spec

**Status:** reviewed, Dec 8, 2026. Version 2 answers all 41 findings in [docs/reviews/android-1.2-spec-review.md](reviews/android-1.2-spec-review.md) (the answers are at its end). Version 1 was 01d47db.  
**Task:** CenterEye #739  
**Inputs:** three reviews from Dec 8, 2026, each reading every file in full:
- [docs/reviews/2026-12-08-android-code-review.md](reviews/2026-12-08-android-code-review.md) (the code review, "CR")
- [docs/reviews/2026-12-08-ios-parity-target.md](reviews/2026-12-08-ios-parity-target.md) (the parity target, "PT")
- [docs/reviews/2026-12-08-android-platform-research.md](reviews/2026-12-08-android-platform-research.md) (the research, "RS")

"SR n" below points to finding n of the spec review.

---

## 1. Goal

Android 1.2.0 matches the iOS app on `main` (1.2 plus the Dec 8 fixes) feature for feature. It targets Android 17 and goes live on Google Play from the OmSpark LLC organization account, and on F-Droid and GitHub Releases at the same version.

It is the first app through the Android playbook. What we learn goes into a CenterEye card for ClearNews, AmritBani and the others.

Done when:
1. GitHub Releases and F-Droid have 1.2.0.
2. Google Play has 1.2.0 in production from the OmSpark account.
3. Every check in section 12 passes and the breaker pass findings are answered.
4. Nikhil's personal Play account is closed.

F-Droid and GitHub ship when the build is done. Google Play follows once the account transfer completes (SR 39).

## 2. Decisions (Nikhil, Dec 8, 2026)

1. Keep the app. Rebuild two parts fresh: audio and the chapter screen. Fix the rest in place.
2. Media3 for audio. No `media3-cast`, which pulls in proprietary Play services.
3. Target and compile against Android 17 (API 37). The lowest supported version stays Android 8 (API 26).
4. Split `gita_data.json` at build time.
5. The version is 1.2.0, versionCode 3. 1.1.0 is skipped; it was never released.
6. GitaVani moves to the OmSpark Play account by app transfer (requested and accepted Dec 8; Google support reviews next). The personal Play account closes after.
7. The Android playbook lives in a CenterEye card.

## 3. How parity works

1. **The iOS code is the reference.** PT describes it with file and line citations. Where iOS docs and iOS code differ, the code wins.
2. **Exact strings, sizes, orders and defaults come from PT.** This spec cites PT sections instead of copying them. It says how Android builds each piece and where Android differs.
3. **Odd but deliberate iOS behaviors are copied** (PT 5.2):
   - The verse screen and share show translations raw, with leading verse numbers and placeholders.
   - The verse screen's English and Hindi switch is local and resets on every verse. Android already does this, so CR defect 9 is not a defect.
   - Home search matches all 12 translator and language pairs.
   - Share uses the app's default language, not the verse screen's switch.
   - The Favorites sort resets to Recent on every visit.
4. **iOS bugs are fixed on both sides, not copied.** Section 14 lists them; they were fixed on Dec 8.
5. **Android conventions apply where the platforms differ.** Each one is named in section 13.

## 4. Platform and build

### 4.1 Versions

Read on Google's and JetBrains' pages on Dec 8, 2026 (RS 2). Pin them in `gradle/libs.versions.toml`.

| Piece | Now | 1.2 |
|---|---|---|
| Android Gradle Plugin | 8.9.1 | 9.5.3 |
| Gradle | 8.11.1 | 9.9.3 |
| Kotlin (and the Compose and serialization plugins) | 2.1.10 | 2.5.0 |
| compileSdk / targetSdk / minSdk | 35 / 35 / 26 | 37.2 / 37 / 26 |
| Compose BOM | 2024.12.01 | 2026.12.00 (Compose 1.13.1, Material3 1.5.0) |
| Navigation Compose | 2.8.5 | 2.10.2 |
| Lifecycle | 2.8.7 | 2.11.1 |
| activity-compose | 1.9.3 | 1.13.0 |
| core | core-ktx 1.15.0 | core 1.19.1 (core-ktx is now an empty artifact) |
| kotlinx-serialization-json | 1.7.3 | 1.13.0 |
| Media3 (exoplayer, session) | none | 1.11.1. Take 1.12.0 only if it is stable when step 5 starts; it was at rc01 on Dec 8 |

The latest stable of each (Nikhil, Dec 8, 2026). Kotlin's compatibility table doesn't list AGP 9.5 or Gradle 9.9 yet (RS 2); the build, unit tests, lint and a release build pass with them on JDK 17 and 25, with no compatibility warnings (step 1, Dec 8). The app compiles against 37.2, Android 17's December update, because Compose 1.13.1 needs 37.1 or later. That changes no runtime behavior; the target stays 37.

### 4.2 Build changes

1. AGP 9 has Kotlin built in. Drop the `org.jetbrains.kotlin.android` plugin. Keep the Compose and serialization plugins at 2.5.0, which aligns the built-in Kotlin to 2.5.0 (RS 2).
2. **Java (SR 15).** Bytecode target 17: `compileOptions` source and target 17 and Kotlin `compilerOptions.jvmTarget = JVM_17`. No toolchain block and no committed daemon-JVM criteria file. Gradle runs on Android Studio's bundled JDK locally, which is JDK 25 since Rabbit 3, and on JDK 17 in CI. Step 1 confirmed AGP 9.5.3, Kotlin 2.5.0 and Gradle 9.9.3 build, test and lint on both (Dec 8).
3. Remove unused dependencies: `datastore-preferences`, `ui-tooling-preview` and the debug `ui-tooling` (CR 4.1). Delete the unreferenced `res/drawable/ic_launcher_*.xml` and the dead code CR 4.1 lists.
4. **Test-only AndroidX libraries (SR 32):** `compose-ui-test-junit4` (with `ui-test-manifest` in debug), `ui-test-junit4-accessibility`, `androidx.test:runner`, `androidx.test.ext:junit`, `androidx.test.uiautomator`, `espresso-intents`. None ships in the app.
5. **Media3's futures (SR 30).** `MediaController.Builder.buildAsync()` returns a Guava future. Await it with `addListener` on the main executor. No new library. Guava comes in with Media3 (Apache-2.0); CLAUDE.md and the Android docs say so.
6. An adaptive launcher icon with a monochrome layer for Android 13 themed icons (CR 21). Same artwork.
7. **Debug-only test hooks (SR 32).** Intent extras in debug builds that mirror the iOS launch arguments (PT 0) the tests and the sweep need: open a chapter (with Continue Reading's verse and open flag), open a verse or a route, start playback, pick a theme, fill Favorites. Release builds ignore them. A search hook wasn't needed: the UI tests type into the field.
8. Version: `versionName = "1.2.0"`, `versionCode = 3`. Add `fastlane/metadata/android/en-US/changelogs/3.txt`.

### 4.3 CI

Two workflows (step 1):
1. **`android-check.yml`, on every push to `main` that touches android/ or data/:** unit tests and lint, then `assembleRelease` from a clean checkout with no `keystore.properties`, run from android/GitaVani/app, the subfolder F-Droid uses (SR 40). That is F-Droid's unsigned build. The configuration cache is on for every build (`gradle.properties`).
2. **`release.yml`, on a release tag:** unit tests and lint first, then the signed APK and AAB, as today. The trigger narrows from `v*` to `v[0-9]+.[0-9]+.[0-9]+`. The job fails if the tag doesn't match `versionName` (SR 41).
3. A Gradle cache.

### 4.4 Store rules this brings

1. **Edge to edge** can't be turned off at target 36+ (RS 3). Every screen handles insets (section 7.1).
2. **Predictive back** is on by default. Nothing may rely on `onBackPressed` (RS 3).
3. **Any window size.** At target 37 the app must work resizable on large screens, with no orientation lock (RS 3). From April 2027 Play also requires foldable quality: fill the display and keep state, playback included, across rotation, fold and resize (RS 3).
4. **Background audio on Android 17** needs a foreground service started from a user action while the app is visible. Media3's `MediaSessionService` covers it (RS 3, RS 4).
5. **Low-memory phones (found in step 1, Dec 8).** On the Android 8 emulator, whose apps get a 48 MB heap, the app crashes at launch with OutOfMemoryError reading the 36 MB file into one string. The released 1.0.0 (F-Droid, GitHub) crashes the same way. Section 5 fixes it; 5.7's pass mark runs on that emulator.
6. **16 KB pages** are required for updates from Feb 1, 2027. With DataStore gone, the one native library left should be Compose's. Check every release build (section 12).
7. **Size.** Play's base limit is 500 MB. The APK is about 141 MB. No Play Asset Delivery, whose library F-Droid can't take (RS 3).

### 4.5 F-Droid and tags

1. **The recipe today** (fdroiddata `metadata/com.nikhilsi.gitavani.yml`, read Dec 8): `subdir: android/GitaVani/app`, `gradle: yes`, `UpdateCheckMode: Tags`, `AutoUpdateMode: Version`, `License: MIT`. It builds from source, unsigned.
2. Every dependency stays open source. Media3 is Apache-2.0 and brings Guava, also Apache-2.0 (RS 4).
3. The data task in section 5 reads the repo's `data/` folder, which F-Droid's clone includes. Nothing in the recipe removes it.
4. **One tag pattern (SR 41).** Android releases are tagged `vX.Y.Z` (`v1.2.0`), matching `versionName`. F-Droid reads tags, and the release workflow fires on that pattern only. iOS releases don't use `v` tags. The older `v1.0.0-android` tag stays as history.
5. A version F-Droid's build server can't handle yet would fail after the tag (SR 40). The clean unsigned CI build in 4.3 catches most of that early. If F-Droid still fails, their build log says why.

## 5. Data: split at build time

1. **One source.** `data/gita_data.json`, `data/chant_data.json` and `data/word_times.json` are the only copies Android uses. The Android assets stop carrying their own copies of `gita_data.json` and `chant_data.json`. The iOS app keeps its copies and doesn't change.
2. **The task (SR 11, SR 12).**
   - A typed task class: an abstract `DefaultTask` with `@InputFiles` for the three files and an `@OutputDirectory`. It touches no `Project` at execution, so it works with Gradle's configuration cache.
   - Registered with `tasks.register`, and wired in with `androidComponents { onVariants { it.sources.assets?.addGeneratedSourceDirectory(task, SplitData::outputDir) } }`. AGP 9 removed the old variant hooks.
   - Inputs come from `rootProject.layout.projectDirectory.dir("../../data")`. The Gradle root is `android/GitaVani`.
   - It writes JSON with Groovy's `JsonGenerator` and `disableUnicodeEscaping()`. Groovy escapes Devanagari by default, which nearly doubles the files. It writes one chapter at a time.
3. **What it writes:**
   - `gita_core.json`: metadata, chapters and verses without `commentaries`. About 5 MB.
   - `commentary/1.json` to `commentary/18.json`: each verse id's commentaries. About 31 MB in all.
   - `chant_data.json` and `word_times.json`, copied unchanged. Android gets word timings for the first time.
4. **Its own checks**, which fail the build: 18 chapters, 701 verses, the same number of commentaries out as in, and no `\u09` escapes in the output. It prints the output sizes.
5. **Loading (SR 14).**
   - At startup, off the main thread: `gita_core.json`, then `chant_data.json`, optional, as on iOS (PT 0). `word_times.json` loads at startup with them, also optional (built in step 8).
   - The core model's `Verse` drops `commentaries`. A separate commentary model reads the chapter files.
   - A chapter's commentaries load on `Dispatchers.IO` the first time a verse in that chapter shows. Meanwhile the commentary section keeps a fixed-height placeholder. If the file fails, it shows PT 1.4's "No commentary available for this language."
   - The cache (`LruCache`) is sized in bytes, a sixth of the heap limit and at most 16 MB, about one chapter on a 48 MB heap, and is cleared in `onTrimMemory` (changed by the steps 1 and 2 breaker pass).
   - Nothing else reads commentaries: search, share, Favorites, word follow and Learn don't (SR 14 checked).
6. **A crash guard.** If loading still runs out of memory, show the error screen instead of crashing (CR 11).
7. **Proof (SR 33).** Before and after, on an API 26 emulator with `hw.ramSize=1024` and a small `vm.heapSize`, and on the Pixel 8a:
   - cold start with `adb shell am start -W`, the median of 5 runs, plus the time to "data ready" from the app's own log line;
   - the Java heap after loading, from `dumpsys meminfo`;
   - pass mark: the new build loads and opens chapter 18's commentary on the small emulator without running out of memory.
   Record the numbers in this doc.

   **Results (Dec 8, 2026, debug builds; the medians of the clean runs).** Two different timings, not to be compared with each other: "process start to data loaded" comes from logcat timestamps (the same method for both builds); "data ready" is the app's own log line, timing the load itself. First-frame times (`am start -W`) were about 590 ms on the Pixel with both builds and 135 to 175 ms on the Android 8 emulator: the first frame is the loading screen, which the split doesn't change.

   | | Before the split | After |
   |---|---|---|
   | Pixel 8a, Android 17: process start to data loaded | about 2.15 s | about 1.6 s |
   | Pixel 8a: Java heap after loading | 79 MB | 30 MB |
   | Android 8 emulator, 48 MB per-app heap | crashes at launch (OutOfMemoryError), as the released 1.0.0 does | data ready in about 160 ms; 14 to 20 MB of Java heap; verse 18.66 opens with its commentary (chapter 18's 3.8 MB file) |

   The split build writes a 5.10 MB core file and 31.07 MB of commentaries in 18 files, with all 701 verses and 11,189 commentaries.
8. **The data scripts (SR 13).** `scripts/build_word_timings.py`, `build_chant_data.py` and `validate_gita_data.py` stop writing or checking an Android asset copy; they keep `data/` and the iOS copy. CLAUDE.md's project tree changes to match.

## 6. Audio: rebuilt on Media3

Two players, as on iOS (PT 2.1). The old `AudioService` goes away. Both players use audio usage media and **content type music**, so a notification sound ducks the recitation for a moment instead of pausing it, as on iOS (SR 3).

### 6.1 What "leaving a screen" means (SR 1)

iOS stops audio in `onDisappear`, which doesn't fire on rotation or the app going to the background. On Android:
1. **Leaving a screen** means the current navigation destination changes away from it: an observer on `navController.currentBackStackEntryFlow`, plus the destination ViewModel's `onCleared()` for pops. It covers the top bar's arrow, the system back gesture and predictive back alike.
2. It is never composition disposal (`onDispose`), which fires on every rotation, fold and resize. And it is never `ON_STOP`, which fires when the screen locks.
3. **The app going to the background** is the activity's `ON_STOP` with `isChangingConfigurations` false.
4. The checks in steps 5 and 7 rotate, fold, resize and lock the phone while playing. Chapter playback continues through all of them.

### 6.2 The verse player

An in-app ExoPlayer with no media session and no notification. It serves the verse screen's Play and Learn's reciter.
1. Behavior per PT 2.1.1:
   - Tap Play on the playing verse to pause. Tap on a paused verse to resume. Tap on another verse to start it from the top.
   - Always 1x.
   - It stops on leaving the verse screen (6.1), on a verse change and on opening Learn. This fixes CR defect a.
   - It pauses when the app goes to the background (6.1.3) and when headphones come out (`setHandleAudioBecomingNoisy(true)`).
   - **A call pauses it for good (SR 2).** ExoPlayer would resume after a short focus loss. When the suppression reason becomes `PLAYBACK_SUPPRESSION_REASON_TRANSIENT_AUDIO_FOCUS_LOSS`, call `pause()`. iOS doesn't resume either.
2. **End and errors (SR 10).** At the end of the verse, or on a playback error, it goes back to "not loaded": `stop()` and `clearMediaItems()`, which also gives up audio focus. The next tap starts the verse over.
3. **Learn's reciter** plays a stretch of the verse with Media3's clipping on the media item. The MP3s are constant bitrate, so the stretch starts exactly (SR checked). A stretch returns when it ends, is stopped or pauses for any reason. Cleanup runs in a `finally`, which fixes CR defect c. While a lesson is open, headphone handling is off, as on iOS (the take itself is discarded by Learn's own rules).

### 6.3 The chapter player

A `MediaSessionService` (`PlaybackService`) owns an ExoPlayer and a MediaSession.

**Who owns what (SR 8):**
1. The app's `MediaController` lives in an activity-scoped holder. It connects in the activity's `onStart` and is released in `onStop`. The player bar's controls stay disabled until it connects.
2. The service owns the state that must survive the screen going away: "this chapter played to its end", saving the reading place while a verse is loaded (a `Player.Listener` in the service writes `ReadingProgress`). The speed is the app's: each load applies the saved `playbackSpeed` (changed in step 6).

**Playback:**
1. Before the first Play, nothing is in the player. Previous and Next before Play only move the UI's starting verse, which the reading view highlights. The first Play loads the chapter's verses as the playlist, one media item per verse, at that verse (SR 9). So no notification appears before anything plays, as on iOS, where the lock screen controls start on the first Play.
2. Behavior per PT 2.1.2: Play, pause and resume; the start index rule; Play from This Verse; Next; moving keeps playing or paused; the end of the chapter unloads it and remembers it ended.
3. **Previous (SR 4).** The service wraps ExoPlayer in a `ForwardingSimpleBasePlayer` whose previous action runs `ReadingLogic`'s rule: restart the verse after more than 2 s of listening (media time divided by speed), else go back a verse. The player bar, the lock screen and headset buttons all go through it. ExoPlayer's own cutoff is in media time and can't match at 0.25x or 2x.
4. **Unload (SR 9)** is `stop()` then `clearMediaItems()`, which also removes the notification. It runs on leaving the chapter screen (6.1) and on opening the chapter's search (PT 2.1.7).
5. Speed per PT 2.1.2: seven speeds, saved as `playbackSpeed`, applied at once, pitch held at 1.0.
6. The screen stays on while playing.

**Lock screen and notification:**
1. Media3 builds them from the session (RS 4). Title "Chapter 2, Verse 47", album "Bhagavad Gita", artist "GitaVani" (PT 2.1.5).
2. **Artwork (SR 27):** a bundled square PNG made from the store icon (512 px), assets/now_playing.png, set as `artworkUri` (asset:///now_playing.png). Not `artworkData`: the bytes would travel with every verse of the playlist to each controller, about 20 MB for a long chapter (changed in step 6). The adaptive launcher icon is XML, which the notification can't use.
3. **Commands (SR 5).** The media notification controller and any other outside controller get only play and pause, next, previous, stop, prepare, and the commands that read what's playing (changed after the steps 5 and 6 breaker pass, which found queue changes, repeat, shuffle and speed still open to them). So the scrubber can't be dragged, as on iOS, and nothing outside can break the chapter's end or the Previous rule. The service also refuses any media id that isn't a bundled recording. The app's own controller keeps the default commands. Next turns off on the last verse by itself. The session publishes Previous's cutoff (2 s of listening, as media time) so controllers guess the same verse before the service answers.
4. **Tapping the notification (SR 6)** brings the app back to the chapter screen: `setSessionActivity` with a PendingIntent from the launcher intent, and `MainActivity` becomes `singleTop`. Never a second copy of the activity.
5. Headset and Bluetooth buttons work through the session.
6. **Interruptions** per PT 2.1.6. A call pauses the chapter, which resumes after it only if it was playing (ExoPlayer's default). Headphones out pause it.
7. **Swiping the app away (SR 7)** stops playback: `onTaskRemoved` calls `pauseAllPlayersAndStopSelf()`. On iOS, swiping the app away stops audio too.
8. **A long pause (SR 34).** After 10 minutes paused, Media3 takes the service out of the foreground and may stop it. When the reading view finds no loaded player, it treats the chapter as unloaded: the player bar shows the starting verse, as after any unload.
9. **Manifest (SR 29).** Permissions `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK` and `WAKE_LOCK` (the chapter player holds a local wake mode while it plays). Media3's `ACCESS_NETWORK_STATE` is removed in the manifest: the app plays only bundled files (final breaker). The service with `foregroundServiceType="mediaPlayback"` and only the `androidx.media3.session.MediaSessionService` intent filter. No `MediaButtonReceiver`: playback resumption isn't built. No notification permission: media notifications are exempt (RS 3).

### 6.4 Word follow

1. While the reading view is visible and a verse is loaded, read the player's position ten times a second.
2. The lit word comes from PT 2.1.4's rules: line spans from `chant_data.json`, word starts from `word_times.json`, and the token matching against the displayed Sanskrit and Roman text.
3. The reading view draws the lit word in the theme background color on a `highlightBarColor` fill, with an `AnnotatedString` background span.
4. Nothing is computed while the reading view isn't visible. It catches up on return, as on iOS.

## 7. Screens

### 7.1 App shell

1. **Insets on every screen.** The verse screen's Previous and Next bar (CR 5), onboarding (CR 6), the player bar and any custom bottom bar pad for the system navigation bar. Search result lists pad for the keyboard (SR 25). Landscape handles the display cutout.
2. **System bar icons** are dark on the three light themes and light on Dusk (PT 0).
3. **No white flash (SR 28).** On Android 12 and later the system draws the splash before any app code. When the reader changes theme, the app calls `setSplashScreenTheme` with the matching splash theme, so the next launch starts in that theme's colors. On Android 8 to 11, four window themes, one per app theme, picked from the saved theme before the first frame. The loading and error screens use the theme's colors and PT 0's texts (CR 12).
4. **Routes** per PT 0: a chapter place with an optional verse and an "open the verse" flag; "settings", "help", "about", "favorites"; any other route is a verse id. Navigation Compose 2.10.2 with string routes. An unknown verse id shows "Verse not found", as on iOS, not verse 1.1 (SR 25).
5. **Back (SR 18).** Predictive back is on. With a search open, the first back closes the search (`BackHandler(enabled = searchOpen)`); in a chapter it then returns to the saved verse, as closing does. The next back leaves the screen. Leaving by any route does the cleanup in 6.1.
6. **Keyboard.** Every destination change hides the keyboard and clears focus, from the same observer as 6.1, so system back is covered too.
7. **Top bars** per the table in PT 0. The verse screen has no title; "Chapter X, Verse Y" is the first line of its content, as on iOS (SR 25).
8. **Window sizes (SR 22, SR 23).**
   - The reading view's content is capped at 720 dp and Learn's at 700 dp, centered. The theme background fills the rest.
   - The default font size is 22 when the smallest screen width is 600 dp or more at first launch, else 18. That default is saved at first launch, so folding or rotating never changes it.
   - The player bar is one row when the window is under 480 dp tall (PT 1.3's compact height).
9. **What survives rotation, fold and resize (SR 17):** search text and whether search is open, the summary expansion, the Favorites sort within a visit, a Learn take in progress, the scroll position, and playback (the service owns it). Per-verse states (the translation switch, the commentary expansion) reset when the verse changes and aren't saved per page. A saved "first appearance done" flag keeps Continue Reading from pushing the verse screen again on return or rotation.

### 7.2 Onboarding

PT 1.1: four pages, their text, Next and Get Started, Skip. "11 scholars" (fixed in both apps on Dec 8). Pager with dots. Skip and the button clear the navigation bar. It shows while the data loads, as on iOS, not after (SR 25).

### 7.3 Home

PT 1.2:
1. The cover header, the Continue Reading banner and the 18 chapter rows.
2. Search: a search field opened from the top bar, prompt "Search verses...".
   - The matching and snippet rules from PT 2.3, with the query trimmed (fixed on iOS Dec 8).
   - Fewer than 2 characters on leaving closes and clears the search. A real search stays, with its results, for coming back from a verse.
   - Filtering runs off the main thread after the 300 ms debounce (CR 4.4).
   - Snippet cuts use the one cut function in section 8.

### 7.4 Chapter: the reading view (rebuilt)

PT 1.3 entire. On Android:
1. A `LazyColumn` with the header, then one row per verse.
2. **Header:** title, subtitle, summary with Read more and Show less, and the translation menu: a dropdown with "English" and "Hindi" sections, the current one checked (PT 1.3).
3. **Verse rows:** "Verse N" and a chevron, Sanskrit, Roman letters when on, one translation by the reading-view rule (PT 2.12), and the caption when the translator differs.
4. **The current verse:** the highlight fill, the 4 dp bar at the start edge, and the lit word (6.4). Before the first Play, a start chosen with Previous or Next (6.3) is current, as iOS's paused load is; the top verse alone isn't highlighted, as on iOS.
5. **Tap** opens the verse screen. **Long press** opens a menu with "Play from This Verse", also a TalkBack custom action. Hidden while searching.
6. **Player bar** (PT 1.3): position text, the speed menu, Previous, Play or Pause, Next, Follow. Every control at least 48 dp.
7. **Search:** a field always visible at the top, prompt "Search this chapter...".
   - Opening it hides the header and the player bar and unloads the player.
   - It scrolls to the first match on each new query.
   - Closing it returns to the verse that was at the top before search opened, and saves that verse as the place with screen "chapter" (SR 20).
   - Matching per PT 2.3.
8. **Follow:** when the current verse changes and Follow is on, scroll it to the top with `animateScrollToItem`'s default animation, or `scrollToItem` when the system's animations are off (SR 24). iOS uses 0.35 s ease-in-out, which a lazy list can't set exactly.
9. **Coming and going** per PT 1.3:
   - First appearance with a starting verse (Continue Reading): scroll to it, and push the verse screen once if its flag is set (7.1.9).
   - Back from a verse in the same chapter: scroll to the verse the reader swiped to, or put the same verse back at the top.
   - Back from a verse that swiped into another chapter: leave that place alone.
   - Back while the chapter search is still open: the search stays open, and the verse opened becomes the place to return to when it closes (SR 20).
10. **Saving the place** (PT 2.5, SR 20): only the reader's own scrolling saves, not the app's scrolls: a drag and its fling, and the verse at the top when the reader leaves the screen, which also covers TalkBack, keyboard and mouse scrolling. Nothing saves while the header is at the top or search is open. While a verse is loaded, the service saves the recited verse instead (6.3).
11. **Re-anchoring:** a change of text size, Roman letters, language, translator or width puts the verse at the top back at the top. Use the list state's first visible item.

### 7.5 Verse screen

Keep the pager and the sections. Fix and align with PT 1.4:
1. The bottom bar clears the navigation bar (CR 5). No title in the top bar (7.1.7).
2. Audio stops on leaving the screen (6.1), except when Learn covers it.
3. The translator shown first follows the verse-screen rule (PT 2.12): the saved author if the verse has it, else Prabhupada or Tejomayananda, else the first alphabetically. Today Android picks the first alphabetically (CR defect d).
4. The action bar: equal-width buttons that show words when all of them fit, icons alone when not (PT 1.4, CR 22). At least 52 dp tall.
5. Learn shows only when the device can learn and the verse's `learn` flag is set.
6. Commentary per PT 1.4: the language order Hindi, English, Sanskrit; the saved language and author; the 1,500-character cut with Read more; the loading placeholder (5.5).
7. Previous and Next and the swipe step through all 701 verses across chapters. Every change stops the audio and saves the place with screen "verse".
8. Every chip, switch and button is at least 48 dp tall.

### 7.6 Learn

Keep it (CR 6). Fixes:
1. Buttons on the accent color use `textOnAccentColor`, so Dusk's Learn buttons stop failing contrast (CR 7).
2. Android 13 shows the indeterminate download bar, not one stuck at 0% (CR 13).
3. Catch every exception in calibration, recording and Hear My Try, and show PT 2.2's messages instead of crashing (CR 14).
4. A take is discarded on the app going to the background (6.1.3), not on rotation, and rotation doesn't restart the Listen step (CR 15, SR 1).
5. Disabled buttons look disabled (CR 16).
6. Granting the microphone runs setup once (CR 17).
7. The reciter plays on the verse player (6.2.3).
8. **A text sweep (SR 26):** step titles, buttons, tips and messages match PT 1.5 and 2.2. Android's own setup states (its speech model download and the recognizer not answering) stay, and section 13 lists them.

### 7.7 Favorites, Settings, About, Help

1. **Favorites** per PT 1.6. The snippet follows the reading-view rule with the verse number removed, cut at 120 characters (section 8). The remove heart is 48 dp with the label "Remove from favorites".
2. **Settings** per PT 1.7. The theme tiles, the language switch and the Roman letters switch report their selected state to TalkBack. The slider and the switch have labels, as iOS now does.
3. **About** per PT 1.8. The version comes from the build. The license line waits on Nikhil's decision (section 16).
4. **Help** per PT 1.9, the 15 items, with Android wording where iOS names its own pieces: "Dynamic Type", "iOS 27" and "a one-time download from Apple". The Share item describes the image card (CR defect d). Drafted in chat for Nikhil's OK before it's built (writing rule 28).

### 7.8 Share

PT 2.6:
1. The image card, 1,440 px wide, fixed sizes, on the current theme.
2. The translator: the default language, then the saved author, else Prabhupada or Tejomayananda, else the first alphabetically. Raw text.
3. The image alone, with PT 2.6's text format only if the image fails.
4. **A height cap (SR 19).** Some saved translators' "translations" run to 35,000 characters, which would make a bitmap about 200 MB. Above 8,000 px tall, share the text format instead. Catch `OutOfMemoryError` around rendering and encoding.
5. Render and encode off the main thread. A new cache file name per share (CR 19).

## 8. Shared logic

1. A new `ReadingLogic.kt` ports iOS's `Services/ReadingLogic.swift`: both translator rules with the usability filter and number stripping, chapter search matching, the start index and Previous rules, the speeds and their labels, the lit-word rule and token matching, and reading `lastReadScreen`.
2. Unit tests port every case in `ios/ReadingLogicTests`, so both apps are held to the same answers.
3. **Cuts (SR 16).** One function cuts text at a character count, counting with `java.text.BreakIterator`. Its unit tests use English and Latin text only: grapheme counting changed in JDK 20, and CI runs JDK 17. Devanagari cut checks run as instrumented tests on API 37. A Devanagari cut may land a character or two away from iOS's. That's fine: the cut only decides where "..." goes.

## 9. Settings and storage

Android's keys already use iOS's names (`gitavani_settings` and `gitavani_progress`). Keep them; nothing migrates.

Add, with PT 2.7's defaults:
- `followAlong` (true)
- `playbackSpeed` (1)
- `lastReadScreen` ("" reads as "verse")
- `learnSeenNotCheckedNote` (false), if Android doesn't store it yet

`fontSize`: the default from 7.1.8, saved at first launch.

## 10. Themes, type and accessibility

1. **Colors:** port PT 2.8's values exactly, including `highlight`, `highlightBar` (the accent) and `textOnAccent` (the background). Fill the Material color scheme from them, so Material buttons get readable text (CR 7).
2. **One check for both apps:** extend `scripts/check_theme_contrast.py` to read `AppTheme.kt` too. It fails if the two apps' colors differ or any pair drops below its ratio.
3. **Font size:** the slider value is used as sp. Android's sp already includes the system font scale, so it isn't applied twice (PT 4.14). Offsets per PT 2.9.
4. **Fonts (SR 25):** "GitaVani" in the serif family on Home, About and the share card; tabular digits for "Verse N of M"; line heights from iOS's: the font's natural line height plus iOS's spacing, about 1.2 times the size plus the spacing for Latin text, and Devanagari's own natural height, which is already taller (corrected after the steps 7 to 9 breaker pass; it was font size plus the spacing, which set Sanskrit lines tighter than iOS). The sweep checks that italic Roman letters with diacritics render.
5. **Large text (SR 23).** The action bar drops its words when they don't fit. The speed label stops growing at font scale 1.5. Follow goes icon-only at font scale 1.5 or more. The Play icon is 48 dp scaled, capped at 64 dp.
6. **TalkBack:** labels and values mirror PT 2.10's VoiceOver strings. Switches, chips and theme tiles report their selected state. Each verse row reads as one item with PT 1.3's label.
7. **Touch targets** at least 48 dp.
8. **Test tags** match iOS's identifiers: `chapter.row.N`, `chapter.summary`, `player.bar`, `favorite.preview`.

## 11. Build order

Each step writes its own tests and ends with them passing, a commit and push, a checkpoint and a comment on #739 (SR 36).

1. **Toolchain and CI:** the versions in 4.1, target 37, dependencies cleaned, the CI jobs in 4.3 including the clean unsigned build. The app builds and runs unchanged on the API 37 and API 26 emulators. Confirm Gradle on JDK 25 and 17.
2. **Data split** (section 5), with the numbers, and the data scripts updated. Check the F-Droid recipe's subfolder and tag reading against the new layout. `./gradlew assembleRelease lint` passes with the configuration cache on (SR 12).
3. **ReadingLogic** port with its tests (section 8). It comes before the screens that use it.
4. **Shell and fixes:** insets, splash and window themes, colors, keyboard, back and the leaving rule (6.1), the debug test hooks. Then the small fixes: chapter search hiding, the share and verse-screen translator rules, the share height cap, Learn's hardening and text sweep.
5. **Verse player** on Media3. Learn's reciter moves to it. `AudioService` is deleted. Done when rotation, the lock screen and the background behave per 6.1 and 6.2.
6. **Chapter player:** the service, the controller holder, the Previous rule, the commands, the notification and lock screen, the player bar. Done when the audio checks in 12.5 pass and rotation, fold and lock keep playback going.
7. **Reading view:** the header, rows, translation menu, current verse, re-anchoring, coming and going, place saving.
8. **Word follow** (6.4).
9. **Chapter search** and its return rules.
10. **Home search, Continue Reading, Favorites, Settings keys.** The Help, About and onboarding text, drafted for Nikhil's OK.
11. **Large screens:** tablet and foldable layouts, resize.
12. **Sweeps and the breaker pass:** the screenshot sweep (with foldable screenshots for the store), accessibility, 16 KB, memory, docs.
13. **Release** (section 15).

The iOS fixes in section 14 were done on Dec 8 as their own step.

## 12. Testing

The Android version of the ios-testing card's method.

1. **Unit:** ReadingLogic, the cut function (English and Latin), the scorer fixtures (already there), and the data task's own checks.
2. **UI tests** (Compose, on emulators, using the debug hooks in 4.2.7):
   - onboarding;
   - Home search: open, close, back closes it first, return from a result;
   - a chapter: Play, Pause, Next, Previous, speed, Follow, Play from This Verse;
   - opening a verse and leaving by the system back gesture, with the audio stopped (UiAutomator or `adb shell input swipe` from the edge, on a gesture-navigation emulator);
   - Continue Reading to both screens, with no second push on return;
   - Favorites, Settings, the share intent (Espresso-Intents);
   - rotation keeping state.
3. **Accessibility checks** with Compose's accessibility checks, on the API 37 images only; they need API 34 or later.
4. **Screenshot sweep:** 4 themes, font scales 1.0, 1.3 and 2.0, phone, tablet and foldable, gesture and 3-button navigation. Look at every image for clipped text and overlap, as AmritBani's sweep does. Keep the foldable shots for the store listing (SR 39).
5. **Audio (SR 34):**
   - **A call:** `adb emu gsm call 5551234`, then `adb emu gsm cancel 5551234`. The verse player stays paused; the chapter player resumes only if it was playing.
   - **A notification sound** ducks the recitation and doesn't pause it.
   - **Headset buttons:** `adb shell input keyevent KEYCODE_MEDIA_PLAY_PAUSE` and `KEYCODE_MEDIA_NEXT`, `KEYCODE_MEDIA_PREVIOUS`. At 0.5x, Previous 0.5 s into a verse goes back a verse; 3 s in (1.5 s of media, 3 s of listening) it restarts the verse, where ExoPlayer's own rule would go back. With the screen off, injected keys are dropped; use `adb shell cmd media_session dispatch play-pause`, which takes the headset button's path.
   - **The notification tap** lands on the same chapter screen with one activity (`adb shell dumpsys activity activities`).
   - **Swiping the app away** stops playback.
   - **Android 17's background audio check:** with `adb shell cmd audio set-enable-hardening throw`, play a chapter, lock the phone, pause and play from the lock screen; pause for more than 10 minutes, then play from the lock screen and the headset key; send verse audio to the background. The app doesn't crash, and `adb shell dumpsys audio` shows no hardening entry for the app.
   - **Headphones out**, on the Pixel if a set is at hand. The emulator can't send that signal. Otherwise it's marked not tested.
6. **Predictive back (SR 21):** start a back swipe from a verse opened from the reading view, cancel it, then finish one. The place, the scroll and the player state match a single clean back.
7. **Memory and startup** per 5.7.
8. **16 KB:** `zipalign -c -P 16 -v 4 <apk>` on the release APK, confirm the only native library is Compose's, and run on the 37.2 16 KB emulator image.
9. **Devices:** emulators at API 37 (phone, tablet, foldable), API 26, and the 37.2 16 KB image. The Pixel 8a over adb when Nikhil connects it. Nikhil tests on the Pixel himself at the very end (Dec 8); the checks that need hands, headphones or a real phone are kept in a list for then. UI tests run through scripts/android-ui-tests.sh, which targets the test emulator only.
10. **Breaker pass:** a separate agent attacks the finished app and the docs. Every finding is fixed or answered under `docs/reviews/`.

## 13. Where Android differs from iOS, and why

1. **Touch targets** are 48 dp, Android's guideline, against iOS's 44 pt.
2. **Icons** are Material icons chosen one by one for each SF Symbol.
3. **Search** is an Android search field, and back closes it first. Its other open, close and return rules match iOS.
4. **The lock screen and notification** are Android's system media controls, built by Media3 from the session.
5. **Learn** uses Android's on-device recognizer, Android 13 and up. Its "Not checked" results differ from iOS's, because the recognizer differs. Android has two setup states of its own: its speech model download, and the recognizer not answering.
6. **Rotation keeps a Learn take.** iOS discards a take when the app goes inactive; a rotation on Android is not that.
7. **The reading view is a lazy list**, and Follow uses the list's default scroll animation instead of iOS's exact 0.35 s ease.
8. **The verse screen is a pager** whose pages slide with the finger. iOS changes verse after a 50 pt drag with a 0.2 s animation.
9. **Large fonts** scale nonlinearly on Android 14 and later, so the caps in 10.5 are font-scale numbers, not iOS's text size categories.
10. **Other apps' music.** ExoPlayer takes full audio focus. Music GitaVani paused may not resume on its own when GitaVani pauses; iOS tells other apps they can resume.
11. **Devanagari cuts** can land a character or two away from iOS's (section 8).
12. **Onboarding's colors.** Onboarding uses the app's default theme, Sattva, so it is light even when the phone is in dark mode. iOS uses the system's colors and goes dark. Following the system would also need the window, the bars and the first-launch splash to follow it, for one screen seen once (breaker step 4, finding 11).

## 14. Fixes found on the iOS side

Found by the parity target. Fixed on `main` on Dec 8 (cf4250b) and shipping in the next iOS release; Android gets the same:
1. Learn: "Try Again" after "Learn isn't available on this device." left a spinner forever. Fixed.
2. Settings: VoiceOver labels on the Roman letters switch and the font slider. Fixed.
3. "12 scholars" became 11 in onboarding and About, in both apps. Fixed.
4. Home search trims the query. Fixed on iOS; Android in step 10.
5. The docs errors in PT 5.1 in `docs/chant-coach-spec.md` and `docs/architecture.md`. Fixed.
6. The data license is an open decision (section 16).

## 15. Release

1. **Developer verification, before the tag (SR 37).** Check in the verification console whether proving ownership of the GitHub and F-Droid keys needs Google's `adi-registration.properties` snippet in the app's assets. If it does, it goes into 1.2.0 before the tag. After the transfer, confirm com.nikhilsi.gitavani shows under the OmSpark account, then register Nikhil's own key and F-Droid's key.
2. **Before the tag (final breaker):**
   - F-Droid's build server: confirm it can run Gradle 9.9.3 and install compile platform 37.2 (its buildserver image and recent fdroiddata builds). If not, ask on the F-Droid recipe before tagging.
   - F-Droid's listing comes from the tagged commit: refresh fastlane's full_description.txt (it still says "New in 1.1") and the phone screenshots, both drafted for Nikhil's OK, and add changelogs/3.txt.
   - Run the full UI suite on the test emulators and look through a fresh sweep.
3. **GitHub Releases and F-Droid:** tag `v1.2.0` on `main`. The release workflow builds the APK and AAB. F-Droid picks up the tag; check its listing shows 1.2.0.
4. **Google Play** (OmSpark account, after the transfer completes):
   - Check the account's production access as soon as the transfer completes (SR 39).
   - Internal testing, checked on the Pixel. Recreate testers; test groups didn't move.
   - App content: confirm the app's trader status, add the terms link, the foreground service declaration with a video of starting chapter playback, data safety (no data collected), content rating, target audience, ads (none).
   - Store listing: text and screenshots for 1.2, drafted for Nikhil's OK. Foldable screenshots come from the sweep.
   - Production on Nikhil's go.
5. **A terms page** at gitavani.app/terms, drafted for Nikhil's OK.
6. **Close the personal Play account** once the package shows under the OmSpark account in the verification console. Ask support to refund its fee.
7. **The playbook:** a CenterEye card, readable from every area (Nikhil, Dec 8, 2026). It records each step this release took and what it taught. docs/android-playbook.md points to it.

## 16. Open questions for Nikhil

1. **The data license (SR 38). Settled Dec 8, 2026:** LGPL-3.0, the more open one (Nikhil: "which ever is more open"). The upstream repository (vedicscriptures/bhagavad-gita) is GPL-3.0 on GitHub, and `gita_data.json`'s metadata says GPL-3.0. Its author, Pt. Prashant Tripathi (62 of its 66 commits), publishes the same data on Kaggle under the GNU LGPL 3.0 (Kaggle's API, Dec 8; last updated Dec 7, 2026). The apps, store text and README already say LGPL-3.0, so nothing changes; About names the Kaggle listing in step 10.
2. **The terms page wording,** when its draft is ready.
3. **The commentary language picked for the reader. Settled Dec 8, 2026 (Nikhil: "Yes agree"):** iOS saves it only on a tap now, as Android does; it ships in iOS's next build. Both apps follow the app language until the reader picks one.
