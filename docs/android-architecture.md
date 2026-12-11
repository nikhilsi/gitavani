# GitaVani Android: Architecture

**Last updated:** December 11, 2026, for version 1.2.0 (versionCode 3), package `com.omspark.gitavani`

For developers and AIs working on the Android code in `android/GitaVani`. The 1.2 rebuild's intent and section numbers are in [android-1.2-spec.md](android-1.2-spec.md), cited here as "spec N". Code comments also cite "PT N", the iOS parity target in [reviews/2026-12-08-ios-parity-target.md](reviews/2026-12-08-ios-parity-target.md). Where the spec and the code differ, the code wins. How to build, run, test and release: [android/GitaVani/README.md](../android/GitaVani/README.md).

## Overview

- A native Kotlin and Jetpack Compose app. It lives in `android/GitaVani`, next to `ios/` in the same repo.
- It matches the iOS app on `main` feature for feature (spec 1). The iOS code is the reference (spec 3). Deliberate differences are in spec 13.
- Local first. The verse data, the word data and the 701 recordings ship in the APK. The manifest asks for no internet permission.
- One activity (`MainActivity`). Compose screens on Navigation Compose. One `AndroidViewModel` (`GitaViewModel`). One media session service (`PlaybackService`) for the chapter player.

## Toolchain

Pinned in `gradle/libs.versions.toml`, `app/build.gradle.kts` and `gradle/wrapper/gradle-wrapper.properties`. Each was the latest stable on Dec 8, 2026 (spec 4.1).

| Piece | Version |
|---|---|
| Gradle | 9.9.3 |
| Android Gradle Plugin | 9.5.3 (it builds Kotlin itself) |
| Kotlin (the Compose and serialization plugins) | 2.5.0 |
| compileSdk / targetSdk / minSdk | 37.2 (Android 17 QPR2) / 37 / 26 (Android 8.0) |
| Java bytecode | 17. No toolchain block: Gradle runs on whatever JDK starts it (spec 4.2.2) |
| Compose BOM | 2026.12.00 (Compose 1.13.1, Material 3 1.5.0, extended Material icons) |
| Navigation Compose | 2.10.2 |
| Lifecycle | 2.11.1 |
| activity-compose | 1.13.0 |
| androidx.core | 1.19.1 |
| Media3 (exoplayer, session) | 1.11.1 |
| kotlinx-serialization-json | 1.13.0 |
| JUnit, for unit tests | 4.13.2 |

compileSdk is 37.2 because Compose 1.13 needs 37.1 or later. The target stays 37.

**Dependencies:**
- The app declares AndroidX (Jetpack) libraries and JetBrains' kotlinx.serialization. Nothing else.
- Media3 brings in Guava (Apache-2.0). The app uses only its futures, for the media controller and the session callbacks.
- The UI test libraries (Compose UI test, AndroidX Test runner and JUnit, UiAutomator, Espresso-Intents) are test-only. None ships in the app.
- All of it is open source.

## Project structure

```
android/GitaVani/
├── build.gradle.kts, settings.gradle.kts
├── gradle.properties                 # configuration cache on for every build
├── gradle/libs.versions.toml         # version catalog
├── gradle/wrapper/                   # Gradle 9.9.3
├── buildSrc/src/main/kotlin/SplitGitaData.kt   # the data split task
├── keystore/, keystore.properties    # release signing: gitignored, optional
└── app/
    ├── build.gradle.kts              # version, signing, debug suffix, the splitGitaData wiring
    ├── proguard-rules.pro            # keeps kotlinx.serialization's serializers
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── assets/               # in git: audio/ (701 MP3s) and now_playing.png. The build adds the data
        │   ├── res/                  # window themes per app theme, launcher and notification icons, FileProvider paths
        │   └── java/com/omspark/gitavani/
        │       ├── GitaVaniApp.kt
        │       ├── MainActivity.kt           # window theme, edge to edge, onboarding gate, debug test hooks
        │       ├── model/                    # @Serializable: Chapter, Verse, Translation, Commentary,
        │       │                             #   Language, LocalizedText, GitaData, ChantData (word data)
        │       ├── data/GitaDataService.kt   # loads the core file, commentaries per chapter, word data
        │       ├── logic/ReadingLogic.kt     # the reading rules shared with iOS
        │       ├── audio/
        │       │   ├── VersePlayer.kt               # the verse screen's Play and Learn's reciter
        │       │   ├── PlaybackService.kt           # the chapter player: session service, Previous rule
        │       │   └── ChapterPlayerConnection.kt   # the screens' MediaController holder
        │       ├── learn/ChantListener.kt, ChantScorer.kt   # Learn's listening and scoring
        │       ├── state/AppSettings.kt, ReadingProgress.kt, LearnProgress.kt
        │       ├── theme/AppTheme.kt, Theme.kt
        │       ├── viewmodel/GitaViewModel.kt
        │       └── ui/
        │           ├── navigation/NavGraph.kt       # routes and the leaving rule
        │           ├── chapters/                    # ChapterListScreen (Home), ChapterRowItem,
        │           │                                #   ChapterDetailScreen (reading view), ReadingVerseRow, PlayerBar
        │           ├── verses/                      # VerseDetailScreen, ShlokSection, ActionBar, WordByWordSection,
        │           │                                #   TranslationSection, CommentarySection, Choosers, ShareCardRenderer
        │           ├── learn/LessonScreen.kt, LessonState.kt
        │           ├── favorites/FavoritesScreen.kt
        │           ├── settings/SettingsScreen.kt, AboutScreen.kt
        │           ├── onboarding/OnboardingScreen.kt
        │           └── common/HelpScreen.kt, ResumeReadingBanner.kt
        ├── debug/                    # ListenerSelfTestActivity: Learn's listener check on a phone
        ├── test/                     # JVM unit tests: ReadingLogicTest, ChantScorerFixtureTest
        └── androidTest/              # Compose UI tests and their TestApp helpers
```

## Data

### The split at build time

The repo's `data/` folder is the only copy of the verse data Android uses (spec 5). `buildSrc/src/main/kotlin/SplitGitaData.kt` is a typed Gradle task. `app/build.gradle.kts` registers it as `splitGitaData` and adds its output to every variant's assets. It reads `../../data` from the Gradle root. A build needs the full repo.

What it writes to `app/build/generated/assets/splitGitaData/`:
- `gita_core.json`: metadata, chapters and verses, without each verse's commentaries. About 5.1 MB.
- `commentary/1.json` to `commentary/18.json`: each verse id's commentaries, one file per chapter. About 31.1 MB in all.
- `chant_data.json` (word by word, Learn) and `word_times.json` (word follow), copied unchanged.

It writes JSON with Groovy's `JsonGenerator` and `disableUnicodeEscaping()`. Groovy's default escapes Devanagari as `\uXXXX`. That nearly doubles the files. It checks its own output and fails the build if any check fails: 18 chapters, 701 unique verse ids, every verse and every commentary written once, 19 files, no escaped Devanagari. It logs the sizes. The iOS app keeps its own copies.

### Loading

`data/GitaDataService.kt`:
1. `GitaViewModel` calls `loadData()` once at startup. It runs on `Dispatchers.IO`.
2. It decodes `gita_core.json` as a stream (`decodeFromStream`) into `GitaData`. `Verse` has no commentaries field.
3. It then reads `chant_data.json` and `word_times.json`. Both are optional. A failure or an OutOfMemoryError leaves them empty. The reader works without them.
4. It sets the lists and lookup maps (`verseById`, `versesByChapter`, `chapterByNumber`) only once everything has loaded. A failure leaves nothing half done: it sets `loadError` instead. `MainActivity` then shows the error screen. An OutOfMemoryError gets the same screen instead of a crash (spec 5.6).
5. A chapter's commentaries load the first time one of its verses shows. `commentaries(verse)` reads `commentary/<chapter>.json` on `Dispatchers.IO`. A `Mutex` lets one chapter file parse at a time. A page that asks meanwhile waits, then reads the cache.
6. The cache is an `LruCache` sized in bytes: a sixth of the app's heap limit, at most 16 MB. On a 48 MB heap that is 8 MB, which holds the three largest chapters by the code's own estimate. `cachedCommentaries(verse)` lets a page show a cached chapter at once.
7. The verse screen holds a fixed 160 dp placeholder while a chapter loads. A failed load shows the commentary heading and its "no commentary" line. An OutOfMemoryError also empties the cache.
8. `GitaViewModel` registers `ComponentCallbacks2`. It empties the cache from `TRIM_MEMORY_RUNNING_LOW` up and on `onLowMemory`.

Nothing else reads commentaries. Search, share, Favorites, word follow and Learn don't.

### Why the split

- Before 1.2, the app read the whole data file (about 36 MB) into one string at launch. On the Android 8 emulator, whose apps get a 48 MB heap, that crashed with OutOfMemoryError. The released 1.0.0 crashes the same way (spec 4.4.5).
- The numbers recorded in spec 5.7 (Dec 8, 2026, debug builds):
  - Pixel 8a, Android 17: Java heap after loading 79 MB before the split, 30 MB after. Process start to data loaded about 2.15 s before, 1.6 s after.
  - Android 8 emulator, 48 MB heap: a crash at launch before. After, the data is ready in about 160 ms and verse 18.66 opens with chapter 18's 3.8 MB commentary file.

## App shell

`MainActivity`:
- Before `super.onCreate` it reads `selectedTheme` and sets the matching window theme (`Theme.GitaVani.Sattva`, `.Parchment`, `.Dusk` or `.Lotus` in `res/values/themes.xml`). The first frame has the reader's background. Dusk never starts white.
- On Android 12 and later the system draws a splash before any app code runs. `res/values-v31/themes.xml` gives each theme its splash color. When the theme changes, `setSplashScreenTheme` sets the next launch's splash.
- Every screen draws edge to edge. The bar icons are dark on the three light themes and light on Dusk. The window background follows a theme change. Screen transitions and predictive back then show the theme's color.
- What shows: `OnboardingScreen` until `hasSeenOnboarding` is set (it shows while the data loads, as on iOS). Then a loading screen, the error screen if loading failed, or `GitaNavGraph`.
- `onStart` connects the chapter player's controller. `onStop` releases it.
- `onStop` also pauses the verse player when the app goes to the background. A rotation stops the activity too. `isChangingConfigurations` tells the two apart.
- The launch mode is `singleTop`. Tapping the media notification brings back the same activity, never a second copy.

**The leaving rule** (spec 6.1), in `GitaNavGraph`:
- One observer on `navController.currentBackStackEntryFlow` sees every destination change. The top bar's arrow, system back and predictive back all come through it.
- Every change hides the keyboard and clears focus.
- Leaving the verse screen stops the verse player, unless Learn is what covers it.
- Leaving a chapter in any direction unloads the chapter player.
- Rotation, folding, resizing and locking the phone don't change the destination. They don't touch playback.

## Screens and routes

String routes in `Routes` (`ui/navigation/NavGraph.kt`). Eight destinations; Home is the start.

| Route | Screen | What it is |
|---|---|---|
| `chapter_list` | ChapterListScreen | Home: cover header, Continue Reading banner, the 18 chapters, search across all verses |
| `chapter_detail/{chapterNumber}?verse={verse}&open={open}` | ChapterDetailScreen | The reading view: every verse with one translation, the player bar, the chapter's search |
| `verse_detail/{verseId}` | VerseDetailScreen | The verse screen: one verse (`BG2.47`), swiping across all 701 |
| `learn/{verseId}` | LessonScreen | Learn (Abhyāsa), Android 13 and later |
| `favorites` | FavoritesScreen | Saved verses, Recent or Chapter Order |
| `settings` | SettingsScreen | Theme, font size, language, Roman letters |
| `about` | AboutScreen | Version and build, credits, license, privacy |
| `help` | HelpScreen | The feature guide |

Builders: `Routes.chapterDetail(chapter, verse = 0, open = false)`, `Routes.verseDetail(id)` and `Routes.learn(id)`.

### Continue Reading

- `ReadingProgress` keeps the reader's place: chapter, verse and screen (`"chapter"` or `"verse"`).
- Home's banner opens `Routes.chapterDetail(lastChapter, lastVerse, open)`. `open` is true unless the saved screen is `"chapter"` (`ReadingLogic.screen`). Installs from before 1.2 saved no screen. They get the verse screen, as before.
- The chapter's list starts at that verse (`initialFirstVisibleItemIndex`). It doesn't jump there after it shows.
- With `open=true` the chapter pushes that verse's screen once, on its first resume. A saved `appeared` flag stops a second push after a rotation or a return. Back from the verse lands in the chapter at that verse.
- `verse=0` means no starting verse. `open` defaults to false.

### Home (ChapterListScreen)

- Search opens from the top bar. It looks at every verse's Sanskrit, Roman letters and all translations. It needs 2 characters after trimming and waits 300 ms after the last keystroke. The matching runs off the main thread. Results show a snippet.
- Back closes an open search first. Leaving Home with fewer than 2 characters typed closes the search. A search of 2 or more characters stays for the way back from a result.
- Chapter rows carry the test tag `chapter.row.N`, iOS's identifier.

### The reading view (ChapterDetailScreen, ReadingVerseRow, PlayerBar)

- A `LazyColumn`: the header, then one row per verse. Content is capped at 720 dp and centered.
- The header holds the title, the meaning, the summary (with Read more) and the translation menu. The menu lists 6 English and 2 Hindi translators. One tap sets the app's language and that language's translator.
- Each row shows "Verse N", the Sanskrit, the Roman letters when on and one translation by the reading-view rule (`ReadingLogic.shown`). A caption names the translator when it isn't the header's.
- The current verse gets the highlight fill and a 4 dp bar at the start edge. It is the verse being recited, or a start chosen with Previous or Next before Play.
- Tap opens the verse screen. A long press offers Play from This Verse, also a TalkBack action. Neither is offered while searching.
- The verse at the top of the list is the reader's place, saved with screen `"chapter"`. Only the reader's own scrolling saves it: a drag and its fling. The top verse also saves when the screen pauses. While a verse plays, the service saves the recited verse instead.
- A change of text size, Roman letters, language, translator or width keeps the top verse at the top.
- Search: opening it hides the header and the player bar and unloads the player. It matches only what's shown (`ReadingLogic.matches`). Each new query scrolls to the first match. Closing it returns to the verse from before and saves that as the place. Back from a result keeps search open.
- The player bar: the position ("Verse 3 of 72", tabular digits), the speed menu, Previous, Play or Pause, Next and Follow. It is one row when the window is under 480 dp tall. The controls stay off until the controller connects. The screen stays on while playing.

### The verse screen (VerseDetailScreen and ui/verses)

- A `HorizontalPager` over all 701 verses, across chapter boundaries, plus Previous and Next buttons. When the pager settles on a verse, it saves the place with screen `"verse"`. Verse audio for another verse stops.
- The top bar has Back and Settings and no title. "Chapter X, Verse Y" is the first line of the content. An unknown id shows "Verse not found".
- Sections, top to bottom: the shlok and Roman letters, the action bar, Word by word, the translation, the commentary.
- The action bar: Play, Romanize, Save and Share. Learn joins them when the device and the verse allow it. Equal widths. Words under the icons only when every word fits.
- The translation's English and Hindi switch is local to the verse and resets on every verse. The first translator follows `ReadingLogic.verseScreenAuthor`. Tapping an author saves it as that language's translator. The text is raw, leading verse number included.
- The commentary: languages in the order Hindi, English, Sanskrit. It starts on the saved language and author when the verse has them. Tapping a language or an author saves it. Text over 1,500 characters is cut (`ReadingLogic.cut`) with Read more.
- Share (`ShareCardRenderer`): a 1,440 px wide image card on the current theme. It renders off the main thread and is saved under a new name in `cache/shared_images`. The FileProvider shares it as `image/png`. Plain text goes instead when the card would be over 8,000 px tall or rendering fails. The translation follows the default language. The verse screen's switch doesn't count.

### The other screens

- **Favorites:** newest first (Recent) or Chapter Order. The choice isn't saved. Each snippet is the reading view's translation without its verse number, cut at 120 characters.
- **Settings:** theme tiles in a 2 by 2 grid, the font slider (14 to 28 sp), the default language, the Roman letters switch and a link to About.
- **About:** version and build number from `BuildConfig`, credits, the data license (LGPL-3.0) and privacy.
- **Help:** 12 feature entries.
- **Onboarding:** 4 pages with Skip, Next and Get Started. Its icons, page dots and button use a saffron of their own.

## ReadingLogic: the reading rules shared with iOS

`logic/ReadingLogic.kt` ports iOS's `Services/ReadingLogic.swift` (spec 8). Both apps give the same answers. It takes and returns plain values. No Android types.

- **Translators:** the reading-view rule (`shown`). Its usability filter (`isUsable`) skips the source's placeholders and text numbered for another verse. `stripOwnNumber` removes a verse's own leading number. The verse-screen rule is `verseScreenAuthor`. Also the offered translators and the defaults (Prabhupada, Tejomayananda).
- **Word follow:** `litWord` gives the word lit at a time. A line's last word stays lit 0.75 s past the line's end (`LINE_END_GRACE`). Also `wordTokens`, `wordLineIndices`, `litRange` and `wordCount`.
- **Chapter search:** `isSearching` (2 characters after trimming) and `matches`.
- **Continue Reading:** `screen()` reads `lastReadScreen`.
- **Player:** the seven speeds (0.25x to 2x), `savedSpeed`, `speedLabel`, `speedSpoken`, `startIndex`, `previousIndex` and `nextIndex`.
- **Cuts:** `cut(text, limit)` counts characters as a reader sees them (grapheme clusters, through `BreakIterator`). The commentary cuts at 1,500, Favorites at 120. A Devanagari cut can land a few letters away from iOS's.
- **Swift's reading of text:** private helpers read digits, spaces and trimming as Swift does. Only ASCII digits make a number.

**Tests:** `app/src/test/.../logic/ReadingLogicTest.kt` has 28 tests. They hold the same cases as `ios/ReadingLogicTests` plus one for Devanagari digits. They run against the repo's `data/gita_data.json`, `chant_data.json` and `word_times.json`. Reading the full data file needs the 1 GB unit test heap set in `app/build.gradle.kts`. Change a rule in both apps together and keep both suites passing.

## Audio

Two players, as on iOS (spec 6). Both use audio usage media and content type music. A notification sound then ducks the recitation for a moment instead of pausing it. The recordings are `assets/audio/BG<chapter>.<verse>.mp3`, played as `asset:///audio/...` URIs.

### The verse player

`audio/VersePlayer.kt`:
- An in-app ExoPlayer with no media session and no notification. It is built on the first Play. It serves the verse screen's Play and Learn's reciter. Always 1x.
- Play on the loaded verse pauses or resumes it. Play on another verse starts that one from the top.
- At the end of the verse, or on an error, it unloads (`stop()` then `clearMediaItems()`). That gives up audio focus. The next Play starts over.
- It stops on leaving the verse screen (except for Learn), on a verse change and on opening Learn. It pauses when the app goes to the background and when headphones come out.
- A call pauses it for good. ExoPlayer would resume after a short focus loss. The player pauses itself when the suppression reason is a transient focus loss. iOS doesn't resume either.
- `playLine(verseId, fromSec, toSec)` is Learn's reciter. It clips the media item to a stretch. It returns when the stretch ends, is stopped or pauses. Headphones coming out don't pause it.

### The chapter player

**PlaybackService** (`audio/PlaybackService.kt`) is a Media3 `MediaSessionService`. It owns an ExoPlayer and a `MediaSession`.
- A chapter keeps playing when the phone locks or another app comes to the front. Android's media controls show on the lock screen and in the notification.
- The playlist is one media item per verse. The app sends verse ids. `onAddMediaItems` fills in the asset URI and the titles: "Chapter 2, Verse 47", album "Bhagavad Gita", artist "GitaVani". The artwork is the address `asset:///now_playing.png`. The image's bytes then don't travel with every item. Any id without a recording is refused.
- On every verse change it saves the place through `ReadingProgress` (screen `"chapter"`).
- At the end of the chapter it unloads and sets `ChapterPlayback.endedChapter`. That chapter's next Play starts at verse 1.
- Tapping the notification sends the launcher intent with `FLAG_ACTIVITY_SINGLE_TOP`. The notification's small icon is `ic_notification`.
- Swiping the app away stops it (`onTaskRemoved` calls `pauseAllPlayersAndStopSelf()`), as on iOS.
- Manifest: the permissions `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK` and `WAKE_LOCK` (the player holds a local wake mode while it plays). Media3's `ACCESS_NETWORK_STATE` is removed with `tools:node="remove"`: the app plays only bundled files. The service has `foregroundServiceType="mediaPlayback"`. Media notifications need no notification permission.

**The Previous rule** (`PreviousRule`, a `ForwardingSimpleBasePlayer` around the ExoPlayer, spec 6.3.3):
- Previous restarts the verse after more than 2 seconds of listening. Otherwise it plays the verse before. Verse 1 restarts itself (`ReadingLogic.previousIndex`).
- Listening time is media time divided by the speed. The rule holds at 0.25x and at 2x. ExoPlayer's own cutoff is 3 s of media time.
- The player bar, the lock screen, the notification and headset buttons all go through it.
- It publishes the same cutoff (`maxSeekToPreviousPositionMs`: 2,000 ms times the speed). A controller's own guess then shows the right verse before the service answers.

**Outside controllers.** In `onConnect`, the app's own screens get the default commands. The notification, the lock screen and other apps get only play and pause, prepare, stop, next, previous and the commands that read what's playing. No seeking: the scrubber can't be dragged, as on iOS. No queue changes, repeat, shuffle or speed. Those would break the chapter's end and the Previous rule.

**ChapterPlayerConnection** (`audio/ChapterPlayerConnection.kt`) is the controller holder.
- `MainActivity` creates it and provides it to the screens as `LocalChapterPlayer`. It connects a `MediaController` in `onStart` and releases it in `onStop`. The service keeps playing in between.
- It publishes a `State` for the player bar: connected, chapter, index, count, playing and speed. Playing reads false while a call's ring or the assistant holds the audio for a moment.
- `playPause` toggles the loaded chapter, or loads this one at a start index and plays. `playFrom` is Play from This Verse. Also `next`, `previous`, `setSpeed` (natural pitch) and `position()` for word follow.
- Every load sets the saved `playbackSpeed`. A service that outlived the screens may hold an older one.
- `unload()` stops and empties the player. That takes down the notification. It also forgets an ended chapter. An unload asked for before the controller connects runs once it does.

`ChapterPlayback` (in `PlaybackService.kt`) holds `endedChapter` and `place`. `place("BG2.47")` gives (2, 47).

### Word follow

Spec 6.4:
- While the reading view is in front and its chapter plays, it reads the player's position ten times a second (`repeatOnLifecycle(STARTED)`). Nothing runs in the background. It catches up on return.
- `GitaDataService.timing(verseId)` gives the line spans from `chant_data.json` and the word starts from `word_times.json`. It is null when either file lacks the verse or their line counts differ.
- `ReadingLogic.litWord` finds the word. `litRange` finds it in the displayed Sanskrit and Roman letters. When a text's words don't line up one for one, that text shows plain. The verse's highlight carries the place.
- The lit word is drawn in the background color on `highlightBarColor`, as an `AnnotatedString` span.

## Learn (Abhyāsa)

The chant coach. Full design: [chant-coach-spec.md](chant-coach-spec.md).

- **When it shows:** the Learn button needs `deviceCanLearn()` (Android 13 or later with on-device speech recognition) and the verse's `learn` flag in `chant_data.json`. 680 of the 701 verses have it. The `learn/{verseId}` route draws nothing below Android 13 or without word data.
- **Listening:** `learn/ChantListener.kt`. `AudioRecord` (VOICE_RECOGNITION, 16 kHz mono) feeds the on-device `SpeechRecognizer` (hi-IN) through a pipe, from a plain thread. One recognizer serves the whole lesson: the on-device service allows one session at a time. A watchdog ends a session after 5 s with no sign of life. The Hindi model check gives up after 10 s and reports that speech recognition isn't answering. Calibration decodes the verse MP3 with MediaCodec and resamples it to 16 kHz.
- **Scoring:** `learn/ChantScorer.kt`, a rule-for-rule port of `scripts/chant_scorer.py`. It adds `devaToIast` because the recognizer writes Devanagari. Change the Python reference first and regenerate `scripts/data/scorer_fixtures.json`. Then mirror the change here and in `ChantScorer.swift`. `ChantScorerFixtureTest` (4 tests) checks the Kotlin scorer against the fixtures.
- **Lesson:** `ui/learn/LessonState.kt` (steps, calibration, takes) lives in `LessonHolder`, a ViewModel. A rotation keeps a take. `LessonScreen.kt` draws it. The app going to the background ends a take.
- **Reciter:** the verse player's `playLine`.
- **Progress:** `state/LearnProgress.kt`.
- **Permissions:** `RECORD_AUDIO`, asked when a lesson opens. The manifest's `<queries>` lets the app find the speech recognition service. Audio never leaves the phone.
- **Debug aids:** the `openVerse` and `openLesson` hooks open a lesson. `app/src/debug/.../learn/ListenerSelfTestActivity.kt` checks the listener on a phone. Its header says how to push a plan and recordings and start it.

## State and storage

Two SharedPreferences files with iOS's key names (spec 9). Each class keeps a `MutableStateFlow` per value and writes through on every change. Screens collect the flows as Compose state.

`gitavani_settings` (`state/AppSettings.kt`):

| Key | Type | Default | Notes |
|---|---|---|---|
| `selectedTheme` | String | `"sattva"` | `sattva`, `parchment`, `dusk` or `lotus` |
| `fontSize` | Float | 22 on a smallest width of 600 dp or more, else 18 | Saved at first launch. Folding or rotating never changes it |
| `defaultLanguage` | String | `"english"` | `english` or `hindi` |
| `showTransliteration` | Boolean | true | Roman letters |
| `showWordByWord` | Boolean | false | The verse screen's Word by word section is open |
| `playbackSpeed` | Float | 1 | One of `ReadingLogic.speeds`. Anything else reads as 1 |
| `followAlong` | Boolean | true | The reading view follows the recited verse |
| `preferredEnglishAuthor`, `preferredHindiAuthor` | String | `""` | Translators. Empty means the default |
| `preferredCommentaryLanguage` | String | `""` | Saved only when the reader taps a language |
| `preferredHindiCommentaryAuthor`, `preferredEnglishCommentaryAuthor`, `preferredSanskritCommentaryAuthor` | String | `""` | Saved when the reader taps an author |
| `hasSeenOnboarding` | Boolean | false | |
| `favoriteVerseIds` | String | none | A JSON array of verse ids, newest first |

`gitavani_progress`:

| Key | Type | Default | Written by |
|---|---|---|---|
| `lastReadChapter`, `lastReadVerse` | Int | 0 (no place yet) | `ReadingProgress` |
| `lastReadScreen` | String | `""` (reads as `"verse"`) | `ReadingProgress`: `"chapter"` or `"verse"` |
| `learnProgress` | String | `"{}"` | `LearnProgress`: a JSON object of verse id to `"learning"` or `"learned"` |
| `learnSeenNotCheckedNote` | Boolean | false | `LessonState`: the "Not checked" note has shown once |

`ReadingProgress` is one instance per process (`ReadingProgress.get(context)`). The chapter player's service writes it. Home's banner must see the change at once.

## Themes and contrast

- `theme/AppTheme.kt` has four themes. Sattva: white with a teal accent. Parchment: cream with an amber-brown accent. Dusk: dark with a gold accent. Lotus: warm cream with a saffron accent.
- Each theme has eight colors: background, primary text, secondary text, accent, card background, `slippedColor` (Learn's Slipped mark), `highlightColor` (behind the recited verse) and `highlightBarColor` (the margin bar, verse labels, the player bar). `textOnAccentColor` is the background color in every theme. `isDark` is true for Dusk.
- The values are exactly those of iOS's `Theme/AppTheme.swift` (spec 10.1).
- `theme/Theme.kt`: `GitaVaniTheme` fills Material 3's color scheme from the app theme. Material's own buttons, switches and menus get readable pairs. Screens take the `AppTheme` as a parameter.
- `res/values/themes.xml` and `res/values-v31/themes.xml` hold one window style per app theme. Its window and splash color is the theme's background.
- `scripts/check_theme_contrast.py` reads both apps' theme files and the Android window themes. It fails if the iOS and Android colors differ, if a window or splash background isn't its theme's background, or if a pair drops below its target. The targets: secondary text 7:1 on everything it sits on, other text 4.5:1, the margin bar 3:1 against the highlight. Run `python3 scripts/check_theme_contrast.py` after any color change. CI doesn't run it.

## Debug test hooks

Debug builds read intent extras that mirror iOS's launch arguments (spec 4.2.7). Release builds ignore them (`BuildConfig.DEBUG`). The UI tests and the screenshot sweep use them.

```bash
adb -s emulator-5580 shell am start -n com.omspark.gitavani.debug/com.omspark.gitavani.MainActivity <extras>
```

| Extras | Effect |
|---|---|
| `--es theme dusk` | Sets the theme before the window draws. In a new intent to a running app it changes in place |
| `--es favorites BG2.47,BG4.7` | Adds these verses to Favorites |
| `--ei openChapter 2` | Opens chapter 2 |
| `--ei openChapter 2 --ez play true` | Also plays it once the controller connects |
| `--ei openChapter 2 --ei verse 30` | Opens it at verse 30 |
| `--ei openChapter 2 --ei verse 30 --ez open true` | Also opens verse 30's screen on top, as Continue Reading does |
| `--es openVerse BG4.7` | Opens a verse screen |
| `--es openVerse BG4.7 --ez openLesson true` | Also opens its Learn lesson |
| `--es openRoute settings` | Opens `settings`, `help`, `about` or `favorites` |

They act once per launch: on a fresh launch and on each new intent (`onNewIntent`). They don't run again after a rotation or a process restore.

## Tests

- **Unit tests** (JVM, `app/src/test`): `ReadingLogicTest` (28) and `ChantScorerFixtureTest` (4). CI runs them.
- **UI tests** (`app/src/androidTest`): 55 tests in 10 classes. Compose tests launch the app through the debug hooks. `TestApp.reset()` gives each test a known start. They run only on the test emulator, through `scripts/android-ui-tests.sh`. The classes and commands are in the README.
- **The data task** checks its own output on every build.

## iOS to Android mapping

| iOS | Android |
|---|---|
| SwiftUI | Jetpack Compose (Material 3) |
| `@Observable` classes | `StateFlow`s in plain classes, held by `GitaViewModel` |
| UserDefaults | SharedPreferences, same key names |
| NavigationStack | Navigation Compose with string routes |
| `Services/ReadingLogic.swift` | `logic/ReadingLogic.kt` |
| `AudioService` (AVAudioPlayer) | `VersePlayer` (Media3 ExoPlayer) |
| `ChapterPlayer` (AVQueuePlayer, MPNowPlayingInfoCenter, MPRemoteCommandCenter) | `PlaybackService` (MediaSessionService) and `ChapterPlayerConnection` (MediaController) |
| `ChantListener` (SpeechAnalyzer, SpeechTranscriber) | `ChantListener` (on-device SpeechRecognizer) |
| `LessonModel` | `LessonState` |
| `Bundle.main.url(forResource:)` | `assets/` through AssetManager and `asset:///` URIs |
| DragGesture on the verse screen | HorizontalPager |
| UINavigationBarAppearance | TopAppBar colors from the theme |
| `@ScaledMetric` | `sp` units (they include the system font scale) |
| UIActivityViewController | `Intent.ACTION_SEND` through a chooser |
| The share card through ImageRenderer | `ShareCardRenderer` (StaticLayout on a Bitmap) |
| `.searchable()` | `SearchBar` composable |

## Where Android differs from iOS

Spec 13 gives each difference and its reason. In short:
- Touch targets are 48 dp. Icons are Material icons.
- Back closes an open search first.
- The lock screen and notification are Android's system media controls.
- Learn uses Android's recognizer, from Android 13. It has two setup states of its own. A rotation keeps a Learn take.
- Follow uses the lazy list's default scroll animation. The verse screen's pager slides with the finger.
- ExoPlayer takes full audio focus. Music that GitaVani paused may not resume by itself.
- A Devanagari cut can land a letter or two away from iOS's.
- Onboarding stays light in dark mode.

## Build, CI and release

- Commands, signing, CI and the release steps: [android/GitaVani/README.md](../android/GitaVani/README.md).
- The configuration cache is on for every build (`gradle.properties`).
- The applicationId and the namespace are `com.omspark.gitavani` (renamed from `com.nikhilsi.gitavani` on Dec 11, 2026). iOS keeps `com.nikhilsi.GitaVani`.
- Debug builds have `applicationIdSuffix ".debug"` (`com.omspark.gitavani.debug`), the version suffix `-debug` and the label "GitaVani (test)". They install next to the store app.
- Release builds run R8 and resource shrinking. `proguard-rules.pro` keeps kotlinx.serialization's serializers for the model classes.
- Signing is optional. `app/build.gradle.kts` creates the release signing config only when `keystore.properties` exists. The CI check builds without it, unsigned. That proves the release build works without the keystore.
- The keystore is the Play upload key. Play App Signing holds the app signing key.
- Releases go to Google Play only (since Dec 11, 2026), from the OmSpark LLC organization account. A release is a signed bundle built locally with `./gradlew bundleRelease` and uploaded in Play Console. There are no release tags, GitHub releases or F-Droid builds. The steps: the README's Releasing section.
