# Current State

**Last Updated**: December 11, 2026

## Status: iOS Live on the App Store / Android in Google Play Review

All V1 + V2 + V3 (audio) features built, tested, and shipped. iOS 1.2 (the reading view and listen along) has been live on the App Store since Dec 2, 2026. iOS 1.1.0 (Word by word and Learn) went live Nov 11, 2026. The first release, v1.0.0, went live Feb 18, 2026. iOS 1.2.1 (readability and fixes, build 11) has been live on the App Store since Dec 9, 2026, 9:21 PM PT. Android 1.2.0 (#739) went out on GitHub Releases Dec 9, 2026. On Dec 11, 2026 the Android package became com.omspark.gitavani and Android moved to Google Play only. GitHub Releases and F-Droid were dropped that day (see Android App below). Its first Play release, 1.2.0, went to Google for review the same day.

### 1.2: The Reading View and Listen Along (iOS)

Design: docs/reading-view-spec.md. Reviews: docs/reviews/reading-view-spec-review.md and docs/reviews/reading-view-breaker.md.

- [x] The chapter screen is the reading view: every verse with its Sanskrit, Roman letters and one translation (#666)
- [x] Translator menu: 6 English and 2 Hindi translators, defaults Prabhupada and Tejomayananda, a named fallback
- [x] Search inside a chapter at the top, over the text on screen
- [x] Continue Reading returns to the chapter or the verse screen, whichever the reader was on
- [x] Listen and read along (#669): verses back to back, the verse highlighted, Follow, speed 0.25x to 2x (#512)
- [x] Background playback with lock-screen controls
- [x] Word follow (#688): word_times.json from Apple's recognizer, 95.9% of lines of two or more words timed
- [x] ReadingLogic tests (26, in ios/ReadingLogicTests) and scripts/check_theme_contrast.py
- [x] Independent spec review (22 findings) and breaker pass (20 findings), all answered
- [x] Help entries, em dashes gone from the app's text
- [x] Nikhil's iPhone check (Dec 1): playing on, the lock screen, word follow, calls and AirPods
- [x] Second breaker pass on background playback and word follow (14 findings, all answered)
- [x] New App Store screenshots and listing text
- [x] Submitted for App Review, build 10 (Dec 1, 12:34 PM PT), released automatically after approval
- [x] Live on the App Store (Dec 2, 8:11 AM PT)
- [ ] Android (#739)

### Testing setup from AmritBani (#728, in progress)
- [x] UI test target and shared scheme (Dec 8)
- [x] Search bug from AmritBani and ShirdiVani: confirmed and fixed (Dec 8). Coming back to a screen no longer brings a search's keyboard back. Home's search closes when left with nothing typed.
- [x] The other shared-code fixes listed in #728: darker text in every theme, 44-point tap areas, onboarding, the verse screen's buttons at large text sizes (Dec 8)
- [x] Accessibility audit and sweeps on iPhone and iPad Simulators (Dec 8)
- [x] Fixes found by the Dec 8 inventory for the Android spec: Learn's Try Again spinner, VoiceOver names in Settings, 11 scholars (both apps), Home search ignores trailing spaces (both apps). Walk-through tests cover the search and the names (Dec 8)
- [ ] Test plan, device run, promise check
- [ ] Phone check: swipe back from a chapter with its search open

### What's Done

**Core App:**
- [x] Architecture design and documentation
- [x] Data pipeline: fetch, parse, and validate scripts
- [x] Generated gita_data.json: 18 chapters, 701 verses, 8183 translations, 11189 commentaries
- [x] Xcode project setup (iOS 17+, universal iPhone + iPad)
- [x] Swift models (Chapter, Verse, Translation, Commentary, Language, LocalizedText, GitaData)
- [x] GitaDataService: async background loading with dictionary lookups
- [x] ThemeManager: 4 WCAG-compliant themes with UINavigationBar appearance
- [x] AppSettings: persistent font size, language, transliteration, preferred authors
- [x] ReadingProgress: persistent last-read chapter/verse
- [x] Chapter list (home screen) with book cover header and resume reading banner
- [x] Chapter detail with read-more summary snippets + verse list
- [x] Verse detail (reading screen): Sanskrit shlok, transliteration toggle, translation
- [x] Language toggle (Hindi/English) with author picker
- [x] Chapter titles/summaries honor default language setting
- [x] Verse navigation: swipe gestures + prev/next buttons (works across chapters)
- [x] Settings screen: theme picker, font size slider, language, transliteration toggle
- [x] Settings gear icon accessible from all screens
- [x] Resume reading banner: auto-saves progress, tap to jump back
- [x] Themes fully applied: navigation bars, status bar, all views honor active theme
- [x] Font size applies globally (chapter list, verse list, chapter detail, reading screen)
- [x] Transliteration defaults to on for new installs
- [x] App display name set to "GitaVani"
- [x] First-launch onboarding (4 swipeable pages)
- [x] Help screen (accessible from ? icon on home screen)
- [x] App icon (lotus + open book, saffron gradient, AI-generated via Recraft)
- [x] Tested on physical device (iPhone 15 Pro)

**App Store Prep:**
- [x] Async data loading (background thread, no main-thread blocking)
- [x] Error state for data load failure
- [x] Print statements gated behind #if DEBUG
- [x] O(1) dictionary-based verse/chapter lookups
- [x] TranslationView state reset on verse swipe (.id modifier)
- [x] PrivacyInfo.xcprivacy manifest (UserDefaults declaration)
- [x] Accessibility labels on all icon-only buttons
- [x] About/Credits screen (version, attribution, license, privacy)
- [x] WCAG 4.5:1 color contrast verified + Lotus theme fixed
- [x] License files: MIT (app code) + LGPL-3.0 (data attribution)
- [x] App Store submission prep doc (docs/submission_prep.md)

**V2 Features:**
- [x] Commentaries UI: 17 authors, 3 languages (EN/HI/SA), language toggle + author picker
- [x] Commentary text truncation (1500 chars with Read more/Show less)
- [x] Commentary encoding fix (BG8.1, BG12.18 U+FFFD removed)
- [x] Persistent language/author selections for both translations and commentaries
- [x] Favorites: heart icon on verse detail, favorites list with sort toggle (Recent/Chapter Order)
- [x] Favorites accessible from home screen and chapter detail toolbar
- [x] Search: pull-down searchable on home (global) and chapter detail (chapter-scoped)
- [x] Search across Sanskrit, transliteration, and all translations with debounce
- [x] Dynamic Type: system text size scales on top of custom font slider via @ScaledMetric
- [x] Share verse: themed image card via iOS share sheet with text fallback

**V3 Audio:**
- [x] 701 Sanskrit verse audio files bundled (96kbps MP3, 126MB total)
- [x] Audio source: shlokam.org individual verse recordings
- [x] AudioService: AVAudioPlayer with play/pause/stop
- [x] Action bar UI below Sanskrit text: Play, Romanize, Save, Share buttons
- [x] Auto-stop when verse finishes playing
- [x] Audio stops on verse navigation (swipe, prev/next) and when leaving screen

**Word by Word (1.1, live on iOS since Nov 11):**
- [x] chant_data.json built from Swami Sivananda's word lists: 693 of 701 verses, 8,840 word parts
- [x] Word by word card under the action bar, closed by default, state remembered
- [x] Help entry
- [x] TestFlight build 1.1 (5)
- [ ] Nikhil's check of 10 verses
- [x] App Store release: 1.1.0 (build 8), live Nov 11, 2026

**Learn (1.1, live on iOS since Nov 11):**
- [x] Line timings for every verse, checked line by line: 1,549 of 1,572 lines pass; Learn on 680 verses
- [x] Scorer in Python, Swift and Kotlin, with shared test cases
- [x] iOS listener (SpeechAnalyzer, iOS 27+): streaming path matches the file trial on all 14 recordings
- [x] Android listener (on-device recognizer, Android 13+): pipe path checked on the Pixel 8a, with a watchdog for a recognizer that stops answering
- [x] Lesson screens on both platforms: Listen, each line, all lines, from memory; progress on the Learn button
- [x] Help entry
- [x] Lesson checked on the iPhone: opens and calibrates (my check), Nikhil tried 1.1 (build 6)
- [x] Independent code review: 9 bugs found and fixed (build 7)
- [x] Nikhil's iOS check passed (Nov 10, verse 1.1)
- [x] TestFlight 1.1 (7) approved for Family Testers (Nov 10). 1.1 (8) in the internal group
- [x] App Store release: with Word by word (build 8), live Nov 11, 2026
- [ ] Labelled take set and threshold check (spec section 11)
- [x] Nikhil's check on iOS (Nov 10, verse 1.1): a clean take from memory marked Learned; a planted mistake was caught. Android: not tested by Nikhil (his call); it stands on the Pixel 8a checks
- [x] Privacy page paragraph, App Store text and App Review note (Nov 10)
- [x] Android store text (Play, F-Droid): Nikhil read it (Nov 11)
- [x] Android target: 37 (Android 17) since Dec 8, 2026 (#739 step 1), past Play's Aug 31, 2026 floor of 36

**Website (gitavani.app):**
- [x] Domain purchased (gitavani.app on GoDaddy)
- [x] Static site at gitavani.app, on Cloudflare since Dec 4, 2026 (files in nikhilsi/websites, folder gitavani; published by hand). Was GitHub Pages from omsparkllc/gitavani-site, now archived
- [x] Landing page with app description and features
- [x] Privacy policy page (gitavani.app/privacy)
- [x] Support page with FAQ (gitavani.app/support)
- [x] Support email (thegitavani@gmail.com)

### What's Next
- [x] Apple Developer Program signup ($99/year): enrolled, pending activation
- [x] Add privacy policy link in app About screen: done (gitavani.app/privacy)
- [x] App Store screenshots (iPhone 6.9", iPad 13"): 8 each, all V2 features + 4 themes
- [x] App Store metadata (description, keywords, category): pushed via API
- [x] Update website landing page for V2 features
- [x] Developer enrollment activation: confirmed
- [x] Create app in App Store Connect: metadata, screenshots, categories, age rating, review notes
- [x] Upload build via Xcode: v1.0.0 (build 1), archived and uploaded via xcodebuild
- [x] TestFlight build: distributed to 3 testers (Family Testers group)
- [x] iPad layout refinements: larger default font size (22pt vs 18pt)
- [x] Update help screen for V2 features
- [x] V3 audio: 701 verse recordings bundled at 96kbps
- [x] App Store submission: v1.0.0 (build 3) submitted for review
- [x] App Store release: v1.0.0 live Feb 18, 2026

---

## Android App

**Status**: Google Play only since Dec 11, 2026. 1.2.0 in Google's review since Dec 11.
- **Package rename (Dec 11, 2026):** com.nikhilsi.gitavani became com.omspark.gitavani: the applicationId, the Gradle namespace and the Kotlin packages (source under app/src/*/java/com/omspark/gitavani). The debug build is com.omspark.gitavani.debug. The version stays 1.2.0 (versionCode 3). iOS is unchanged: its bundle ID stays com.nikhilsi.GitaVani.
- **New Play app (Dec 11, 2026):** created with package com.omspark.gitavani in the OmSpark LLC organization account (ID 5724558444795565032). Its production track is open: an organization account has no 12-tester rule.
- **Why a new app:** the old app (com.nikhilsi.gitavani), transferred from Nikhil's personal account on Dec 11, still carried the personal account's rule (a closed test with 12 testers for 14 days before production). Nikhil chose a clean start under OmSpark. The old Play app was deleted Dec 11. Play keeps it recoverable until Dec 18, 2026.
- **GitHub Releases dropped (Dec 11, 2026):** the releases v1.0.0, v1.0.0-android and v1.2.0 and their tags were deleted. .github/workflows/release.yml was removed. No APK on GitHub going forward.
- **F-Droid dropped (Dec 11, 2026):** fastlane/ (F-Droid's listing) was removed. Nikhil: nobody uses the F-Droid channel and he doesn't want it. The old F-Droid listing (com.nikhilsi.gitavani) stays as it is (Nikhil, Dec 11): no archive request and no new F-Droid app. Its recipe builds 1.2.0 from commit 47c3ba4, which is still on main. After that it gets no updates. Don't push v* tags: F-Droid's bot watches them.
- Android 1.1 was built but never released (no v1.1.0 tag). 1.2.0 carries its features.

**1.2.0 (#739, docs/android-1.2-spec.md), built Dec 8, 2026:** steps 1 to 12 done, each with its tests and a breaker pass (docs/reviews/2026-12-08-android-*.md). It brings Android to parity with iOS 1.2: the reading view, listening to a chapter with lock screen controls, word follow, iOS's colors and rules, and a fix for a launch crash on phones with little memory. Released Dec 9, 2026 on GitHub Releases (tag v1.2.0, deleted Dec 11):
- Help and About carry the text Nikhil approved Dec 9. The promise check: docs/reviews/2026-12-09-promise-check.md.
- Nikhil skipped his phone checks (Dec 9). Left untested on a real phone: rotation during a Learn take, the themed icon, a Dusk cold start on Android 8 to 11, headphones out, Learn's reciter, and a hardening "muted" entry seen once.
- Sent to Google for review Dec 11, 2026: production, full rollout, all 178 countries and regions. Publishing approval is off. It goes live when Google approves it. The playback declaration's video is unlisted on Nikhil's YouTube channel (https://www.youtube.com/watch?v=kp5gohwItlQ).

### What's Done (Android 1.2.0)
- [x] Toolchain: Kotlin 2.5.0 and Jetpack Compose (BOM 2026.12.00), Gradle 9.9.3, AGP 9.5.3, target and compile Android 17 (37.2), min API 26, Java 17 bytecode
- [x] Data: the build splits data/gita_data.json into a 5 MB core file read as a stream at launch and 18 commentary files loaded per chapter; chant_data and word_times copied in. The app no longer crashes at launch on a 48 MB heap
- [x] ReadingLogic: iOS's reading rules ported with iOS's tests (all 6,304 timed Sanskrit words light, 5,580 in the Roman letters)
- [x] Themes: iOS's exact colors in all 4 themes; scripts/check_theme_contrast.py checks both apps and the Android window colors
- [x] Shell: per-theme window and splash, onboarding, loading and error screens, insets on every screen, one rule for leaving a screen, debug test hooks
- [x] Navigation: Navigation Compose with 8 routes; Continue Reading opens the chapter or the verse, whichever the reader was on
- [x] Home: cover header, Continue Reading banner, the 18 chapters, search across all verses off the main thread
- [x] Reading view: every verse with one translation, the translation menu, the current-verse highlight, Play from This Verse, place saving, re-anchoring, chapter search with its return rules
- [x] Chapter player: a Media3 session service with lock screen and notification controls, iOS's Previous rule, speed from 0.25x to 2x, Follow, word follow
- [x] Verse screen: the pager across all 701 verses, the verse player (Media3), iOS's translator rule, the action bar, word by word, commentary, share as an image card
- [x] Learn (Android 13 and later): hardened against every failure path, iOS's wording
- [x] Favorites, Settings, About, Help; TalkBack labels and states; 48 dp targets
- [x] Large screens: checked on Pixel Tablet and Pixel 10 Pro Fold emulators
- [x] Adaptive launcher icon with a themed-icon layer; a lotus notification icon
- [x] Tests: unit tests (ReadingLogic, the scorer) and 55 UI tests in 10 classes, run on the test emulator only (scripts/android-ui-tests.sh); Google's accessibility checks; a screenshot sweep (scripts/android-sweep.sh)
- [x] 16 KB pages: the release APK passes zipalign's check and runs on the 16 KB emulator

### Distribution Setup (Android)
- [x] Release signing: keystore and keystore.properties (gitignored). The keystore is the Play upload key. Play App Signing holds the app signing key. Without them the release build is unsigned
- [x] GitHub Actions: Android Check on every push to main that touches the app or the data (unit tests, lint, the UI test build, an unsigned release build that proves the build works without the keystore)
- [x] Release workflow (.github/workflows/release.yml) removed (Dec 11, 2026). A release is a signed bundle built locally with `./gradlew bundleRelease` and uploaded in Play Console
- [x] GitHub Releases dropped (Dec 11, 2026): v1.0.0, v1.0.0-android and v1.2.0 and their tags deleted
- [x] F-Droid dropped (Dec 11, 2026): fastlane/ removed. It had been live since Apr 27, 2026 ([MR #34390](https://gitlab.com/fdroid/fdroiddata/-/merge_requests/34390))
- [x] The old F-Droid listing left as it is (Nikhil, Dec 11, 2026). Its recipe builds 1.2.0 from 47c3ba4. No v* tags from now on
- [x] Play Store developer account, device and phone verification, listing, internal testing release (v1.0.0, Feb 19)
- [x] Identity verification: no longer pending (checked Dec 8, 2026)
- [x] Trader status: non-trader on the personal account (Dec 8, 2026)
- [x] OmSpark LLC organization account created and verified (Dec 8, 2026, ID 5724558444795565032)
- [x] Transfer GitaVani to the OmSpark account: complete Dec 11, 2026, 6:24 AM PT. The transferred app kept the personal account's 12-tester rule
- [x] Package renamed to com.omspark.gitavani and a new Play app created in the OmSpark account (Dec 11, 2026). Its production track is open
- [x] New app's store listing, App content (11 declarations and the media playback foreground service with its video) and the 1.2.0 production release (Dec 11, 2026)
- [x] Old Play app (com.nikhilsi.gitavani) unpublished and deleted (Dec 11, 2026). Recoverable until Dec 18, 2026
- [ ] Close the personal Play account: asked of Google Play support Dec 11, 2026 (case 5-7279000041388)
- [x] First production release of com.omspark.gitavani sent for review (Dec 11, 2026)
- [ ] Google approves it and it goes live

### Android Feature Status

| Feature | Status |
|---------|--------|
| Reading view and chapter listening | Built (1.2.0) |
| Word follow | Built (1.2.0) |
| Verse screen, share, favorites, search | Built (1.2.0) |
| Word by word and Learn | Built in 1.1, first released in 1.2.0 |
| Onboarding, Help, About | Built; Nikhil approved the Help and About text Dec 9 |
| Release build | 1.2.0 signed bundle, 144.5 MB (Play installs about 140 MB) |
| Package | com.omspark.gitavani since Dec 11, 2026 (was com.nikhilsi.gitavani) |
| GitHub Actions CI | Android Check done. The release workflow was removed Dec 11, 2026 |
| GitHub Releases (APK) | Dropped Dec 11, 2026: releases and tags deleted |
| F-Droid | Dropped Dec 11, 2026. The old listing stays and gets 1.2.0 from its recipe, then no updates |
| Play Store | The only channel since Dec 11, 2026: a new app on the OmSpark account. 1.2.0 in review since Dec 11 |
| Production release | 1.2.0 sent for review Dec 11, 2026. It goes live when Google approves it |

---

### Known Issues
- 2 verses (BG12.3, BG12.18) have only 1 translation each (correct: the other scholars did not comment on them)
- 2 commentaries have U+FFFD encoding issues (BG8.1, BG12.18), from the upstream data. Commentaries are V2

### Data Stats

| Metric | Value |
|--------|-------|
| Chapters | 18 |
| Verses | 701 |
| Hindi translations | 2,050 (3 authors) |
| English translations | 6,133 (9 authors) |
| Commentaries | 11,189 (V2) |
| File size | 35.6 MB |

### Feature Status

| Feature | Status |
|---------|--------|
| Data pipeline | Done |
| Chapter list (Home) | Done |
| Chapter detail (Verse list) | Done |
| Verse detail (Reading screen) | Done |
| Sanskrit + transliteration | Done |
| Hindi/English translations | Done |
| Author picker | Done |
| Language-aware chapter titles | Done |
| Theming (4 themes, WCAG compliant) | Done |
| Theme applied to nav bars | Done |
| Font size control (global) | Done |
| Bookmark/resume | Done |
| Swipe navigation | Done |
| Prev/Next buttons | Done |
| Settings screen | Done |
| Settings gear on all screens | Done |
| Onboarding | Done |
| Help screen | Done |
| About/Credits screen | Done |
| App icon | Done |
| Privacy manifest | Done |
| Accessibility labels | Done |
| Async data loading | Done |
| Favorites | Done |
| Search | Done |
| Dynamic Type | Done |
| Share verse | Done |
| Sanskrit verse audio | Done |
| Word by word | Done (1.1, live Nov 11, 2026) |
| Learn | Done (1.1, live Nov 11, 2026) |
| App Store release | Live (v1.1.0, Nov 11, 2026). First release v1.0.0, Feb 18, 2026 |
| iPad layout | Done |
