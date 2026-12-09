# GitaVani test plan

**Started:** December 9, 2026 (the ios-testing and android-build cards; AmritBani's plan is the model). This is the list of everything the app does on iOS and Android, with how each part is tested on each. It's also the current feature list: when a feature changes, this file changes in the same commit.

## How we test

Each layer catches a different kind of problem.

| Code | Layer | What it catches | Runs |
|---|---|---|---|
| L | Logic tests. iOS: `swift test` in `ios/ReadingLogicTests` (26) and `ios/ChantScorerTests` (3). Android: `./gradlew testDebugUnitTest` (ReadingLogicTest 28, ChantScorerFixtureTest 4). Both apps share the rules and the scorer fixtures | Wrong reading rules: the translator rule, cuts, word counts, the lit word, the Previous rule, scoring | Every change |
| D | Data checks: `scripts/validate_gita_data.py` (8 sections), `scripts/check_theme_contrast.py` (both apps' theme colors and Android's window colors), the Android build's data split checks (`buildSrc/SplitGitaData.kt`) | Missing or broken verses, translations, commentaries, timings; colors below 4.5:1 | Every data or color change |
| U | UI tests. iOS: `GitaVaniUITests/WalkThroughTests` (5). Android: `app/src/androidTest` (55 tests in 10 classes, `scripts/android-ui-tests.sh`) | A feature that doesn't work when a person uses it | Every change to a screen; all of them before a build goes out |
| A | Accessibility audits. iOS: Apple's audit inside the sweeps. Android: AccessibilityTest (12, Google's checks, Android 14 and later) | Missing labels, small tap areas, duplicate tap targets, contrast (iOS) | Before a build goes out |
| S | Sweeps. iOS: `GitaVaniUITests/SweepTests` on iPhone and iPad. Android: SweepTest through `scripts/android-sweep.sh` | Cut-off text and overlap at large text sizes and in every theme | Before a build goes out; Claude looks at every shot at the two largest sizes |
| E | Claude on Simulators and emulators: the Android 8 emulator (48 MB heap), Pixel Tablet, Pixel 10 Pro Fold, the 16 KB page-size image, an upgrade from the last release, calls and media keys by adb | Low memory, large screens, page size, upgrades, interruptions | Before a build goes out |
| P | A phone round with Nikhil (iPhone 15 Pro, Pixel 8a) | What needs a person: sound, the microphone in a room, headphones, the lock screen, feel | Before a build goes out, when he has time. The device run of the iOS UI tests needs only his phone plugged in and unlocked |
| R | Independent review (an Opus agent): breaker passes on each step | Bugs in the code and in the claims about it | Every change |
| C | Promise check, saved in docs/reviews | Store text, Help, About or a tester note that doesn't match the build | Before every build goes out |

Gaps say what nothing covers yet. "Not on a phone" means only Simulators or emulators have seen it.

## Home and finding things

| Feature | iOS | Android | Gaps |
|---|---|---|---|
| Home: the book header, Continue Reading, the 18 chapters; Help, Favorites and Settings | S, A | S, A (AccessibilityTest home) | |
| Continue Reading opens the screen the reader was on: the chapter at its verse, or the verse over its chapter | U (testDoubleTapOnContinueReadingOpensOnce), P | U (ReadingViewTest: continueReadingToTheChapter, continueReadingToTheVerse, continueReadingOpensTheVerseOverItsChapter, doubleTapOnContinueReadingOpensOnce) | |
| Search across all verses: Sanskrit, Roman letters, every translation; 2 characters, 300 ms wait, spaces at the ends ignored | U (testHomeSearchIgnoresATrailingSpace), L | U (SearchTest) | |
| Leaving search: Back closes it first; leaving with under 2 letters closes it; a result keeps the search and its place on the way back; no keyboard on return | U (testHomeSearchClosesWhenLeaving) | U (SearchTest: homeSearchFocusesAndBackClosesItFirst, homeClosesAOneLetterSearchOnLeaving, homeKeepsASearchForTheWayBackFromAResult, homeKeepsTheResultsScrollOnReturn) | iOS: the swipe back from a chapter with its search open, not on a phone |
| Favorites: the heart on a verse, Recent and Chapter Order, remove, the empty state | S, A | U (FavoritesSettingsTest: emptyFavorites, sortAndRemove), S, A | |

## The reading view (a chapter)

| Feature | iOS | Android | Gaps |
|---|---|---|---|
| Every verse with one translation; the translator menu sets the language and translator | S, P | U (translationMenuSetsLanguageAndTranslator), L (the translator rule) | |
| Read more and Show less on the chapter summary | S | S | No UI test on either |
| Tap a verse to open it; touch and hold for Play from This Verse | P | U (longPressPlaysFromThatVerse) | |
| The place is saved as the reader scrolls and kept through rotation, text size and window changes | P | U (scrollingSavesThePlace, backFromASwipedVerseFollowsIt), E (tablet, foldable) | |
| Chapter search: filters what's shown, hides the header and the player bar, its return rules | U (testChapterSearchKeepsNoKeyboardAfterAVerse) | U (ChapterSearchTest, 5; SearchTest: chapterSearchIconClearsTheFilter, chapterBackClosesSearchFirst) | |

## Listening

| Feature | iOS | Android | Gaps |
|---|---|---|---|
| The player bar: Play, Pause, Next, Previous (restart after 2 seconds, else the verse before), "Verse N of M" | L (the Previous rule), P | U (ChapterPlayerTest: playNextPreviousPause, nextBeforePlayMovesTheStart, nextBeforePlaySavesThePlace), L | |
| Speed from 0.25x to 2x, natural pitch, saved | P | U (speedIsSavedAndShown) | The sound at each speed: P |
| Follow keeps the verse on screen; off stays off; saved | P | U (followTurnsOffAndIsSaved) | |
| The verse being recited is highlighted, and the word being chanted inside it | L (the lit word: all 6,304 timed words), S (Chapter 2, playing), P | L, S | The word's timing against the sound: P |
| Playback stops on leaving the chapter, opening a verse or search; keeps going through rotation | P | U (leavingTheChapterStopsIt, openingSearchStopsItAndHidesTheBar, leavingForAVerseForgetsTheChosenStart, rotationKeepsItPlaying) | |
| The end of a chapter: the next Play starts at verse 1 | P | U (leavingForgetsTheEndedChapter) | |
| Keeps playing with the phone locked; lock screen and notification controls | P | E (the notification's controls and media keys by adb on the emulator) | Android with the screen off: not on a phone |
| Calls pause it; headphones coming out pause it; other apps' audio pauses | P | E (a call by adb) | Android headphones out: not on a phone |

## The verse screen

| Feature | iOS | Android | Gaps |
|---|---|---|---|
| "Chapter X, Verse Y", the Sanskrit, Roman letters (Romanize), the translation by the translator rule | S, L | S, L, U (translationSwitchResetsOnRevisit) | |
| Swipe or Previous and Next between verses, across chapters | P | U (backFromASwipedVerseFollowsIt) | |
| Play the verse; leaving stops it; rotation keeps it | P | U (VerseScreenTest: backStopsTheVerse, settingsStopsTheVerse, rotationKeepsTheVersePlaying) | |
| Word by word: each word in Devanagari and Roman letters with its meaning | S (Verse 2.47 word by word) | S | |
| Commentary: language and author, Read more | S (Commentary), A | S | |
| Share as an image card; text when the card can't be made or is too tall | P | U (shareSendsTheImage, shareSendsTextWhenTheCardWouldBeTooTall) | |
| An unknown verse shows "Verse not found" | | U (unknownVerseShowsVerseNotFound) | iOS: no test |

## Learn (Abhyāsa)

| Feature | iOS | Android | Gaps |
|---|---|---|---|
| The Learn button only where the device can learn (iOS 27; Android 13 with an on-device recognizer) | P | P (Pixel 8a, 1.1) | |
| A lesson: the reciter's line, the microphone, marks, one tip, Try Again, Next Line, from memory | L (the scorer, shared fixtures), P (Nov 10) | L, P (Pixel 8a, 1.1), R (step 4 breaker) | The Simulator can't run Learn. Android rotation during a take and the reciter's sound: not on a phone in 1.2 |

## Settings, Help, About, onboarding

| Feature | iOS | Android | Gaps |
|---|---|---|---|
| Four themes, contrast in each | D, A (testThemes) | D, S, A | |
| Font size 14 to 28, plus the phone's text size | S (three sizes) | S (font scales 1.0 and 2.0) | |
| Default language; Roman letters on or off | U (testSettingsControlsHaveNames) | U (settingsChangeThemeLanguageAndLetters) | |
| Help: 15 items, the same in both apps apart from three Android names | S, C | S, A, C | |
| About: version and build, credits, the license with the Kaggle listing, privacy | S, C | S, A, C | |
| Onboarding: 4 pages, Skip, Get Started | S | U (onboardingPagesThenSkipReachesHome), S | iOS at AX-XL: the text scrolls behind the page dots (next update) |
| Debug launch aids run once and never in release builds | | U (hooksDontRunAgainAfterRotation), R (the release APK checked) | |

## Platform and release

| Feature | iOS | Android | Gaps |
|---|---|---|---|
| Large screens | S (iPad Pro 11 and 13) | E (Pixel Tablet, Pixel 10 Pro Fold) | |
| A phone with little memory | | E (the Android 8 emulator: data ready in 165 to 200 ms, about 20 MB heap) | |
| 16 KB memory pages | | E (zipalign, the 16 KB emulator runs every UI test) | |
| An update keeps settings, favorites and the place | | E (1.0.0 to 1.2.0 on the emulator, Dec 9) | iOS: no test |
| Themed and adaptive icon | | | Android themed icon: not on a phone |
| Store text, screenshots, Help and About match the build | C (docs/reviews/2026-12-09-promise-check.md) | C | |

## Running the tests

**iOS.** `xcodebuild test -project ios/GitaVani/GitaVani.xcodeproj -scheme GitaVani -destination 'id=<Simulator or iPhone>'`, on an iPhone and an iPad Simulator. Read the results with `xcrun xcresulttool get test-results summary`, and the screenshots with `export attachments`. On Nikhil's iPhone, run SweepTests and the walk-throughs that don't type (Apple's typing bug, FB24932647). Expected audit issues and why: `GitaVaniUITests/AuditRules.swift` and `SweepReviewed.swift`.

**Android.** On the test emulators only, never Nikhil's phone: `scripts/emulator.sh start <avd>`, then `scripts/android-ui-tests.sh [Class]`. The sweep: `scripts/android-sweep.sh <folder> [scales]`. Details: android/GitaVani/README.md.

**Logic and data.** `cd ios/ReadingLogicTests && swift test`, `cd ios/ChantScorerTests && swift test`, `cd android/GitaVani && ./gradlew testDebugUnitTest`, `python3 scripts/validate_gita_data.py`, `python3 scripts/check_theme_contrast.py`.

## What still needs a person

- How the recitation sounds at every speed, and the word highlight against the sound.
- Learn with a real voice in a real room.
- The lock screen, headphones, the car, a call.
- On Android, the items Nikhil skipped on Dec 9: rotation during a Learn take, the themed icon, a Dusk cold start on Android 8 to 11, headphones out, Learn's reciter, a hardening "muted" entry seen once.
- Whether it feels right.
