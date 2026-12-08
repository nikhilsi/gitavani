# GitaVani Android: inventory and code review

Reviewed Dec 8, 2026. Read-only. Every Kotlin file under `android/GitaVani/app/src` (main, debug, test) was read in full, as were the manifests, resources, ProGuard rules, Gradle files, the CI workflow, the fastlane text files, the Android docs and the Android section of CURRENT_STATE.md. The two JSON assets were inspected with Python, not read whole. No build was run, so anything that needs a device or a build is marked UNVERIFIED.

Paths below are relative to `android/GitaVani/app/src/main/java/com/nikhilsi/gitavani/` unless they start with `android/`, `docs/`, `.github/` or `fastlane/`.

---

## 1. File map

### Kotlin, main (38 files, 5,872 lines)

| File | Lines | What it does |
|---|---|---|
| GitaVaniApp.kt | 5 | Empty `Application` subclass. |
| MainActivity.kt | 132 | Single activity. Turns on edge to edge, creates `GitaViewModel`, registers AudioService with `ProcessLifecycleOwner`, switches system bar icons per theme, shows Loading, Error, Onboarding or the NavHost. Debug builds take `openVerse` / `openLesson` extras. |
| model/Chapter.kt | 15 | `@Serializable` chapter (number, verse count, names, meaning, summary). |
| model/Verse.kt | 14 | `@Serializable` verse (id, slok, transliteration, translations, commentaries). |
| model/Translation.kt | 17 | `Translation` and `Commentary` (author, language, text). |
| model/Language.kt | 11 | Enum HINDI, ENGLISH, SANSKRIT with JSON names. |
| model/LocalizedText.kt | 15 | en/hi pair with `forLanguage` and `oppositeLanguage`. |
| model/GitaData.kt | 21 | Top-level JSON wrapper and metadata. |
| model/ChantData.kt | 44 | Word-by-word and Learn data from chant_data.json: lines, parts, sound keys, audio spans. |
| data/GitaDataService.kt | 75 | Reads both JSON assets on Dispatchers.IO, builds lookup maps. |
| audio/AudioService.kt | 114 | MediaPlayer wrapper: play/pause/stop a verse, `playLine` for Learn, pauses on app background. |
| state/AppSettings.kt | 167 | SharedPreferences + StateFlow for font size, language, transliteration, word-by-word, theme, preferred authors, onboarding flag, favorites (JSON list). |
| state/ReadingProgress.kt | 30 | Last chapter and verse in prefs. |
| state/LearnProgress.kt | 44 | Learn status per verse (Learning, Learned) as JSON in prefs. |
| theme/AppTheme.kt | 68 | Four color themes as data. |
| theme/Theme.kt | 46 | Maps AppTheme onto a Material3 color scheme, provides `LocalAppTheme`. |
| viewmodel/GitaViewModel.kt | 53 | Activity-scoped AndroidViewModel holding every service; starts the data load. |
| ui/navigation/NavGraph.kt | 161 | String routes and the NavHost with 8 destinations. |
| ui/chapters/ChapterListScreen.kt | 368 | Home: header, global search, Continue Reading banner, chapter list. |
| ui/chapters/ChapterDetailScreen.kt | 288 | Chapter summary card, in-chapter search, verse list (first line of each verse). |
| ui/chapters/ChapterRowItem.kt | 73 | One chapter row. |
| ui/common/ResumeReadingBanner.kt | 70 | Continue Reading card. |
| ui/common/HelpScreen.kt | 177 | Static help list (12 items). |
| ui/favorites/FavoritesScreen.kt | 238 | Saved verses with Recent / Chapter Order sort. |
| ui/learn/LessonState.kt | 375 | Learn lesson state machine (setup, calibration, steps, takes) and `LessonHolder` ViewModel. |
| ui/learn/LessonScreen.kt | 409 | Learn UI (Abhyasa): setup notices, steps, mic button, marks, tips. |
| ui/onboarding/OnboardingScreen.kt | 197 | Four-page pager with Next/Skip/Get Started. |
| ui/settings/SettingsScreen.kt | 336 | Theme grid, font slider, default language, transliteration switch, About link. |
| ui/settings/AboutScreen.kt | 186 | Version, credits, license, privacy text, three links. |
| ui/verses/VerseDetailScreen.kt | 363 | Verse screen: HorizontalPager over all 701 verses, Prev/Next bar, share intent built inline. |
| ui/verses/ShlokSection.kt | 58 | Sanskrit card with optional transliteration. |
| ui/verses/ActionBar.kt | 126 | Play, Romanize, Save, Share, and Learn buttons. |
| ui/verses/TranslationSection.kt | 142 | English/Hindi toggle, author chips, translation text. |
| ui/verses/CommentarySection.kt | 214 | Language toggle, author chips, 1,500-char truncation. |
| ui/verses/WordByWordSection.kt | 152 | Collapsible word-by-word card; `WordPartRow` is reused by Learn. |
| ui/verses/ShareCardRenderer.kt | 190 | Draws the share image on a Canvas and saves a PNG to cache for FileProvider. |
| learn/ChantScorer.kt | 284 | Port of scripts/chant_scorer.py: Devanagari to IAST, sound key, affine-gap alignment, marks and tips. |
| learn/ChantListener.kt | 594 | Mic to on-device SpeechRecognizer through a pipe, watchdog, model check and download, calibration decode and resample, "Hear my try" playback. |

### Kotlin, debug and test (2 files, 184 lines)

| File | Lines | What it does |
|---|---|---|
| src/debug/.../learn/ListenerSelfTestActivity.kt | 89 | Debug-only activity that runs a pushed plan of recordings through ChantListener and writes results.json. |
| src/test/.../learn/ChantScorerFixtureTest.kt | 95 | JUnit 4: checks ChantScorer against scripts/data/scorer_fixtures.json (file exists). |

### Manifests, resources, build files

| File | Lines | What it does |
|---|---|---|
| app/src/main/AndroidManifest.xml | 42 | RECORD_AUDIO, `<queries>` for RecognitionService, one activity, FileProvider. No INTERNET permission. |
| app/src/debug/AndroidManifest.xml | 9 | Adds the exported self-test activity in debug only. |
| res/values/strings.xml | 4 | `app_name` only. All UI text is hard-coded in Kotlin. |
| res/values/themes.xml | 8 | Platform Material Light NoActionBar, white window background, transparent bars. |
| res/xml/file_paths.xml | 4 | FileProvider cache path `shared_images/`. |
| res/drawable/ic_launcher_background.xml | 4 | Unused (see 4.1). |
| res/drawable/ic_launcher_foreground.xml | 30 | Unused (see 4.1). |
| res/mipmap-{m,h,xh,xxh,xxxh}dpi/ic_launcher.png, ic_launcher_round.png | binary | Legacy PNG icons; round and square files are byte-identical in size per density (commit b5c76fd). |
| app/proguard-rules.pro | 16 | kotlinx.serialization keep rules. |
| android/GitaVani/build.gradle.kts | 6 | Plugin aliases. |
| app/build.gradle.kts | 91 | SDK levels, signing, build types, dependencies. |
| settings.gradle.kts | 23 | Repos (google, mavenCentral, gradlePluginPortal). |
| gradle/libs.versions.toml | 35 | Version catalog. |
| gradle/wrapper/gradle-wrapper.properties | 7 | Gradle 8.11.1. |
| gradle.properties | 4 | JVM args, AndroidX, non-transitive R. |
| android/GitaVani/README.md | 238 | Stale Android readme (see 2.10). |
| keystore.properties, keystore/gitavani-release.jks, local.properties | n/a | Present locally, gitignored (.gitignore:19-21). Not opened. |

### Assets

| Asset | Size | Structure |
|---|---|---|
| assets/gita_data.json | 37,286,334 bytes (18.07M characters, 9.6M of them non-ASCII) | `metadata`, `chapters` (18), `verses` (701). Each verse: id, chapter, verse, slok, transliteration, `translations` (1 to 12 per verse, 8,183 total, 11 distinct authors, Sri Shankaracharya in both Hindi and English), `commentaries` (2 to 17 per verse, 11,189 total, 17 authors). Commentary text is 12.4M characters, translations 3.1M. |
| assets/chant_data.json | 1,200,789 bytes | `source`, `verses` (701 keys). Per verse: `available` (693 true), `learn` (680 true), `skip`, `lines` (deva, roman, speaker, key, audio [start, end], parts [deva, roman, meaning, k [start, end]]). |
| assets/audio/ | 126 MB, 701 MP3s | One per verse, every verse id has a file; every Learn verse has valid audio spans and in-range part stretches (checked with Python). |

---

## 2. Architecture as built

### 2.1 Data loading
- `GitaViewModel.init` launches `dataService.loadData` (GitaViewModel.kt:37-47). `loadData` runs on Dispatchers.IO, reads the whole 37 MB asset into one String with `readText()` (GitaDataService.kt:34-36), then `json.decodeFromString<GitaData>` (line 38), then builds `verseById`, `versesByChapter`, `chapterByNumber` (43-45). chant_data.json is optional and loaded the same way (48-56).
- Everything stays in memory for the life of the ViewModel, including all 11,189 commentaries.
- Memory: the String alone is about 36 MB as UTF-16; Kotlin's `readText` goes through a growing StringWriter and a final copy, so transient use before parsing is roughly 70 to 110 MB, plus about 35 MB of retained strings after parsing. UNVERIFIED (estimated from character counts, not measured).
- Errors: only `Exception` is caught (GitaDataService.kt:60). An `OutOfMemoryError` is not, so it would crash at launch instead of showing the error screen.
- Android README.md:229 itself says the parse takes about 60 s on the emulator.

### 2.2 State and persistence
- One activity-scoped `GitaViewModel` (MainActivity.kt:38) holds `GitaDataService`, `AppSettings`, `ReadingProgress`, `AudioService`, `LearnProgress` (GitaViewModel.kt:21-25). Screens get these objects passed in and collect their StateFlows themselves.
- Persistence is SharedPreferences: `gitavani_settings` (AppSettings.kt:13) and `gitavani_progress` shared by ReadingProgress (ReadingProgress.kt:11), LearnProgress (LearnProgress.kt:15) and the Learn note flag (LessonState.kt:78). Favorites are a JSON string list (AppSettings.kt:84-91, 165).
- The `datastore-preferences` dependency is declared (app/build.gradle.kts:84) but never used.
- Screen-local state uses `remember`, never `rememberSaveable` (no hits in the codebase), so search text, expanded summaries and sort order are lost on rotation and when a destination leaves composition.

### 2.3 Navigation
- Navigation Compose with string routes, 8 destinations (NavGraph.kt:23-36): chapter_list, chapter_detail/{n}, verse_detail/{id}, learn/{id}, favorites, settings, about, help.
- The verse screen's top-bar back stops audio (NavGraph.kt:98-101); system back does not (defect a).
- The Learn route renders nothing when API < 33 or the verse has no word data (NavGraph.kt:112-125). The Learn button is only shown when those conditions hold (VerseDetailScreen.kt:181-183, ChantListener.kt:478-479), so users don't reach the blank screen in normal use.
- Double-tap guards use the back stack entry's RESUMED state (NavGraph.kt:95, 122).
- No predictive back opt-in (manifest has no `enableOnBackInvokedCallback`), no custom back handling anywhere.

### 2.4 Audio
- `AudioService` (114 lines) wraps one `MediaPlayer`, opened with `assets.openFd` (works because MP3s are stored uncompressed). `play` toggles pause/resume for the same verse (AudioService.kt:21-65); `playLine` is a suspend loop polling `currentPosition` every 30 ms (81-101).
- Registered as a `ProcessLifecycleOwner` observer (MainActivity.kt:42-44): pauses on app background (AudioService.kt:104-108). `onDestroy` (110-113) never runs because ProcessLifecycleOwner never dispatches ON_DESTROY, and the observer is never removed.
- No audio focus, no audio attributes, no "becoming noisy" handling, no MediaSession, no background playback, no speed control.
- `prepare()` runs on the main thread (AudioService.kt:53, 88).

### 2.5 Learn (chant coach)
- **ChantScorer** (284 lines): Devanagari to IAST (57-90), coarse sound key (107-120), three-matrix affine-gap alignment with traceback (140-212), per-part scores, skip/slip/unfinished tips (219-264), join and calibration helpers. It is a declared rule-for-rule port of scripts/chant_scorer.py and is checked against the shared fixture file by ChantScorerFixtureTest (more than 100 score cases asserted, test line 68). I traced the traceback edge cases (j = 0, i = 0, infinities) and found no index errors.
- **ChantListener** (594 lines, API 33): one `SpeechRecognizer.createOnDeviceSpeechRecognizer` for the whole lesson (line 107). `recognize` (193-268) feeds 16 kHz PCM through a `ParcelFileDescriptor` pipe from a plain daemon thread, uses a segmented session, and runs a 5 s watchdog that turns a stuck recognizer into an exception rather than a silent take. `take` (305-383) adds audio focus (transient exclusive, discard on loss), headphone change detection, a TalkBack delay, and stop rules (end pause 1.5 s, silence 4 s, 120 s cap). The mic is read on its own thread with a bounded queue (400-432). Calibration decodes the reciter MP3 with MediaCodec and a windowed-sinc resampler (493-594). "Hear my try" uses a static AudioTrack (438-454). Model check with 10 s timeout and download with progress on API 34+ (132-176). This is the most careful code in the app; the comments record device findings from a Pixel 8a.
- **LessonState** (375 lines): setup states (mic, model, download, failure), calibration across practice lines, steps Listen, Line n, Join, Memory with hints, Memory, Learned; marks Learned after a clean hint-free take (336-339). Held by `LessonHolder`, a ViewModel scoped to the Learn back stack entry, built with the application context (LessonScreen.kt:98-100), so no Activity leak.
- **LessonScreen** (409 lines): lifecycle observer discards takes on ON_STOP and re-checks the mic on ON_RESUME (105-115); content capped at 700 dp wide (140); reasonable TalkBack semantics on the mic, parts and tip (248-249, 344, 399).

### 2.6 Theming
- Four `AppTheme` objects (AppTheme.kt:19-61) passed as a parameter to every screen. `LocalAppTheme` is provided (Theme.kt:40) but never read.
- The Material3 scheme sets only background, surface, surfaceContainer, on-colors and primary (Theme.kt:18-38); everything else (outline, secondary, error and others) stays Material baseline. `onPrimary` is the primary text color in Dusk and the background color in the light themes (Theme.kt:26, 36); Material Buttons in Learn take their text color from it.
- `windowBackground` is white (themes.xml:4), and the Loading and Error screens draw no background (MainActivity.kt:100-131).

### 2.7 Settings
SettingsScreen.kt: theme 2x2 grid, slider 14 to 28 in 1-point steps (295-296), English/Hindi default, transliteration switch, About. Each slider tick writes prefs (AppSettings.kt:93-96). Tablets default to 22 sp (AppSettings.kt:16-19).

### 2.8 Share
Built inline in VerseDetailScreen (184-227): picks the first translation in the default language, renders a 1080 px image card on the main thread (ShareCardRenderer.kt:20-171), writes a PNG to cache under one fixed name (177), sends `image/png` with EXTRA_TEXT, and falls back to text only if saving fails (211-223). Details under defect d.

### 2.9 Onboarding, Help, About
- Onboarding: four static pages, hard-coded orange and gray colors, no inset handling (OnboardingScreen.kt:42-197). Does not mention Learn or Word by word.
- Help: 12 static items (HelpScreen.kt:46-107).
- About: version from BuildConfig, static text, three links opened with ACTION_VIEW (AboutScreen.kt:85-142).

### 2.10 Where the docs disagree with the code

| Doc claim | Code says |
|---|---|
| docs/android-architecture.md:7 "Full feature parity with the iOS app"; android/GitaVani/README.md:146 "All features match the iOS version" | No reading view, read-along, background playback, word follow or speed control (CURRENT_STATE.md:13-19 lists these as iOS 1.2). No `word_times.json` in Android assets. |
| android-architecture.md:51, CURRENT_STATE.md:162, README.md:98 and :180 "7 routes" | 8 routes (NavGraph.kt:23-36). |
| android-architecture.md:147, CURRENT_STATE.md:161, README.md:90 "exact same hex values as iOS" | Different. iOS secondary text and accent are darker in every theme, for example Sattva accent 0.434 on iOS (ios/.../AppTheme.swift:28) and 0.502 on Android (AppTheme.kt:25); Parchment accent 0.539/0.335/0.064 on iOS (:41) and 0.757/0.471/0.09 on Android (:36). iOS also has highlight colors that Android lacks. |
| android-architecture.md:80, README.md:137-139 "Adaptive icon foreground/background" | The adaptive icon XML (`mipmap-anydpi-v26/ic_launcher.xml`) was deleted in commit b5c76fd; the two drawables are referenced nowhere. |
| android-architecture.md:187 "R8 minification keeps the AAB under 150 MB" | R8 and resource shrinking do not touch `assets/`, which is about 163 MB uncompressed. Actual AAB size UNVERIFIED (no build run). |
| android-architecture.md:23, README.md:57 "Zero third-party dependencies" | AndroidX plus JetBrains kotlinx.serialization (libs.versions.toml:28). The repo's CLAUDE.md says "Android: Jetpack/AndroidX only"; kotlinx is outside a strict reading of that. All are FOSS. |
| CURRENT_STATE.md:176 "MediaPlayer leak fix" | The error-path leak is still there (defect c). |
| README.md:155 and :230 "Share is text-only (image card planned)"; HelpScreen.kt:90 "share a verse as text" | Android shares an image card with a text caption (VerseDetailScreen.kt:211-217). fastlane full_description.txt says "themed image card", which matches the code. |
| README.md:225 "audio files will use Play Asset Delivery" | No asset packs; architecture doc :187 says PAD is not needed. |
| README.md:110 "4 icon buttons"; :123 "10-item feature guide" | 5 buttons with Learn (ActionBar.kt:84-98); 12 help items. |
| README.md:128 asset list | Omits chant_data.json. README has no mention of Learn or Word by word. |
| AboutScreen.kt:96 and OnboardingScreen.kt:54 "12 scholars" | 11 distinct translator names in the data (12 author-language pairs). fastlane full_description says 11. |
| AboutScreen.kt:118, fastlane, CLAUDE.md "LGPL-3.0" | gita_data.json `metadata.license` is "GPL-3.0". Which one is right I cannot verify; the legal text should be checked against the upstream source. |
| docs/android-playbook.md:242, :288-293 workflow named android-release.yml, uploads build paths | Actual file is .github/workflows/release.yml and it renames artifacts first (lines 46-50). The playbook is a generic guide; nothing else in it contradicts the code. |
| android-architecture.md:200, CURRENT_STATE.md:155 "F-Droid detects new tags" | True as a process, but local tags are only `v1.0.0` and `v1.0.0-android`, so 1.1.0 (versionCode 2) has not been tagged or shipped there. This matches CURRENT_STATE.md:7 ("waits for Nikhil's go"). Remote tags UNVERIFIED (no network). |

---

## 3. Defects

Severity: H high, M medium, L low.

### The four from Dec 1

**a. System back from the verse screen keeps audio playing. CONFIRMED (M).**
- Path: the top-bar arrow calls `onBack` (VerseDetailScreen.kt:110), which runs `audioService.stop()` then pops (NavGraph.kt:98-101). System back and gesture back go to NavHost's own back handler, which pops without calling `onBack`.
- VerseDetailScreen has no `BackHandler` and no `DisposableEffect`; a grep for BackHandler, onBackPressed and DisposableEffect in ui/verses finds nothing. `AudioService` lives in the activity ViewModel, so nothing stops it when the destination leaves.
- What the user gets: the recitation keeps playing over the chapter list or home, with no control on screen to stop it. It stops when the clip ends, when the app goes to the background (AudioService.kt:104-108), or when another verse opens (VerseDetailScreen.kt:89-90).
- iOS stops audio "when leaving screen" (CURRENT_STATE.md:99).

**b. Hiding the chapter search bar leaves the list filtered. CONFIRMED (L).**
- The top-bar search icon toggles `searchActive = !searchActive` (ChapterDetailScreen.kt:115) without clearing `searchText` or `debouncedText`. Only the bar's own Close button clears them (161-165).
- `isSearching` depends on `debouncedText` (80), so after hiding the bar the list stays filtered (81-91), the summary card stays hidden (180), and the "No results in this chapter" empty state can show with no visible query.
- How to recover: tap the icon again and press Close, or leave the screen (state is `remember`, so it is lost).
- The home screen does not have this bug: its icon only opens the bar (ChapterListScreen.kt:110) and Close clears it (157-161).

**c. AudioService leaks a MediaPlayer when setup throws. CONFIRMED (L, error path only).**
- `play`: `stop()` sets `player = null` (36, 75). The new player is built inside `MediaPlayer().apply { setDataSource; prepare(); start() }` and only assigned to `player` after `apply` returns (45-55). If `setDataSource`, `prepare` or `start` throws, the catch calls `player?.release()` (60) on null, so the new instance is never released. If the `MediaPlayer()` constructor throws, `afd` is never closed either.
- `playLine`: same pattern (83-94). The catch just returns, and the half-built player is not released.
- Also in `playLine`: the cleanup `if (player === line) stop()` (100) is not in a `finally`, so a cancelled call skips it. LessonState makes up for this by calling `audio.stop()` in `stopReciter` and `close` (LessonState.kt:263-267, 98-103).
- What the user gets: only when an MP3 fails to prepare. All 701 assets exist, so this is rare in practice. The fix is a local try/catch around a local variable.

**d. Share ignores the chosen translator; Help says text but Android sends an image. CONFIRMED, with one refinement (M).**
- Translator: share uses `verse.translations.firstOrNull { it.language == lang }`, where `lang` comes from the Settings default language (VerseDetailScreen.kt:185-187). It ignores both the language toggle on the screen (TranslationSection.kt:44, local state) and the preferred author (TranslationSection.kt:56-61).
- Worse, with default settings they differ. The screen picks the alphabetically first author, "A.C. Bhaktivedanta Swami Prabhupada" (TranslationSection.kt:58-60; the store screenshot phoneScreenshots/2.png shows it). Share picks the first English entry in data order, "Swami Sivananda" for BG1.1. A new user sees Prabhupada and shares Sivananda. For Hindi, the screen shows Sri Shankaracharya (alphabetical, where present) and share uses Swami Tejomayananda.
- Transliteration (the refinement): the image includes it when the Romanize toggle is on (ShareCardRenderer.kt:87-92, 142-148; flag passed at VerseDetailScreen.kt:193). The text caption never includes it (VerseDetailScreen.kt:198-209). So the claim holds for the text and is half true for the image.
- Help: "share a verse as text. The shared text includes the Sanskrit verse and translation" (HelpScreen.kt:90). The code sends `image/png` plus EXTRA_TEXT (211-217), and plain text only when the PNG save fails (218-223).
- Same "first translation in default language" shortcut in FavoritesScreen.kt:170-175 (row snippet) and ChapterListScreen.kt:335-337 (search snippet).

### Other defects found

**5. The Previous/Next bar draws under the system navigation bar (M; probably H for 3-button navigation).**
- The app is edge to edge (MainActivity.kt:36). The verse screen's `bottomBar` is a plain Column/Row (VerseDetailScreen.kt:132-154, 314-362) with no `navigationBarsPadding` or `windowInsets`; a grep for "inset" finds nothing in the app. Material3 Scaffold insets the content, not a custom bottom bar.
- The store screenshots show the gesture pill drawn over the bar's area (phoneScreenshots/2.png, tenInchScreenshots/2.png).
- With 3-button navigation (common on Samsung), Previous/Next would sit behind the system buttons. That case is UNVERIFIED on a device but follows from the code. Light/dark `SystemBarStyle` with transparent colors (MainActivity.kt:49-63) means no contrast scrim either.

**6. Onboarding ignores insets (L/M).**
OnboardingScreen.kt:77-132 is a bare Column, with no Scaffold and no inset padding. "Skip" has 20 dp bottom padding (125), and on the last page "Get Started" sits on a 40 dp spacer (130). With 3-button navigation (about 48 dp) both overlap the nav bar. First launch only.

**7. Theme contrast failures (M, accessibility).** WCAG ratios computed from AppTheme.kt values:

| Theme | Accent text on background / card | White on accent (selected toggles and chips) | Material Button text (onPrimary) on accent |
|---|---|---|---|
| Sattva | 4.77 / 4.37 | 4.77 | 4.77 |
| Parchment | **3.10 / 2.86** | **3.52** | **3.10** |
| Dusk | 7.55 / 6.51 | **2.21** | **1.75** |
| Lotus | **3.68 / 3.43** | **3.97** | **3.68** |

- Accent is used for small text all over: verse numbers, "Read more...", 10 sp action labels (ActionBar.kt:120-124), link rows.
- In Dusk, the Learn buttons "Start learning", "Done" and the setup notices (LessonScreen.kt:187, 220-225, 236) render at 1.75:1, which is close to unreadable.
- Disabled Prev/Next at 0.4 alpha is about 1.8:1 (VerseDetailScreen.kt:338-358). That is acceptable for disabled controls but very faint.
- Onboarding gray text is 3.54:1 on white (OnboardingScreen.kt:165, 174).
- The red heart (ActionBar.kt:66, 70) is 3.5 to 4.2:1.
- iOS already darkened exactly these colors (iOS AppTheme.swift, and CURRENT_STATE.md:33 "darker text in every theme").

**8. Verse audio ignores audio focus and headphone unplug (M).**
AudioService.kt has no AudioManager, focus request, audio attributes or ACTION_AUDIO_BECOMING_NOISY receiver. The recitation plays on top of music or podcasts, does not pause for other audio, and keeps playing out of the speaker when headphones are unplugged while the app is in the foreground. Learn's takes do request focus (ChantListener.kt:317-321).

**9. The translation language toggle resets on every swipe (M, parity).**
`selectedLanguage` is a per-page `remember` (TranslationSection.kt:44), reset to the default language by a LaunchedEffect (52-54), and the toggle (73-78) never saves it. Each pager page composes fresh, so choosing Hindi on one verse and swiping shows English again. The commentary language is saved (CommentarySection.kt:125). iOS keeps both (CURRENT_STATE.md:85).

**10. Search is lost on rotation and after opening a result (L/M).**
`searchText`, `debouncedText` and `searchActive` use `remember` (ChapterListScreen.kt:73-75, ChapterDetailScreen.kt:71-73). Tapping a result and coming back, or rotating, clears the search and closes the bar.

**11. Startup parse memory, with OOM not caught (M risk, UNVERIFIED).**
See 2.1. Peak heap during the parse is estimated at more than 100 MB on a minSdk 26 app with no `largeHeap`. On low-RAM devices an OOM would crash at launch, because only `Exception` is caught (GitaDataService.kt:60). 80% of the text is commentary that is only needed one verse at a time.

**12. White loading screen in Dusk (L).**
The window background is white (themes.xml:4), and LoadingScreen/ErrorScreen set no background and no text color, so default black text shows on white (MainActivity.kt:100-131). Dusk users get a white screen for the whole parse on every cold start.

**13. Learn on Android 13: the download bar sits at 0% (L).**
`downloadModel` sets `Downloading(0)` (LessonState.kt:146), which draws a determinate bar (LessonScreen.kt:159-160). API 33 never reports progress (ChantListener.kt:169-175), so the bar shows 0% for up to 5 minutes. `Downloading(null)` would draw the indeterminate bar that already exists (162).

**14. Learn: exceptions other than IllegalStateException crash the app (L, triggers UNVERIFIED).**
- Calibration catches only `IllegalStateException` (LessonState.kt:179). `decodeTo16kMono` can also throw IOException, NoSuchElementException (ChantListener.kt:497) or IllegalArgumentException.
- `hearMyTry` launches `listener.play(take)` with no catch (LessonState.kt:348). AudioTrack.Builder can throw UnsupportedOperationException, and `play()` can throw on an uninitialized track. The static buffer is up to 3.84 MB for a 120 s From-memory take (ChantListener.kt:83, 446); whether large static tracks fail on some devices is UNVERIFIED.
- `record()` also catches only IllegalStateException (LessonState.kt:340).
- `viewModelScope` has no exception handler, so any of these would crash the app.

**15. Learn: rotation side effects (L).**
- Rotation fires ON_STOP on the back stack entry, which discards a take in progress and stops the reciter (LessonScreen.kt:105-110, LessonState.kt:352-356).
- On the Listen step, the recreated composition runs `LaunchedEffect(Unit) { lesson.playVerse() }` again (LessonScreen.kt:211), so the verse restarts from the top.

**16. Learn: buttons don't look disabled while listening (L).**
`SmallButton` hard-codes the icon tint and text color to accent (LessonScreen.kt:277-282), so "Hear reciter", "Try again" and "Next" look the same whether enabled or not during a take.

**17. Learn: setup runs twice after granting the mic (L, impact UNVERIFIED).**
The permission result calls `micAnswered(true)`, which launches `continueSetup()` (LessonScreen.kt:102, LessonState.kt:141-143). The dialog only pauses the activity, so ON_RESUME follows and `resumed()` sees `setup` still NeedsMic and launches a second `continueSetup()` (LessonState.kt:133-138). The result is two concurrent `checkRecognitionSupport` calls on one recognizer. `startCalibration` is guarded (168), so calibration runs once.

**18. In-app text errors (L).** "12 scholars" (AboutScreen.kt:96, OnboardingScreen.kt:54) should be 11; the license wording needs checking (see 2.10); Help's share entry is wrong (defect d).

**19. Share work runs on the main thread (L).** Bitmap render and PNG encode at quality 100 run in the click handler (VerseDetailScreen.kt:190-196). One cache file name is reused for every share (ShareCardRenderer.kt:177).

**20. First-frame flicker on translation and commentary (L, UNVERIFIED visually).** Both start with ENGLISH and author "" (TranslationSection.kt:44-45, CommentarySection.kt:60-61) and correct themselves in a LaunchedEffect after the first frame. Hindi users and users with a saved author may see one wrong frame as each page appears.

**21. Launcher icon is legacy only (L, appearance UNVERIFIED).** There is no adaptive icon (no mipmap-anydpi-v26), so Android 8+ launchers apply legacy treatment, and there is no monochrome layer for Android 13 themed icons.

**22. Action bar at large font scale (L, UNVERIFIED).** Fixed 52 dp height (ActionBar.kt:113) with five equal-width buttons and sp labels. At the largest system font sizes the labels likely wrap or clip. iOS needed a fix for the same screen (CURRENT_STATE.md:33).

---

## 4. Quality

### 4.1 Dead code and unused pieces
- `AppSettings.isFavorite` (AppSettings.kt:153), `ReadingProgress.hasProgress` (ReadingProgress.kt:19-20), `LearnProgress.status` (LearnProgress.kt:32): no callers.
- `LocalAppTheme` is provided, never read (Theme.kt:11, 40).
- `ChantListener.heardSoFar` and `isPlayingTake` (99-103) are not collected by any UI, so the lesson shows neither live text nor a stop control for "Hear my try".
- `AudioService.onDestroy` (110-113) never fires (2.4).
- Dependencies `datastore-preferences` (app/build.gradle.kts:84) and `ui-tooling-preview` (:80) are unused; there are no `@Preview` functions.
- `res/drawable/ic_launcher_*.xml` are unreferenced.

### 4.2 Duplication
- Four near-identical segmented toggles: TranslationSection.kt:124-142, CommentarySection.kt:196-214, FavoritesScreen.kt:220-238, SettingsScreen.kt:313-336.
- Two author-chip rows: TranslationSection.kt:82-105, CommentarySection.kt:131-159.
- Search state, debounce, filter lambda and SearchBar block copied between ChapterListScreen.kt:73-172 and ChapterDetailScreen.kt:71-176.
- "First translation of default language" in three places (share, favorites, search snippet), each disagreeing with the translator the reader picked.
- The same TopAppBar block repeated in 8 screens.

### 4.3 Oversized composables
- `ChapterListScreen` is one 240-line function (55-294).
- `VerseDetailScreen` builds the share intent inside the composable (184-227).
- `LessonScreen.Lesson` is 80 lines (193-274), still readable.
- Overall the files are small and plain. Nothing is hard to follow.

### 4.4 Threading and lifecycle
- Main-thread work:
  - Global search lowercases about 3.5M characters per query inside `remember` during composition (ChapterListScreen.kt:84-94).
  - Share render (19).
  - MediaPlayer `prepare()` (2.4).
- The data load and all Learn audio and recognizer I/O are off the main thread and well structured.
- AudioService stays registered with ProcessLifecycleOwner after its ViewModel is cleared (MainActivity.kt:42-44). Small leak of an Application-context object, not an Activity.
- LessonScreen sets `lesson.notCheckedNoteShown = true` during composition (LessonScreen.kt:352). Harmless, but it is a side effect in composition.

### 4.5 Memory
See 2.1 and defect 11. Retained data is about 35 MB or more of strings for the app's lifetime. Splitting commentaries out of the startup file, or streaming the decode, would cut both peak and retained use.

### 4.6 Process death and configuration changes
- Rotation: GitaViewModel and LessonHolder survive. Pager position survives (`rememberPagerState` is saveable). Search, summary expansion, commentary expansion and favorites sort do not (4 `remember` sites).
- Process death: the data re-parses and the back stack should restore, because `rememberNavController` uses saveable state even though it is first composed after loading. UNVERIFIED on a device.

### 4.7 Accessibility
- Good:
  - Icon buttons have content descriptions.
  - Word-by-word header has role, state and description (WordByWordSection.kt:63-68).
  - Learn parts have merged descriptions with their mark (LessonScreen.kt:344).
  - Text uses sp, so system font scale applies.
- Gaps:
  - Selection state is color only. Language toggles, author chips, sort toggle, theme cards and Settings toggles expose no selected/tab semantics, so TalkBack does not say which is chosen.
  - Small visual targets: author chips about 30 dp tall (TranslationSection.kt:101, CommentarySection.kt:155); toggles about 36 to 40 dp; favorite remove button 24 dp (FavoritesScreen.kt:194). Compose widens the touch area of small pointer targets when nothing overlaps, so the real impact is smaller than the visual size. UNVERIFIED on a device.
  - Contrast (defect 7); fixed-height action bar (defect 22).

### 4.8 Edge to edge, predictive back, tablets
- Edge to edge: defects 5 and 6. Scaffold screens inset their content correctly. In landscape on phones with a cutout, horizontal display-cutout insets are not applied. UNVERIFIED visually.
- Predictive back: not opted in. Nothing in the app overrides back, so turning it on (default once targetSdk is 36) is low risk. The fix for defect a should use `BackHandler` or a `DisposableEffect`, both of which work with predictive back.
- Tablets: no window-size handling. Everything stretches full width except Learn (700 dp cap, LessonScreen.kt:140). The 10-inch store screenshot shows full-width text lines and author chips spread across 2,400 px.

---

## 5. Build setup

| Item | Value | Source |
|---|---|---|
| AGP | 8.9.1 | libs.versions.toml:2 |
| Gradle | 8.11.1 | gradle-wrapper.properties:3 |
| Kotlin (and Compose compiler plugin, serialization plugin) | 2.1.10 | libs.versions.toml:3, 33-35 |
| Compose BOM | 2024.12.01 (Compose 1.7.x, Material3 1.3.x; exact artifact versions UNVERIFIED without resolution) | :7 |
| core-ktx | 1.15.0 | :4 |
| lifecycle runtime-ktx, viewmodel-compose, process | 2.8.7 | :5, 15-17 |
| activity-compose | 1.9.3 | :6 |
| navigation-compose | 2.8.5 | :8 |
| kotlinx-serialization-json | 1.7.3 | :9 |
| datastore-preferences | 1.1.2 (unused) | :10 |
| material3, material-icons-extended, ui, ui-graphics, ui-tooling-preview, ui-tooling (debug) | from BOM | app/build.gradle.kts:77-87 |
| junit | 4.13.2, test only | :90 |
| compileSdk / targetSdk / minSdk | 35 / 35 / 26 | app/build.gradle.kts:18, 24, 23 |
| Version | versionCode 2, versionName 1.1.0 | :25-26 |
| Java / JVM target | 11 | :56-63 (`kotlinOptions` DSL, which newer Kotlin deprecates; moving Kotlin forward means migrating to `compilerOptions`) |
| Debug | `.debug` suffix, "GitaVani (test)" label | :39-44 |
| Release | minify and shrinkResources on, `proguard-android-optimize.txt` plus serialization rules | :45-53, proguard-rules.pro |
| Signing | release config read from gitignored keystore.properties; unsigned when absent (F-Droid friendly) | :10-14, 29-36, 48 |

Notes:
- **Play target level.** CURRENT_STATE.md:125 says Google Play takes only updates targeting API 36 since Aug 31, 2026, and the app is at 35. If that is right, no Play update ships until compileSdk/targetSdk move to 36. That may need an AGP bump (minimum AGP for 36 UNVERIFIED), and API 36 also turns on predictive back by default.
- **CI** (.github/workflows/release.yml):
  - Runs on `v*` tags only. JDK 17. Decodes the keystore from secrets, then builds release APK and AAB, renames them and publishes a non-draft GitHub Release.
  - No unit tests (the scorer fixtures are never run in CI), no lint, no Gradle cache, no PR builds.
  - Actions are pinned by tag, not commit SHA.
  - If the secrets were missing, `assembleRelease` would produce `app-release-unsigned.apk` and the rename step (line 49) would fail.
- **F-Droid:**
  - All dependencies are FOSS (AndroidX and kotlinx Apache-2.0; JUnit is test only). No INTERNET permission, no Play Services, signing is conditional.
  - Learn uses the platform's on-device recognizer, which on most phones is Google's service; the app bundles none of it. On de-Googled ROMs `deviceCanLearn` is false and the button is hidden (ChantListener.kt:478-479).
  - The fdroiddata recipe lives outside this repo: UNVERIFIED. fastlane has changelogs 1.txt and 2.txt matching versionCode 2. The wrapper jar is checked in, which F-Droid normally handles.
  - 1.1.0 is untagged locally.
- **Size:** 126 MB of MP3s plus a 37 MB JSON. The current AAB size and Play's current limit are both UNVERIFIED (docs say 134 MB against 150 MB).

---

## 6. Verdict per area

| Area | Verdict | Reason |
|---|---|---|
| Models (model/) | Keep | Plain serializable classes that match the JSON exactly. |
| Data loading (GitaDataService) | Fix | Stream the decode and catch OOM; better, move commentaries out of the startup parse. |
| State and persistence (AppSettings, ReadingProgress, LearnProgress) | Keep, small fixes | Simple and correct. Add saved translation language and chapter-or-verse resume for parity. Drop unused members. |
| Navigation (NavGraph) | Keep, fix | Fine structure. Add stop-on-leave for audio; type-safe routes not needed. |
| Audio (AudioService) | Rewrite | 114 lines with no focus, no noisy handling, an error-path leak and a dead lifecycle hook. iOS 1.2's back-to-back playback, speed, background playback and lock-screen controls need a media session service anyway. Media3 is AndroidX but a new dependency, so it needs Nikhil's OK; the framework-only route (MediaPlayer + MediaSession) is more work. |
| Learn: ChantScorer + fixture test | Keep | Port of the reference, checked against shared fixtures. |
| Learn: ChantListener | Keep | Careful, device-tested threading and watchdog. Only small hardening (Hear my try errors). |
| Learn: LessonState / LessonScreen | Keep, fix | Sound state machine. Fix Dusk button contrast, 0% bar on 13, disabled styling, uncaught exceptions, rotation replay. |
| Chapter detail screen | Rewrite | Must become the iOS 1.2 reading view (every verse with text, translation, read-along); the current list shares almost nothing with that. |
| Verse screen and sections | Fix | Insets, back/audio, share, saved language, translator defaults to match iOS (Prabhupada / Tejomayananda), dedupe toggles. |
| Home and search | Fix | Saveable state, clear on hide, move filtering off composition. |
| Theming | Fix | Port iOS's current colors and highlight colors, fill the Material scheme (onPrimary, outline), theme the loading screen. |
| Settings | Keep | Works; minor write-per-tick. |
| Share | Fix | Use the displayed translation, include transliteration in text, render off main thread, correct Help. |
| Onboarding / Help / About | Fix | Insets, contrast, wrong counts, Learn missing from onboarding, share text in Help. |
| Build and CI | Fix | Target 36, drop unused deps, run unit tests in CI, adaptive icon, `compilerOptions`. |
| Android docs (architecture, README, CURRENT_STATE Android rows) | Rewrite | Stale in a dozen places (2.10). |

### Overall: fix in place, do not rewrite from scratch

- **Size and shape.** The app is about 6,000 lines of plain, conventional Compose: one activity, one ViewModel, SharedPreferences plus StateFlow, string-route navigation. That matches the repo's KISS rule, and none of it is hard to read or change.
- **Learn would carry the most risk.** It is the hardest and most device-dependent part, and it is in good shape: the listener encodes Pixel 8a findings, and the scorer is pinned by shared fixtures. A rewrite would spend its first weeks re-deriving that.
- **The defects are local.** None comes from a structural flaw: missing insets, a missing back hook, share picking the wrong translation, contrast values, audio focus, `remember` vs `rememberSaveable`.
- **Parity is mostly new work either way.** The reading view, the playback service with background controls, and word follow would be built fresh in a rewrite too. Doing it in place means rewriting exactly two pieces (AudioService and ChapterDetailScreen) inside an app whose other 80% already works and is shipped on F-Droid.
- **Decisions to settle first:**
  - Whether to adopt Media3 (a new AndroidX dependency) for playback.
  - Whether to split gita_data.json for memory.
  - The API 36 target bump, which gates any Play update.
