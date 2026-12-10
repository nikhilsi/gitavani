# Changelog

## Unreleased

## [1.2.1] iOS, live 2026-12-09, and [1.2.0] Android, released 2026-12-09

iOS 1.2.1 is the readability release: the iOS entries below. Android 1.2.0 brings Android to parity with iOS 1.2 (#739): the Android entries below. Android 1.1 was never released, so Android 1.2.0 also carries 1.1's Learn and Word by word.

### Added
- UI tests for iOS (#728): a GitaVaniUITests target and a shared GitaVani scheme, so `xcodebuild test -scheme GitaVani` drives the app on a Simulator or a paired iPhone. The setup matches AmritBani's. Home's chapter rows carry test names (chapter.row.N), which change nothing people see.
- SweepTests: every main screen at three text sizes (default, XXXL, AX-XL) on iPhone and iPad with Apple's accessibility audit for cut-off text, labels and tap areas, and in all four themes for contrast. The audit rules came from AmritBani. A debug-only `-GVFavorites` fills Favorites for a launch.
- WalkThroughTests: Home's search left by Continue Reading, chapter rows and (on iPad) the bar's buttons, and by a result; a chapter's search left by a verse. Then back each time. Both pass on an iPhone 17 and an iPad Pro 11 Simulator (iOS 27.2). A swipe back from a chapter with its search open couldn't be automated and goes in a phone check.
- WalkThroughTests, Dec 8: a trailing space doesn't change Home's results, and Settings' switch and slider have names. All four walk-through tests pass on the iPhone 17 and iPad Pro 11 Simulators (iOS 27.2).

### Fixed
- Android: on phones that give apps a small memory budget (48 MB on the Android 8 emulator), the app crashed at launch reading its 36 MB data file into one string. The released 1.0.0 crashes the same way. The build now splits data/gita_data.json into a 5 MB core file and one commentary file per chapter (#739 step 2), the app reads the core file as a stream, and a chapter's commentaries load when one of its verses opens, kept in a cache sized to the phone's memory. On that emulator the data is ready in about 160 ms and verse 18.66 opens with its commentary. On the Pixel 8a, loading takes about 1.6 s instead of 2.15 s and the app holds 30 MB instead of 79 MB.
- Android (#739 step 4), checked on the Android 8 and 17 emulators:
  - Theme colors are iOS's exact values. scripts/check_theme_contrast.py now fails if the two apps differ, or if a window or splash color isn't its theme's background. Text on the accent color uses each theme's text-on-accent color: white on Dusk's gold read 1.75 to 2.2:1.
  - The first frame, its status bar icons and the Android 12+ splash have the reader's theme: a Dusk launch started white. The window behind screen transitions follows a theme change. The loading and error screens use the theme and iOS's words.
  - Onboarding follows iOS: the deeper saffron, iOS's text in full color, pages that scroll at large sizes, and nothing under the system bars. It shows while the data loads. On Android 8 its title was invisible and Skip sat under the navigation bar.
  - Previous and Next clear the navigation bar. With 3-button navigation they sat behind the system buttons.
  - Leaving a screen means the screen changes, nothing else: leaving the verse screen stops its audio (except for Learn), every screen change puts the keyboard away, and rotating no longer stops anything.
  - Search: Back closes an open search first. Opening one puts the cursor in it. The chapter's search icon clears the search when it hides it; it used to leave the list filtered. Home closes a search of fewer than 2 letters on leaving, as on iOS. Searches survive rotation, and their lists stop above the keyboard, on Android 8 too.
  - The verse screen: no title, with "Chapter X, Verse Y" as its first line; "Verse not found" for an unknown verse instead of verse 1.1; the translator by iOS's rule (Hindi opened on Sri Shankaracharya's commentary-length text); equal-width action buttons that drop their words when they don't fit; language switches and author chips of at least 48 dp that tell TalkBack which is selected; the commentary's 1,500-character cut counting characters as a reader sees them.
  - Share follows iOS: the default language and the same translator rule, iOS's card at 1,440 px, the image alone, and the text when the image can't be made or would be taller than 8,000 px. Sri Shankaracharya's 35,000-character 18.66 would have made a bitmap of about 200 MB. The card renders off the main thread under a new file name each time.
  - Learn: no failure in setup, calibration, a take or Hear My Try can end the app any more. Granting the microphone runs setup once, not twice. Rotation keeps a take and doesn't replay Listen. Android 13's download bar moves instead of sitting at 0%. Disabled buttons look disabled. The buttons and notices use iOS's words and colors.
  - An adaptive launcher icon from the same artwork, with a monochrome layer for themed icons. Launchers had put the old square icon on a white plate.
- Android (#739 step 5): the verse player is Media3's ExoPlayer 1.11.1, replacing MediaPlayer. Play, pause, resume, the end of a verse, the background, rotation and Back were checked on the Android 8 emulator, and a call (`adb emu gsm call`) on the Android 17 emulator. Headphones and Learn's reciter wait for the phone checks.
  - Play, pause and resume as before. A verse that ends resets to Play.
  - It now takes audio focus: other apps' music pauses while a verse plays. A notification sound only dips it. A call pauses it, and it stays paused afterward, as on iOS.
  - Headphones coming out pause it. It pauses when the app goes to the background, and rotating doesn't touch it.
  - Learn's reciter plays its stretch of the recording through the same player and always cleans up after itself.
- Android (#739 step 6): Listen to a chapter, as on iOS since 1.2. Checked on the Android 17 emulator.
  - A player bar at the bottom of a chapter: the verse ("Verse 3 of 72"), speed from 0.25x to 2x (saved, natural pitch), Previous, Play or Pause, Next and Follow. Before the first Play, Previous and Next choose where Play starts.
  - The chapter keeps playing with the phone locked or another app in front. Android's media controls on the lock screen and in the notification show "Chapter 2, Verse 3", GitaVani and the app's artwork, with Play, Pause, Previous and Next. The scrubber can't be dragged, as on iOS. Tapping the controls returns to the chapter.
  - Previous restarts the verse after 2 seconds of listening, else goes back one, at every speed, from the app, the lock screen and headset buttons.
  - A call pauses the chapter, which resumes after only if it was playing. Headphones coming out pause it. Leaving the chapter, opening its search, or swiping the app away stops it. Rotating doesn't.
  - While it plays, the verse being recited is saved as the reading place, and Follow keeps it at the top of the list. The screen stays on while playing.
- Android (#739 step 7): the reading view, as on iOS since 1.2. Checked on the Android 8 and Android 17 emulators.
  - A chapter opens with every verse top to bottom: "Verse N", the Sanskrit, the Roman letters when they're on, and one translation, with a caption when it isn't the header's translator. Tap a verse for the verse screen.
  - The header has the chapter's title, meaning and summary with Read more, and a translation menu: English (6 translators) or Hindi (2). One tap sets the app's language and that translator.
  - The verse being recited, or the start chosen with Previous and Next before Play, gets the highlight and a bar at its edge. A long press offers Play from This Verse, which TalkBack has as an action.
  - The verse at the top is the reading place, saved by the reader's own scrolling. Coming back from a verse the reader swiped on from follows to that verse. Continue Reading's verse opens over its chapter, so Back lands there. A change of text size, Roman letters, translator or width keeps the top verse at the top.
  - Search looks only at what's shown, starts at the first match, and closing it returns to the verse from before.
- Android (#739 step 12, checks so far):
  - 16 KB pages: the release APK passes zipalign's 16 KB check; its only native library, Compose's graphics path, is 16 KB aligned on all four ABIs; all 52 UI tests and the release build run on the Android 17.2 16 KB emulator (page size 16384).
  - Memory on the Android 8 emulator (48 MB heap): data ready in 165 to 200 ms; 20 MB of Java heap with 18.66 and its commentary open, 21.6 MB with chapter 18 open after it.
  - Accessibility: Google's checks pass on every main screen in Sattva and Dusk on Android 17 (AccessibilityTest). A planted unlabeled button made them fail.
  - Screenshot sweep (scripts/android-sweep.sh): 72 screenshots on the Android 17 phone emulator, 4 themes at font scales 1.0 and 2.0, with no clipped text or overlap.
- Android (#739 step 12, the final breaker pass over the whole app):
  - Home's search keeps its results and their place on the way back from a result. It used to flash "No results" and jump to the top.
  - A quick double tap opens a screen once. A double tap on Continue Reading had stacked the chapter twice.
  - TalkBack: one stop per word in Learn's parts, not two; the Continue Reading banner reads its chapter and verse as a button.
  - About's links are 48 dp tall.
  - The commentary cache now survives a trip to the background; the system still clears it when memory runs short.
  - The app no longer asks for "view network connections": Media3's network permission is removed. The chapter player holds a wake lock while it plays with the screen off.
  - The build checks that every verse files under chapters 1 to 18 and that each chapter has the verses it counts.
  - Android Check builds the UI tests too.
- Android (#739 step 11): large screens, checked on new Pixel Tablet and Pixel 10 Pro Fold emulators (Android 17). All 35 UI tests pass on the tablet. The reading view is capped at 720 dp and centered, and a tablet's first launch saves the larger default font size (22). On the foldable, a chapter keeps playing through fold and unfold, with its verse, highlight and lit word in place. Nothing needed changing.
- Android (#739 step 10, first part): Favorites, Settings and Home follow iOS.
  - Favorites' snippet is the reading view's translation without the verse's number, cut at 120 characters; it was the first translation in the data. The remove heart is 48 dp. The Recent and Chapter Order switch tells TalkBack which is selected.
  - Settings: the theme tiles, the language switch and the Transliteration switch report their state to TalkBack; the font slider has a name and reads its size in points. The first launch saves the default font size, so folding or rotating a tablet doesn't change it.
  - Home has iOS's book icon above "GitaVani", and its chapter rows carry iOS's test names. About shows the build number with the version.
  - UI tests: FavoritesSettingsTest (3).
  - Continue Reading opens the screen the reader was on, as on iOS: a chapter place opens the chapter at that verse, a verse place opens the verse over its chapter, so Back lands in the chapter. It used to open the verse screen alone. UI tests: continueReadingToTheChapter and continueReadingToTheVerse.
- Android (#739 step 9): a chapter's search and its return rules, built with the reading view, now have UI tests (ChapterSearchTest): it hides the header and the player bar, matches only what's shown ("uvāca" is found with the Roman letters on, not off), closing it returns to the verse from before and saves it, and Back from a result keeps the search, with the result as the place to return to.
- Android (#739 steps 7 to 9, breaker pass): search keeps its place on the way back from a result; a paused verse shows the right lit word after Next, Previous or a rotation; TalkBack, keyboard and mouse scrolling now save the place (on leaving the screen); Next and Previous before Play save the start and Follow brings it up, as iOS's paused load does; TalkBack reads only the current verse as selected; Continue Reading's verse is where the list starts; line heights follow iOS's natural height plus spacing; a fast double tap can't open two verse screens. 37 UI tests passed on the Android 8 emulator then; the suite has 55 tests now.
- Android (#739 step 8): word follow. Inside the verse being recited, the word being chanted lights up in the Sanskrit and the Roman letters, from the same word times as iOS (data/word_times.json). It's worked out ten times a second only while the chapter is on screen and playing. Checked on 2.47 on the Android 17 emulator.
  - From the breaker pass: a chapter that ended no longer makes every later visit start at verse 1; Follow scrolls only when the recited verse changes, not after a rotation or unlock; the notification has its own lotus icon; the lock screen and other apps get only play, pause, next, previous and stop.
- iOS: coming back to a screen whose search had the keyboard up could bring the keyboard back. On iPhone, Home's search reopened empty with the keyboard up after a chapter, every time (iOS 26.3 and 27.2). A chapter's search brought the keyboard back over its results after a verse in one run of two. AmritBani and ShirdiVani found it on Dec 5 in the Home they took from GitaVani. Moving between screens now goes through one path that puts the keyboard away first.
- iOS: leaving Home with its search open and fewer than two letters typed now closes the search. On iPhone, iOS hides Help, Favorites and Settings while searching, so they stayed hidden on return. A search the reader typed stays, with its results, for coming back from a verse.
- iOS readability (#728; Nikhil: "readability bugs me. and the use of light color fonts drive me nuts"):
  - Stronger text in every theme: darker in the three light themes, lighter gray in Dusk. Gray text now reads at least 7:1 against what it sits on (it was 4.5 to 6). The color used for chapter numbers, verse labels, links and the player reads at least 4.5:1. In Parchment it was 2.9 to 3.1, in Lotus 3.4 to 3.7. Each theme keeps its hue, and the light themes use one shade for links and the player. scripts/check_theme_contrast.py now holds every theme to these levels.
  - Dusk: the selected language, translator and sort labels, and Learn's filled buttons, were white on gold, about 2.2:1. They now use the theme's background color. Learn's outlined buttons use the main text color instead of the accent on its own light tint (about 4.1:1).
  - Onboarding: the Next and Get Started button's white text on bright orange read at 2.85:1. The saffron is deeper now (4.8:1). The subtitles and descriptions were light system gray and are now full color. The pages scroll at large text sizes instead of cutting words ("Welcome to Git...").
  - No see-through text: the faint icons on empty screens and the app name on the share image are solid. Switched-off buttons stay dimmed on purpose. The loading text and the Favorites list's heart use theme colors, not the system's light gray and red.
  - Tap areas of at least 44 points: Previous and Next, the language switches, the translator and commentator names, Favorites' sort switch and its hearts, commentary's Read more, About's links and onboarding's Skip.
  - The verse screen's action buttons grow with the text size, with their words one size larger. When the five words don't fit at full size, the bar shows icons only ("Romanize" was cut to "Roma..."). Saved uses the theme's red, not the light system red.
  - The commentary's Hindi, English and Sanskrit switch stacks one per row when the names don't fit side by side. Side by side at large sizes, "Sanskrit" broke into "San-skrit".
  - About's heading grows with the text size.
- From the Dec 8 inventory for the Android spec (docs/android-1.2-spec.md 14):
  - iOS Learn: when a lesson said "Learn isn't available on this device.", Try Again showed a spinner that never ended. It now checks the device again and shows the result.
  - iOS Settings: VoiceOver had no name for the Transliteration switch or the Font Size slider. The switch now reads its title and description once, the slider reads its size in points, and the two "A" marks beside it are skipped.
  - iOS and Android: onboarding and About said translations come from 12 scholars. The data has 11 translators (12 translator and language pairs). They say 11 now, like the store text and README.
  - Home search matched the text with its spaces, so a trailing space ("dharma ") found 21 verses instead of 43. iOS and Android now ignore spaces at either end, and Android's chapter search too.
  - iOS: the commentary language is saved only when the reader taps one. It was also saved when the screen picked it, so with the app in Hindi, opening a verse saved Hindi, and commentary stayed Hindi after the app switched to English. Found by the Android step 4 breaker pass; Nikhil agreed the fix Dec 8. Ships in the next iOS build.
  - iOS Learn: two quick Try Again taps could start two checks and leave a calibration running after the lesson closed. The second tap is ignored now, and a new calibration cancels any old one.
  - iOS Help: VoiceOver read each item's icon by its symbol name ("book.pages"). The icons are hidden from VoiceOver now, as on Android (Dec 9, from the iPad sweep).
  - Docs: the Learn spec's states, buttons, tips and data shape, and the architecture doc's status, screen diagrams and iPad font default, now match the code.

### Changed
- Android build toolchain (#739 step 1, docs/android-1.2-spec.md 4), the latest stable of each: Gradle 9.9.3, Android Gradle Plugin 9.5.3 with its built-in Kotlin, Kotlin 2.5.0, Compose BOM 2026.12.00, Navigation 2.10.2, Lifecycle 2.11.1, activity-compose 1.13.0, core 1.19.1, kotlinx-serialization 1.13.0. Targets Android 17 (API 37) and compiles against 37.2, which Compose 1.13 needs. Java 17 bytecode. Version 1.2.0 (versionCode 3). DataStore and the Compose preview tooling are gone (unused), with four unused members and two unused launcher drawables. Builds and its unit tests pass on JDK 17 and 25. Release builds work with no keystore.properties (unsigned, as F-Droid builds), which AGP 9 had broken. Runs on the Android 17 emulator: onboarding, Home, a verse and its audio, no crashes.
- Android: ReadingLogic.kt ports iOS's reading rules (#739 step 3): both translator rules with the usability filter and verse-number stripping, chapter search matching, the word-follow rules, Continue Reading's screen, the speeds and the Play, Previous and Next rules. ReadingLogicTest runs every case from ios/ReadingLogicTests against data/, plus one for Devanagari digits, where Kotlin and Swift read numbers differently. Both give the same counts: all 6,304 timed words light in the Sanskrit and 5,580 in the Roman letters.
- scripts/emulator.sh starts and stops one test emulator with a PID file and a log, and talks to the emulator only, never a connected phone.
- Android UI tests (#739, spec 12.2): Compose tests for onboarding, both searches, the verse screen's audio and leaving rule, rotation, per-verse state and share. They pass on the Android 8 and Android 17 emulators. scripts/android-ui-tests.sh runs them on the test emulator only and judges the run by its result file, because AGP 9.5.3 reported success once when it had run nothing. The test libraries are AndroidX and ship in no build of the app.
- CI: a new Android Check workflow runs the unit tests, lint and a release build with no keystore (as F-Droid builds it) on every push to main that touches the Android app or the data. The release workflow fires only on tags vX.Y.Z and stops if the tag doesn't match versionName.
- The data script (scripts/fetch_gita_data.py) uses the API's current routes under `/bhagavad-gita/`, at the API maintainer's request (GitHub issue #1). The new routes returned the same bytes as the old ones. A full run on Dec 8, 2026 passed the script's own checks with all 701 verses. The apps don't call the API. Their bundled data is unchanged.
- That run found four verses that differ from the bundled file (made Feb 11, 2026):
  - BG3.1 and BG3.2: small upstream fixes to Swami Ramsukhdas's Hindi translation.
  - BG8.1 (Sri Vallabhacharya, Sanskrit) and BG12.18 (Swami Ramsukhdas, Hindi): the API's copy now ends in a broken character (U+FFFD). Both texts were already cut off at that point. The Feb 11 parse of the upstream repo had the same character (in data/gita_data_parsed.json, removed below and kept in git history). A data refresh should strip it or keep the bundled text.

### Removed
- scripts/parse_gita_data.py and its output, data/gita_data_parsed.json. It read a local copy of the API site's repo. That repo no longer keeps the chapters/ and slok/ files. The site builds them when it publishes. The data itself now lives in vedicscriptures/bhagavad-gita with different file names. The script couldn't run anymore. scripts/fetch_gita_data.py does the same job.

## [1.2.0] - 2026-12-02 (iOS; Android shipped it in the 2026-12-09 release above)

The reading view and listen along, for iOS (docs/reading-view-spec.md). A tester asked for AmritBani's basic design: each verse with its English, read top to bottom. Android follows later (idea #670).

- iOS 1.2 (build 10) was submitted for App Review on Dec 1, 2026 at 12:34 PM PT, released automatically after approval. Build 9 went to the internal TestFlight group only. Build 10 adds the favorites fix so the store build matches the new screenshots.
- Apple approved it on Dec 2. It went live on the App Store at 8:11 AM PT.
- New App Store screenshots (10 per device, led by the reading view and listening), What's New, promotional text and description.

### Added
- The reading view (#666): a chapter opens with every verse top to bottom, each with its Sanskrit, the Roman letters when they're on, and one translation. Tap a verse for the verse screen.
- A translator menu at the top of a chapter: English (6 translators) or Hindi (2). The defaults are A.C. Bhaktivedanta Swami Prabhupada and Swami Tejomayananda. Sri Shankaracharya, Sri Ramanuja and Sri Abhinav Gupta carry commentary-length text and stay on the verse screen.
- A verse without the chosen translator shows the next one and names it under the text. BG12.3 and BG12.18, which have no Hindi, show their English.
- Listen and read along (#669): Play at the bottom of a chapter plays its verses back to back. The verse being recited is highlighted with a bar in the margin, and the page follows it (Follow).
- Speed from 0.25x to 2x with natural pitch, remembered (#512).
- Background playback: the chapter keeps playing with the phone locked or another app in front, with play, pause, next and previous on the lock screen.
- Word follow (#688): the word being recited lights up inside the highlighted verse. scripts/build_word_timings.py builds data/word_times.json from Apple's recognizer: 95.9% of lines of two or more words have word times.
- Continue Reading returns to the screen the reader was on: the chapter at that verse, or the verse screen.
- Help entries for both, and scripts/check_theme_contrast.py for the four themes.

### Changed
- Search inside a chapter stays at the top and looks only at the text on screen.
- The verse screen starts on the same default translators when none is chosen. In Hindi it used to start on Sri Shankaracharya's commentary-length text.
- Opening GitaVani no longer stops other apps' music. The audio session starts when something plays.
- The verse screen's Play pauses for a call or when headphones come out.
- Help says "verse screen" for the single verse, names the real Read more button, and the app's text has no em dashes.
- iOS 1.2 (build 9).

### Fixed (before release, from the breaker passes)
- 19 findings in the first pass (docs/reviews/reading-view-breaker.md), among them: Continue Reading to a verse losing the place, the page jumping after a text size change, and closing search not returning to the verse.
- Placeholder entries and BG18.45's copy of 5.10's text no longer show in the reading view.

## [1.1.0] - 2026-11-11 (iOS; Android shipped it in 1.2.0, 2026-12-09)

Word by word and Learn, on iOS and Android ([docs/chant-coach-spec.md](docs/chant-coach-spec.md)).

- iOS 1.1.0 (build 8) was submitted for App Review on Nov 10, 2026 at 12:43 PM PT.
- Apple approved it on Nov 11 at 8:11 AM PT. It went live on the App Store at 8:12 AM.
- Android 1.1.0 (versionCode 2) is built but not released. It waits for Nikhil's go.

### Added (Learn)
- Learn (Abhyāsa): practice chanting a verse one line at a time. The reciter chants a line. You chant it back. The phone marks each word Right, Slipped or Not checked, with one tip. Then all lines together, then from memory (first letters, then nothing). A clean take from memory marks the verse Learned. Progress shows on the Learn button.
- Listening is on the device: Apple's SpeechAnalyzer (hi-IN) on iOS 27 and later, Android's on-device recognizer (hi-IN) on Android 13 and later. Audio never leaves the phone. The reciter's lines go through the same recognizer when a lesson opens. Words the phone can't hear even from the reciter are Not checked.
- Line timings for every verse: `scripts/build_line_timings.py` writes `scripts/data/line_timings.json`. Its `--verify` option checks each line with Apple's recognizer. 1,549 of 1,572 lines pass. Learn is offered on the 680 verses whose lines all pass and that have word parts.
- The scorer: Python reference `scripts/chant_scorer.py`, shared cases in `scripts/data/scorer_fixtures.json`, plus Swift and Kotlin ports tested against them (`swift test` in `ios/ChantScorerTests`, `./gradlew testDebugUnitTest`).
- Debug-only listener self-tests for real phones. Through the live streaming path, the 14 trial recordings got the same marks as the Nov 9 file trial on the iPhone.
- Help entry for Learn, including the meaning of Abhyāsa (6.35).

### Fixed (before release, from an independent code review)
- A tap on Next while a take was starting could crash the iOS app.
- The reciter could stop just as a lesson opened (iOS).
- The microphone could stay on if Android's recognizer stopped answering.
- Rotating an Android phone restarted the lesson.
- Android could stay stuck on "Downloading" or on "microphone is off" after it was turned on in Settings.
- A double tap on Close or Learn acted twice (Android).
- "All words right" showed when no word could be checked.

### Added (Word by word)
- Word by word card on every verse: each word in Devanagari and IAST with its meaning, from the word lists in Swami Sivananda's English commentary. 693 of 701 verses (8,840 word parts). The other 8 say meanings aren't available yet.
- `scripts/build_chant_data.py` builds `data/chant_data.json`. A verse is shown only if its list passes every check. Hand review lives in `scripts/data/` (2 overrides, 144 word repairs).
- `validate_gita_data.py` section 9 checks the new file and its app copies.
- Help entry for Word by word on both platforms.
- Spec for Learn (Abhyāsa), the chant coach, with its independent review in `docs/reviews/`.

### Changed
- iOS 1.1 (build 8). Android 1.1.0 (versionCode 2).
- Learn's text says "device" rather than "phone", since it runs on iPad too.
- iOS asks for the microphone, Android for RECORD_AUDIO, both only when a lesson opens.
- iOS debug builds install next to the store app as "GitaVani (test)" (`com.nikhilsi.GitaVani.debug`), as Android debug builds already did.
- Android adds JUnit 4 for local tests only (`testImplementation`). Nothing new ships in the app.

## [Android 1.0.0 on F-Droid] - 2026-04-27

- F-Droid merged [MR #34390](https://gitlab.com/fdroid/fdroiddata/-/merge_requests/34390) and published v1.0.0
- F-Droid builds from source and checks for new `v*` tags on its own (`UpdateCheckMode: Tags`)

## [Android 1.0.0] - 2026-03-07

Native Android version: full feature parity with iOS. Distributed via GitHub Releases, F-Droid (pending review), and Google Play (pending closed testing).

### Added
- Native Kotlin + Jetpack Compose app (min API 26, target API 35)
- All 701 verses, 18 chapters with translations and commentaries
- 4 themes (Sattva, Parchment, Dusk, Lotus) with exact iOS color values
- Chapter list with book cover header and resume reading banner
- Chapter detail with expandable summary and verse list
- Verse reading screen with HorizontalPager swipe navigation
- Sanskrit text with transliteration toggle
- Hindi/English translations with author picker (12 scholars)
- Commentaries from 17 scholars in 3 languages with truncation
- Audio playback: 701 Sanskrit verse recordings via MediaPlayer with lifecycle awareness
- Search: global and chapter-scoped with 300ms debounce
- Favorites: save/unsave with sort toggle (Recent/Chapter Order)
- Share verse as themed image card (Sanskrit, transliteration, translation, branding) with text fallback
- Settings: theme picker, font size slider (14-28pt), language toggle, transliteration switch
- Onboarding: 4-page swipeable intro with Skip/Get Started
- Help screen with feature guide
- About screen with dynamic version via BuildConfig, credits, license, privacy, and external links
- Edge-to-edge display with themed status bar
- App icon matching iOS (lotus + open book on saffron gradient)
- FileProvider for secure image sharing
- Android architecture documentation (docs/android-architecture.md)
- Release signing: keystore with conditional config (F-Droid compatible)
- Signed release AAB: 134 MB (under 150 MB Play Store limit)
- GitHub Actions workflow: automated APK + AAB builds on tag push
- GitHub Releases: direct APK download for sideloading
- F-Droid submission: metadata YAML + Fastlane structure in repo, [MR #34390](https://gitlab.com/fdroid/fdroiddata/-/merge_requests/34390) submitted (pending review)
- Google Play Console: store listing, content declarations, screenshots, internal testing
- Play Store metadata and screenshots archived in playstore/ folder
- Android distribution playbook (docs/android-playbook.md)
- Play Store submission prep doc (docs/play_store_prep.md)

### Fixed
- MediaPlayer leak when prepare()/start() throws: player now released on failure
- AssetFileDescriptor double-close: replaced with Kotlin use{} block
- Audio pauses when app goes to background (lifecycle-aware via ProcessLifecycleOwner)
- startActivity() calls wrapped in try/catch for safety
- Language toggle buttons now fill equal width (was left-aligned)
- Icon deprecation warnings (Subject, OpenInNew → AutoMirrored variants)
- Release build minification enabled (isMinifyEnabled + isShrinkResources)

## [iOS 1.0.0 on the App Store] - 2026-02-18

- Apple approved v1.0.0 and it went live on the App Store (date from the public App Store listing)

## Before the first release (Feb 10 to 14, 2026)

The entries below are development milestones from before iOS 1.0.0. Their numbers aren't App Store or Play versions: the 1.1.0, 1.2.0 and 1.2.1 below are not the releases above with the same numbers.

## [1.3.0] - 2026-02-14

V3: Sanskrit verse audio and App Store submission.

### Added
- Sanskrit verse audio: 701 individual verse recordings bundled at 96kbps (126MB)
- AudioService with AVAudioPlayer: play, pause, stop, auto-stop on finish
- Action bar below Sanskrit text with Play, Romanize, Save, Share buttons
- Audio stops on verse navigation (swipe, prev/next, back button)
- Export compliance, content rights, app privacy, and pricing set via API
- App Store submission: v1.0.0 (build 3) submitted for review

### Changed
- VerseDetailView header simplified: action buttons moved below transliteration
- App Store description and review notes updated with audio feature
- Landing page (gitavani.app) updated with audio feature
- Keywords updated to include "audio"

## [1.2.1] - 2026-02-11

App Store submission and TestFlight distribution.

### Added
- App Store Connect listing: metadata, screenshots, categories, age rating, review notes pushed via API
- TestFlight beta distribution: "Family Testers" group with 3 testers
- iPad default font size increased to 22pt (vs 18pt on iPhone)
- Help screen updated with V2 features (commentaries, search, favorites, share)

### Changed
- Screenshots updated to 8 per device (iPhone 6.9", iPad 13") covering all V2 features and 4 themes

## [1.2.0] - 2026-02-11

V2: Scholar commentaries, favorites, and persistence improvements.

### Added
- Commentaries UI on verse reading screen: 11,189 commentaries from 17 scholars
- Commentary language toggle (English, Hindi, Sanskrit) with author picker
- Text truncation at 1,500 characters with Read more/Show less for long commentaries
- Persistent language and author selections for both translations and commentaries
- Favorites: heart icon on verse detail to save/unsave verses
- Favorites list accessible from home screen and chapter detail toolbar
- Favorites sort toggle (Recent vs Chapter Order)
- Empty state with instructions when no favorites saved
- Search: pull-down search bar on home screen (all verses) and chapter detail (chapter-scoped)
- Search across Sanskrit, transliteration, and all translations with 300ms debounce
- Smart match snippets showing context around the matched text
- Dynamic Type support: respects system text size setting alongside custom font slider
- Share verse: themed image card via iOS share sheet (Sanskrit, translation, branding)
- Share card renders at 3x resolution with current theme colors

### Fixed
- Commentary encoding issues in BG8.1 and BG12.18 (U+FFFD characters removed)
- VerseDetailView toolbar now honors theme background (was showing white border on Dusk)
- Translation author selection now persists across verse navigation

## [1.1.0] - 2026-02-11

App Store preparation: code review, hardening, licensing, and accessibility.

### Added
- About/Credits screen with app version, data attribution, license info, privacy statement
- PrivacyInfo.xcprivacy privacy manifest (UserDefaults declaration)
- Accessibility labels on all icon-only buttons (transliteration, settings, help, nav)
- Settings gear icon accessible from chapter detail and verse detail screens
- Chapter titles/summaries now honor default language setting (transliteration for English, Sanskrit for Hindi)
- LICENSE file (MIT for app code) and LICENSE-LGPL-3.0 (data attribution)
- App Store submission prep doc (docs/submission_prep.md)

### Fixed
- Data loading moved to background thread (was blocking main thread with 35.6 MB JSON)
- Error state when data fails to load (was stuck on "Loading..." forever)
- TranslationView state now resets properly when swiping between verses
- Lotus theme secondary text and accent color adjusted for WCAG 4.5:1 contrast compliance
- All 4 themes verified for WCAG AA color contrast

### Changed
- Verse/chapter lookups now O(1) via dictionaries (was O(n) linear search)
- Print statements gated behind #if DEBUG
- License changed from GPL-3.0 to MIT (app code) + LGPL-3.0 (data, via Kaggle source)

## [1.0.0] - 2026-02-11

V1 complete. All features built, tested on iPhone 15 Pro, docs updated.

### Added
- Book cover header on home screen (app name in serif, tagline, chapter/verse count)
- Read-more summary snippets on chapter detail (3-line preview with expand/collapse)

### Fixed
- Navigation bars now fully honor active theme (background color, title color, tint)
- Status bar adapts to dark themes via preferredColorScheme
- Transliteration defaults to on for new installs (was off)

### Changed
- Architecture docs rewritten to match V1 as built (data models, view hierarchy, technical decisions)
- All project docs updated for V1 completion

## [0.2.0] - 2026-02-11

### Added
- First-launch onboarding: 4 swipeable pages introducing features (skip/get started)
- Help screen: accessible via ? icon on home screen, explains all app features for older users
- App icon: lotus + open book with saffron gradient (AI-generated via Recraft)

### Fixed
- Settings controls (font size slider, transliteration toggle) now work correctly using @Bindable
- Font size setting now applies globally to chapter list, verse list, and chapter detail (was only on reading screen)

## [0.1.0] - 2026-02-11

### Added
- Complete V1 iOS app with full Bhagavad Gita reader functionality
- Xcode project (iOS 17+, universal iPhone + iPad, SwiftUI)
- Swift models: Chapter, Verse, Translation, Commentary, Language, LocalizedText, GitaData
- GitaDataService: loads and parses bundled 35.6 MB JSON (701 verses)
- Chapter list home screen with resume reading banner
- Chapter detail with collapsible summary and verse list
- Verse detail reading screen with Sanskrit shlok display
- Transliteration toggle for romanized Sanskrit
- Hindi/English language toggle with author picker (12 authors)
- Swipe gesture + prev/next button verse navigation (cross-chapter)
- 4 themes: Sattva (white), Parchment (cream), Dusk (dark), Lotus (saffron)
- Settings screen: theme picker, font size slider (14-28pt), language, transliteration
- Persistent reading progress with resume banner on home screen
- All settings persisted via UserDefaults

### Changed
- Deployment target set to iOS 17.0 (from default 26.2)
- App display name set to "GitaVani"

## [0.0.2] - 2026-02-11

### Added
- Data pipeline: parse_gita_data.py (reads from local repo clone, no API calls)
- Data validation: validate_gita_data.py (8-section comprehensive check)
- Generated gita_data.json: 18 chapters, 701 verses, 8183 translations, 11189 commentaries
- .gitignore

### Changed
- Removed dead code (unreachable return) in fetch_gita_data.py

### Validated
- All data verified: structure, chapter metadata, verse continuity, content quality, author coverage, Swift compatibility
- Local-parsed data matches API-fetched data (byte-identical)
- 2 known upstream encoding issues in commentaries (V2 scope)

## [0.0.1] - 2026-02-10

### Added
- Initial project documentation (architecture.md, CLAUDE.md, README.md)
- Data pipeline script (fetch_gita_data.py)
- Project structure and development workflow
