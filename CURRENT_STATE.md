# Current State

**Last Updated**: December 2, 2026

## Status: iOS Live on the App Store / Android Live on F-Droid and GitHub (Google Play not public yet)

All V1 + V2 + V3 (audio) features built, tested, and shipped. iOS 1.2 (the reading view and listen along) has been live on the App Store since Dec 2, 2026. iOS 1.1.0 (Word by word and Learn) went live Nov 11, 2026. The first release, v1.0.0, went live Feb 18, 2026. Android 1.1.0 is built and waits for Nikhil's go.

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
- [x] Data pipeline — fetch, parse, and validate scripts
- [x] Generated gita_data.json — 18 chapters, 701 verses, 8183 translations, 11189 commentaries
- [x] Xcode project setup (iOS 17+, universal iPhone + iPad)
- [x] Swift models (Chapter, Verse, Translation, Commentary, Language, LocalizedText, GitaData)
- [x] GitaDataService — async background loading with dictionary lookups
- [x] ThemeManager — 4 WCAG-compliant themes with UINavigationBar appearance
- [x] AppSettings — persistent font size, language, transliteration, preferred authors
- [x] ReadingProgress — persistent last-read chapter/verse
- [x] Chapter list (home screen) with book cover header and resume reading banner
- [x] Chapter detail with read-more summary snippets + verse list
- [x] Verse detail (reading screen) — Sanskrit shlok, transliteration toggle, translation
- [x] Language toggle (Hindi/English) with author picker
- [x] Chapter titles/summaries honor default language setting
- [x] Verse navigation — swipe gestures + prev/next buttons (works across chapters)
- [x] Settings screen — theme picker, font size slider, language, transliteration toggle
- [x] Settings gear icon accessible from all screens
- [x] Resume reading banner — auto-saves progress, tap to jump back
- [x] Themes fully applied — navigation bars, status bar, all views honor active theme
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
- [x] License files — MIT (app code) + LGPL-3.0 (data attribution)
- [x] App Store submission prep doc (docs/submission_prep.md)

**V2 Features:**
- [x] Commentaries UI — 17 authors, 3 languages (EN/HI/SA), language toggle + author picker
- [x] Commentary text truncation (1500 chars with Read more/Show less)
- [x] Commentary encoding fix (BG8.1, BG12.18 U+FFFD removed)
- [x] Persistent language/author selections for both translations and commentaries
- [x] Favorites — heart icon on verse detail, favorites list with sort toggle (Recent/Chapter Order)
- [x] Favorites accessible from home screen and chapter detail toolbar
- [x] Search — pull-down searchable on home (global) and chapter detail (chapter-scoped)
- [x] Search across Sanskrit, transliteration, and all translations with debounce
- [x] Dynamic Type — system text size scales on top of custom font slider via @ScaledMetric
- [x] Share verse — themed image card via iOS share sheet with text fallback

**V3 Audio:**
- [x] 701 Sanskrit verse audio files bundled (96kbps MP3, 126MB total)
- [x] Audio source: shlokam.org individual verse recordings
- [x] AudioService — AVAudioPlayer with play/pause/stop
- [x] Action bar UI below Sanskrit text — Play, Romanize, Save, Share buttons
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
- [ ] Android 16 target (compileSdk and targetSdk 36): Google Play takes only updates that target it since Aug 31, 2026. After ClearNews makes the same move

**Website (gitavani.app):**
- [x] Domain purchased (gitavani.app on GoDaddy)
- [x] Static site at gitavani.app, on Cloudflare since Dec 4, 2026 (files in nikhilsi/websites, folder gitavani; published by hand). Was GitHub Pages from omsparkllc/gitavani-site, now archived
- [x] Landing page with app description and features
- [x] Privacy policy page (gitavani.app/privacy)
- [x] Support page with FAQ (gitavani.app/support)
- [x] Support email (thegitavani@gmail.com)

### What's Next
- [x] Apple Developer Program signup ($99/year) — enrolled, pending activation
- [x] Add privacy policy link in app About screen — done (gitavani.app/privacy)
- [x] App Store screenshots (iPhone 6.9", iPad 13") — 8 each, all V2 features + 4 themes
- [x] App Store metadata (description, keywords, category) — pushed via API
- [x] Update website landing page for V2 features
- [x] Developer enrollment activation — confirmed
- [x] Create app in App Store Connect — metadata, screenshots, categories, age rating, review notes
- [x] Upload build via Xcode — v1.0.0 (build 1), archived and uploaded via xcodebuild
- [x] TestFlight build — distributed to 3 testers (Family Testers group)
- [x] iPad layout refinements — larger default font size (22pt vs 18pt)
- [x] Update help screen for V2 features
- [x] V3 audio — 701 verse recordings bundled at 96kbps
- [x] App Store submission — v1.0.0 (build 3) submitted for review
- [x] App Store release: v1.0.0 live Feb 18, 2026

---

## Android App

**Status**: Live on GitHub Releases and F-Droid (since Apr 27, 2026). Google Play not public: closed testing on Nikhil's personal account, which GitaVani leaves for the OmSpark LLC organization account (decided Dec 8, 2026)

**1.2 in progress (#739, docs/android-1.2-spec.md):** step 1 (toolchain: Gradle 9.9.3, AGP 9.5.3, Kotlin 2.5.0, target Android 17, CI check) step 2 (the verse data split at build time; fixes a launch crash on low-memory phones) step 3 (the reading rules ported from iOS, with iOS's tests) and step 4 (the shell, the verse screen, share, Learn's hardening, the adaptive icon) step 5 (the verse player on Media3) step 6 (the chapter player: a media service, lock screen controls, the player bar) step 7 (the reading view), step 8 (word follow), step 9 (chapter search), step 10's Favorites, Settings and Home details, and step 11 (large screens, checked on tablet and foldable emulators) done Dec 8, 2026. Step 10's Continue Reading routing and the Help, About and changelog text (docs/android-1.2-text-drafts.md) wait on the breaker and Nikhil's OK.

### What's Done (Android)
- [x] Project setup — Kotlin + Jetpack Compose, min API 26 (Gradle 9.9.3, AGP 9.5.3, target 37 since Dec 8, 2026)
- [x] Data loading — since Dec 8, 2026 a 5 MB core file read as a stream at launch; commentaries load per chapter (the build splits data/gita_data.json)
- [x] Models — all 6 model classes ported with kotlinx.serialization
- [x] Theme system — 4 themes with exact iOS color values, MaterialTheme wrapper
- [x] Navigation — Navigation Compose with 7 routes
- [x] Chapter list (Home) — book cover header, search icon, resume reading banner
- [x] Chapter detail — summary card, search, verse list
- [x] Verse detail — HorizontalPager swipe, Sanskrit, transliteration, translations, commentaries
- [x] Audio playback: Media3 ExoPlayer since 1.2 (#739 step 5), 701 MP3s from assets. Play, pause and resume; pauses in the background, on a call and when headphones come out
- [x] Search — global (home) and chapter-scoped with 300ms debounce
- [x] Favorites — heart toggle, favorites screen with Recent/Chapter sort
- [x] Share — themed image card (matching iOS) with text fallback via FileProvider
- [x] Settings — theme picker (2x2 grid), font size slider, language toggle, transliteration switch
- [x] About screen — dynamic version via BuildConfig, credits, license, privacy, external links
- [x] Help screen — feature guide with Material icons
- [x] Onboarding — 4-page HorizontalPager with Skip/Get Started
- [x] Edge-to-edge display with themed status bar
- [x] App icon — iOS lotus + open book design at all mipmap densities
- [x] Code review — MediaPlayer leak fix, lifecycle awareness, try/catch safety, release minification

### Distribution Setup (Android)
- [x] Release signing — keystore + keystore.properties (gitignored), conditional config for F-Droid
- [x] GitHub Actions — automated APK + AAB builds on tag push (`.github/workflows/release.yml`)
- [x] GitHub Releases — v1.0.0 APK available for direct download
- [x] F-Droid: [MR #34390](https://gitlab.com/fdroid/fdroiddata/-/merge_requests/34390) merged Apr 27, 2026. v1.0.0 is live on F-Droid. Fastlane metadata in repo (`fastlane/metadata/android/`). Summary/description pulled from fastlane (not YAML).
- [x] Play Store developer account ($25) — created
- [x] Signed release build (AAB) — 134 MB, under 150 MB limit
- [x] Play Console device + phone verification — done
- [x] Play Store listing (description, screenshots, graphics) — done
- [x] Internal testing release — v1.0.0 published Feb 19
- [x] Identity verification: no longer pending (checked Dec 8, 2026)
- [x] Trader status: non-trader on the personal account (Dec 8, 2026)
- [x] OmSpark LLC organization account created and verified (Dec 8, 2026, ID 5724558444795565032)
- [ ] Transfer GitaVani to the OmSpark account, then close the personal account (decided Dec 8, 2026). No 12 testers needed after the move
- [ ] Production release from the OmSpark account

### Android Feature Status

| Feature | Status |
|---------|--------|
| Data loading | Done |
| Chapter list (Home) | Done |
| Chapter detail | Done |
| Verse detail (Reading) | Done |
| Sanskrit + transliteration | Done |
| Hindi/English translations | Done |
| Author picker | Done |
| Commentaries (17 scholars) | Done |
| 4 Themes | Done |
| Font size control | Done |
| Bookmark/resume | Done |
| Swipe navigation | Done |
| Prev/Next buttons | Done |
| Settings screen | Done |
| Audio playback | Done |
| Search | Done |
| Favorites | Done |
| Share (image card) | Done |
| Word by word | Done (1.1.0, in testing) |
| Learn | Built (1.1.0, in device testing) |
| Onboarding | Done |
| Help screen | Done |
| About screen | Done |
| App icon | Done |
| Edge-to-edge | Done |
| Release signing | Done |
| Release AAB (134 MB) | Done |
| Play Store listing | Done |
| Internal testing release | Done |
| GitHub Actions CI/CD | Done |
| GitHub Releases (APK) | Done |
| F-Droid | Live (v1.0.0, Apr 27, 2026) |
| Closed testing (12 testers) | Not started |
| Production release | Blocked |

---

### Known Issues
- 2 verses (BG12.3, BG12.18) have only 1 translation each — correct, other scholars did not comment
- 2 commentaries have U+FFFD encoding issues (BG8.1, BG12.18) — upstream data, commentaries are V2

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
