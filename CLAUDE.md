# Claude Code Development Guide

---
**Last Updated**: November 9, 2026
**Purpose**: Rules and workflow for working with this codebase
---

## 🎯 Starting a New Session

**Read these docs in order:**

1. **CLAUDE.md** (this file) - Rules & workflow
2. **README.md** - Project overview
3. **docs/architecture.md** - Full architecture, data model, screen flow, theming, build order
4. **CURRENT_STATE.md** - What's built & current status
5. **CHANGELOG.md** - Version history & recent changes
6. **NOW.md** - What to work on next
7. **`git log --oneline -10`** - Recent commits

---

## 🚨 Critical Rules

### What Pisses Me Off (AVOID AT ALL COSTS)
1. **Unauthorized commits** - NEVER commit without explicit approval
2. **Over-engineering** - KISS principle always. This is a reader app, not a framework.
3. **Not reading requirements** - Full attention to specs, read architecture.md thoroughly
4. **Being lazy** - Read ALL the docs before starting
5. **Lying or pretending** - Say "I don't know" if unsure
6. **Not thinking critically** - Question things that don't make sense
7. **Adding dependencies without asking** - V1 has zero external Swift dependencies. Keep it that way.

### Golden Rules
1. **Always discuss architecture/flow BEFORE writing code**
2. **Document as you go** - Update CURRENT_STATE.md after completing features
3. **Small, focused changes** - Don't refactor the world in one go
4. **Test on both iPhone and iPad** - This is a universal app
5. **Production Mindset** - Build as if going to the App Store

---

## 🏗️ Architecture Summary

**This is a local-first iOS reader app. No backend. No network calls in V1.**

```
Bundled JSON (gita_data.json, 35.6 MB)
        │
        ▼
  GitaDataService (loads & parses at launch)
        │
        ▼
  SwiftUI Views (NavigationStack + NavigationPath)
        │
        ├── OnboardingView (first launch only)
        ├── ChapterListView (Home: book cover + chapter list)
        ├── ChapterDetailView (Reading view: every verse with its translation, listen and read along)
        ├── VerseDetailView (The verse screen: one verse, swipe between verses)
        ├── SettingsView (Themes, font, language)
        └── HelpView (Feature guide)
```

**Key architectural decisions:**
- **Bundled local data** - All 701 verses + 18 chapters in a single JSON file. No API calls at runtime.
- **Offline-first** - Works without internet. Always.
- **MVVM-lite** - Views + Services + Observable state. No heavy frameworks.
- **@Observable + UserDefaults** - Observable classes with didSet persistence for settings and bookmarks.
- **NavigationStack** - Standard iOS drill-down: Chapters → Verses → Detail.
- **DragGesture + buttons** - Verse navigation supports both swipe gestures and tap, works across chapter boundaries.
- **UINavigationBarAppearance** - Navigation bars themed via UIKit to match active theme.

**For full architecture details, data models, screen flow, and theming, see docs/architecture.md**

---

## 🗄️ Tech Stack

| Layer | iOS | Android |
|-------|-----|---------|
| Language | Swift / SwiftUI | Kotlin / Jetpack Compose |
| Minimum | iOS 17.0 | API 26 (Android 8.0) |
| Data | Bundled JSON (no database) | Bundled JSON (no database) |
| State | @Observable + UserDefaults | StateFlow + SharedPreferences |
| Navigation | NavigationStack | Navigation Compose |
| Audio | AVAudioPlayer | Media3 ExoPlayer |
| Target | iPhone + iPad | Phones + Tablets |
| Data Pipeline | Python 3.12+ (one-time script) | Same |

---

## 🗄️ Data Source

- **API**: Vedic Scriptures Bhagavad Gita API (`https://vedicscriptures.github.io/bhagavad-gita/`)
- **Data License**: LGPL-3.0 (via [Kaggle](https://www.kaggle.com/datasets/ptprashanttripathi/bhagavad-gita-api-database)). The author, Pt. Prashant Tripathi, also maintains vedicscriptures/bhagavad-gita, which GitHub lists as GPL-3.0. The apps use the Kaggle LGPL-3.0 grant, the more open one (Nikhil, Dec 8, 2026: "which ever is more open"); checked Dec 8 through Kaggle's API.
- **App License**: MIT
- **Data pipeline**: `scripts/fetch_gita_data.py` (API)
- **Validation**: `scripts/validate_gita_data.py` (8-section data validation)
- **Re-run pipeline** if you need to add/remove translators or the API updates

---

## 📚 Documentation Structure

**Root Level:**
- **CLAUDE.md** - Rules & workflow (this file)
- **README.md** - Project overview
- **CURRENT_STATE.md** - What's built, feature status
- **NOW.md** - Current priorities
- **CHANGELOG.md** - Version history

**Docs:**
- **docs/architecture.md** - Full iOS architecture, data model, screen flow, theming
- **docs/android-architecture.md** - Android architecture, Kotlin/Compose, build commands
- **docs/submission_prep.md** - App Store (iOS) submission checklist and code review
- **docs/play_store_prep.md** - Play Store (Android) submission checklist and configuration
- **docs/android-playbook.md** - Android distribution guide (Google Play only)
- **docs/testing/test-plan.md** - Every feature on iOS and Android, and how each is tested (update it with every feature)

**Code:**
- **scripts/** - Data pipeline (Python)
- **data/** - Generated JSON data file
- **ios/GitaVani/** - Xcode project and SwiftUI source
- **android/GitaVani/** - Android Studio project and Kotlin/Compose source

**Store Assets:**
- **appstore/** - iOS App Store metadata and screenshots
- **playstore/** - Google Play Store metadata, screenshots, and graphics

---

## 📂 Project Structure

```
GitaVani/
├── CLAUDE.md
├── README.md
├── CURRENT_STATE.md
├── NOW.md
├── CHANGELOG.md
├── docs/
│   ├── architecture.md
│   ├── android-architecture.md
│   ├── submission_prep.md
│   ├── play_store_prep.md
│   └── android-playbook.md
├── scripts/
│   ├── fetch_gita_data.py
│   └── validate_gita_data.py
├── data/
│   └── gita_data.json
├── ios/
│   └── GitaVani/
│       ├── GitaVani.xcodeproj
│       └── GitaVani/
│           ├── GitaVaniApp.swift
│           ├── ContentView.swift
│           ├── Models/
│           ├── Views/
│           │   ├── Onboarding/
│           │   ├── Chapters/
│           │   ├── Verses/
│           │   ├── Settings/
│           │   └── Common/
│           ├── Services/
│           ├── State/
│           ├── Theme/
│           ├── Resources/
│           │   └── gita_data.json
│           └── Assets.xcassets/
├── android/
│   └── GitaVani/
│       ├── app/src/main/java/com/omspark/gitavani/
│       │   ├── model/          # Data models (kotlinx.serialization)
│       │   ├── data/           # GitaDataService
│       │   ├── audio/          # VersePlayer, PlaybackService, ChapterPlayerConnection (Media3)
│       │   ├── state/          # AppSettings, ReadingProgress
│       │   ├── theme/          # AppTheme, MaterialTheme wrapper
│       │   ├── ui/             # Compose screens
│       │   └── viewmodel/      # GitaViewModel
│       ├── app/src/main/assets/ # audio/ and now_playing.png (the lock screen artwork). The verse data is split from data/ at build time (buildSrc/SplitGitaData.kt)
│       └── gradle/             # Build config
├── .github/workflows/   # CI
│   └── android-check.yml # Android tests, lint and an unsigned release build on pushes to main
├── appstore/            # iOS App Store assets
│   ├── metadata/        # Description, keywords, review notes
│   └── screenshots/     # iPhone + iPad screenshots
└── playstore/           # Google Play Store assets
    ├── metadata/        # Description, store settings, signing info
    └── screenshots/     # Phone + 7" tablet + 10" tablet screenshots
```

## 📂 Build Order (V1 Complete)

1. ✅ Documentation & architecture
2. ✅ Data pipeline: fetch, parse, and validate scripts
3. ✅ Xcode project setup: iOS 17+, universal, bundled JSON
4. ✅ Models: Chapter, Verse, Translation, Commentary, Language, LocalizedText, GitaData
5. ✅ GitaDataService: load and parse JSON
6. ✅ ThemeManager + AppSettings: 4 themes + persistent settings
7. ✅ ChapterListView: home screen with book cover header
8. ✅ ChapterDetailView: read-more summary + verse list (the reading view since 1.2)
9. ✅ VerseDetailView: main reading screen
10. ✅ Verse navigation: DragGesture + prev/next buttons (cross-chapter)
11. ✅ Settings screen: theme, font size, language, transliteration
12. ✅ Resume reading: auto-bookmark + home banner
13. ✅ Polish: onboarding, help screen, app icon, themed nav bars

---

## 🎨 Theming

4 built-in themes:
- **Sattva**: Clean, white, modern
- **Parchment**: Warm cream, classic book feel
- **Dusk**: Dark mode, gold accents
- **Lotus**: Saffron tones, devotional

- **iOS**: Defined in `AppTheme.swift`, managed by `ThemeManager.swift`. Applied via UINavigationBarAppearance. Persisted via UserDefaults.
- **Android**: Defined in `AppTheme.kt`, wrapped in `Theme.kt` (MaterialTheme). Applied via Compose theming + edge-to-edge status bar. Persisted via SharedPreferences.

---

## ⚠️ Reminders

- This app is a **gift for my wife**. Quality and polish matter.
- She's using a **crappy app with colored backgrounds, hard-to-read fonts, and ads**. We're building the antidote.
- The data source API is **static and free**: no API keys, no rate limits.
- **No external dependencies**. iOS: SwiftUI + Foundation + UIKit only. Android: Jetpack/AndroidX only. Media3 brings Google's Guava (Apache-2.0) along for its futures; nothing else is added for it.
- **MIT license** on app code, **LGPL-3.0** on data source. Source code is public on GitHub.
- **Do not optimize without discussing first**: always discuss architecture/approach before making changes.

### Android Build Commands
```bash
# Java: Android Studio's bundled JDK (25 since Rabbit 3) or Homebrew's openjdk@17 (what CI uses)
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"

# Debug build
cd android/GitaVani && ./gradlew assembleDebug

# Release AAB (signed, for Play Store)
cd android/GitaVani && ./gradlew bundleRelease

# UI tests, on the test emulator only (never a connected phone)
scripts/emulator.sh start gv-api37-pixel8a && scripts/android-ui-tests.sh

# Install debug APK on connected device/emulator
~/Library/Android/sdk/platform-tools/adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Android Signing
- Keystore and credentials are gitignored (`keystore/` and `keystore.properties`)
- `build.gradle.kts` reads signing config from `keystore.properties`
- Signing config is conditional: builds succeed without keystore (unsigned). Android Check builds that way on every push
- The keystore is the Play upload key. Play App Signing holds the app signing key
- Backup the keystore password in a password manager

### Android Distribution
- **Google Play only** (since Dec 11, 2026). The package is `com.omspark.gitavani` (renamed Dec 11 from `com.nikhilsi.gitavani`; iOS keeps `com.nikhilsi.GitaVani`). The app lives in the OmSpark LLC organization account. Its production track is open: an organization account has no 12-tester rule
- **Old Play app** (`com.nikhilsi.gitavani`): transferred from Nikhil's personal account on Dec 11, 2026, it still carried that account's rule (a closed test with 12 testers for 14 days before production). Nikhil chose a clean start under OmSpark. The old app was deleted Dec 11 (recoverable until Dec 18). Google support was asked to close the personal account the same day
- **GitHub Releases and F-Droid**: dropped Dec 11, 2026. The releases and their tags are deleted. `release.yml` and `fastlane/` are gone. No APK on GitHub. The old F-Droid listing (`com.nikhilsi.gitavani`) stays as it is and gets no updates after 1.2.0 (Nikhil, Dec 11). Don't push `v*` tags: F-Droid's bot watches them
- **Releasing updates**: Bump versionCode/versionName in `build.gradle.kts`. Run the unit tests and the UI tests (test emulator only). Build the signed bundle locally with `./gradlew bundleRelease`. Upload it in Play Console to production (or internal testing first) and roll it out. Accounts and steps: the CenterEye cards app-store-accounts and android-build
