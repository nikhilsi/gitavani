# GitaVani: Architecture Document

> **Voice of the Gita**: a Bhagavad Gita reader for iOS and Android
> Created: February 2026
> Author: Nikhil
> Status (Dec 8, 2026): iOS 1.2 on the App Store; Android 1.0.0 on F-Droid and GitHub; Android 1.2 in progress (docs/android-1.2-spec.md)
> Dec 11, 2026: Android is now com.omspark.gitavani and ships on Google Play only. GitHub Releases and F-Droid were dropped (CURRENT_STATE.md).

---

## 1. Project Overview

### 1.1 Purpose
GitaVani is a clean, ad-free iOS app for reading and studying the Bhagavad Gita. Built as a personal gift, it prioritizes readability, simplicity, and a beautiful reading experience over feature bloat.

### 1.2 Target Users
- Primary: Nikhil's wife, an English-first reader learning Hindi, part of a Gita study group
- Secondary: Family members and study group members

### 1.3 Platforms
- iPhone (primary, tested on iPhone 15 Pro)
- iPad (universal app; SwiftUI handles layout adaptation)

### 1.4 Phased Roadmap

| Phase | Features | Status |
|-------|----------|--------|
| **V1** | Chapter list, verse reader, Sanskrit/Hindi/English translations, 4 themes, bookmarking, transliteration, onboarding, help | Complete |
| **V2** | Commentaries (17 scholars, 3 languages), search, favorites, share verse, Dynamic Type | Complete |
| **V3** | Audio recitation of Sanskrit verses; read-along mode (1.2: the chapter reading view, listen and read along, word follow) | Complete |
| **V4** | Additional languages (Telugu, Tamil, Gujarati, Bengali, etc.), study group sharing features | Future |

---

## 2. Data Source

### 2.1 API: Vedic Scriptures Bhagavad Gita API
- **Base URL:** `https://vedicscriptures.github.io`
- **Docs:** https://vedicscriptures.github.io/docs/bhagavad-gita/
- **License:** GPL-3.0
- **Type:** Static REST API hosted on GitHub Pages (free, no API key, no rate limits)

### 2.2 Endpoints

| Endpoint | Description |
|----------|-------------|
| `GET /bhagavad-gita/` | All 18 chapters with metadata |
| `GET /bhagavad-gita/:ch/` | Single chapter info |
| `GET /bhagavad-gita/:ch/:sl/` | Specific verse with all translations and commentaries |

GitaVani's data script switched to these routes on Dec 8, 2026. The API's maintainer asked for it in GitHub issue #1 on nikhilsi/gitavani. They replace `/chapters`, `/chapter/:ch` and `/slok/:ch/:sl`. The old routes still answered that day with the same data.

### 2.3 Data Strategy: Bundled Local JSON

**Decision: Bundle all data locally with the app. No runtime API calls for V1.**

Rationale:
- The Gita is a static text. It never changes
- 701 verses with all translations and commentaries ≈ 35.6 MB, manageable
- Offline-first is essential for a reader app (commute, travel, no-wifi scenarios)
- Instant loading with zero network dependency
- No API downtime risk

### 2.4 Data Pipeline

The verse data comes from two scripts in `scripts/`:

1. **`fetch_gita_data.py`**: Fetches from API, normalizes, outputs `data/gita_data.json`
2. **`validate_gita_data.py`**: 8-section validation: structure, chapters, verse continuity, content quality, author coverage, commentary quality, Swift compatibility, data size

### 2.5 Raw API Structure (per verse)

The API returns each translator as a separate key with inconsistent field names:
```json
{
  "_id": "BG1.1",
  "chapter": 1,
  "verse": 1,
  "slok": "Sanskrit in Devanagari...",
  "transliteration": "Romanized Sanskrit...",
  "tej": { "author": "Swami Tejomayananda", "ht": "Hindi translation..." },
  "siva": { "author": "Swami Sivananda", "et": "English translation...", "ec": "English commentary..." },
  "rams": { "author": "Swami Ramsukhdas", "ht": "Hindi translation...", "hc": "Hindi commentary..." },
  "prabhu": { "author": "A.C. Bhaktivedanta Swami Prabhupada", "et": "English translation...", "ec": "English commentary..." }
}
```

Field key conventions in raw API:
- `ht` = Hindi translation
- `et` = English translation
- `hc` = Hindi commentary
- `ec` = English commentary
- `sc` = Sanskrit commentary

### 2.6 Normalized Structure (what we bundle)

```json
{
  "metadata": {
    "source": "Vedic Scriptures API",
    "source_url": "https://vedicscriptures.github.io",
    "license": "GPL-3.0",
    "generated_at": "2026-02-11T...",
    "total_chapters": 18,
    "total_verses": 701
  },
  "chapters": [
    {
      "chapter_number": 1,
      "verses_count": 47,
      "name": "अर्जुनविषादयोग",
      "translation": "Arjuna Visada Yoga",
      "transliteration": "Arjun Viṣhād Yog",
      "meaning": { "en": "Arjuna's Dilemma", "hi": "अर्जुन विषाद योग" },
      "summary": { "en": "...", "hi": "..." }
    }
  ],
  "verses": [
    {
      "id": "BG1.1",
      "chapter": 1,
      "verse": 1,
      "slok": "Sanskrit Devanagari text...",
      "transliteration": "Romanized text...",
      "translations": [
        { "author": "Swami Tejomayananda", "language": "hindi", "text": "..." },
        { "author": "Swami Sivananda", "language": "english", "text": "..." }
      ],
      "commentaries": [
        { "author": "Swami Sivananda", "language": "english", "text": "..." },
        { "author": "Sri Shankaracharya", "language": "sanskrit", "text": "..." }
      ]
    }
  ]
}
```

### 2.7 Data Stats

| Metric | Value |
|--------|-------|
| Chapters | 18 |
| Verses | 701 |
| Hindi translations | 2,050 (3 authors) |
| English translations | 6,133 (9 authors) |
| Commentaries | 11,189 (17 authors, 3 languages) |
| File size | 35.6 MB |

### 2.8 Available Translators

**Hindi Translations (3 authors):**
- Swami Tejomayananda
- Swami Ramsukhdas
- Sri Shankaracharya

**English Translations (9 authors):**
- Swami Sivananda
- Shri Purohit Swami
- Swami Adidevananda
- Swami Gambirananda
- Dr. S. Sankaranarayan
- A.C. Bhaktivedanta Swami Prabhupada
- Sri Ramanuja
- Sri Abhinav Gupta
- Sri Shankaracharya

All translators included. User can switch per-verse via author picker.

### 2.9 Known Data Issues
- 2 verses (BG12.3, BG12.18) have only 1 translation. Other scholars did not comment
- 2 commentaries had U+FFFD encoding issues (BG8.1, BG12.18), fixed in V2

---

### 2.10 Word by Word Data (chant_data.json)

- Built by `scripts/build_chant_data.py` from the word list that opens Swami Sivananda's English commentary in `gita_data.json`. Written to `data/chant_data.json` and copied to `Resources/` (and to the Android assets).
- Shape: `{ "source": ..., "verses": { "BG2.47": { "available": true, "lines": [ { "deva", "roman", "speaker", "parts": [ { "deva", "roman", "meaning" } ] } ] } } }`.
- A verse is `available` only if its list passes every check (header names the verse, coverage, alignment, every line gets parts). 693 of 701 as of Nov 9, 2026.
- Hand review: `scripts/data/chant_overrides.json` and `scripts/data/sivananda_gloss_fixes.json`.
- Loaded at launch by GitaDataService next to `gita_data.json`. Optional: if missing, the reader works and the card is hidden.
- Learn fields: each line's sound `key` and `audio` span (seconds in the verse MP3), each part's stretch `k` of the key, and a per-verse `learn` flag. `learn` is true when the verse has parts and every line passed the per-line check in `scripts/build_line_timings.py --verify` (680 verses as of Nov 9, 2026).

### 2.11 Learn (Abhyāsa)

The chant coach. Full design: `docs/chant-coach-spec.md`.

- **Listening:** `Services/ChantListener.swift` (iOS 27+). AVAudioEngine records the mic. iOS 27's `AnalyzerInputConverter` feeds `SpeechAnalyzer` with `SpeechTranscriber` (hi-IN). Each take and each calibration line gets a fresh `RecognizerSession`. Audio stays in memory for "Hear my try" and is never saved.
- **Scoring:** `Services/ChantScorer.swift`, a port of `scripts/chant_scorer.py`. Shared cases in `scripts/data/scorer_fixtures.json`. Tests: `cd ios/ChantScorerTests && swift test`.
- **Lesson:** `Views/Learn/LessonModel.swift` (steps, calibration, takes) and `LessonView.swift`. Opened full screen from the Learn button on the verse screen, shown only when `ChantListener.deviceCanLearn()` and the verse's `learn` flag are true.
- **Audio session:** `AudioService.setLessonMode(true)` switches to `.playAndRecord` with speaker and A2DP output for the lesson. Closing the lesson restores `.playback`. Since 1.2 the session is activated only when something plays (verse Play, the chapter player, a lesson) and given back with `.notifyOthersOnDeactivation`, so opening the app doesn't stop other apps' audio. A lesson keeps it while it runs.

### 2.12 The Reading View and Listen Along (1.2)

Full design: `docs/reading-view-spec.md`. Reviews: `docs/reviews/reading-view-spec-review.md`, `docs/reviews/reading-view-breaker.md`.

- **Reading view:** `Views/Chapters/ChapterDetailView.swift` shows every verse of a chapter (`ReadingVerseView`): Sanskrit, Roman letters when on, and one translation. One `scrollPosition(id:anchor: .top)` binding over a plain VStack tracks the verse at the top.
- **Rules:** `Services/ReadingLogic.swift`, plain tested functions: the eight translators the reading view offers, the defaults (Prabhupada, Tejomayananda), the named fallback, entries that count as missing, removing a verse's own leading number, search over shown text, the player's steps and the lit word. Tests: `cd ios/ReadingLogicTests && swift test`.
- **Player:** `Services/ChapterPlayer.swift`, one app-owned `AVQueuePlayer` holding the verse playing and the next. Speeds 0.25x to 2x with natural pitch. Plays in the background (audio background mode in `GitaVani-Info.plist`) with lock-screen controls and Now Playing info. `Views/Chapters/PlayerBarView.swift` is its bar.
- **Word follow:** `data/word_times.json` (`scripts/build_word_timings.py`, Apple's recognizer with word times, AmritBani's matching rules) gives each line's word starts. The player publishes the word being recited, and only the highlighted verse reads it.
- **Debug aids:** `-GVOpenChapter 2.47`, `-GVTapVerse`, `-GVScrollTo`, `-GVSearch` with `-GVSearchCloseAfter`, `-GVPlay`, `-GVPlayerNext`, `-GVNextVerses`, `-GVBackAfter`, `-GVContinue`. The simulator can't be tapped from a script; these act out the gestures.
- **Debug aids:** launch with `-GVOpenVerse BG4.7 -GVOpenLesson` to open a lesson. `-GVListenerSelfTest` runs `Services/ListenerSelfTest.swift` on a phone. Debug builds install as "GitaVani (test)" (`com.nikhilsi.GitaVani.debug`).

### 2.13 UI Tests (#728)

The testing setup from AmritBani, method in the CenterEye card ios-testing. Started Dec 8, 2026.

- **Target:** `ios/GitaVani/GitaVaniUITests` (XCUITest), run by the shared GitaVani scheme. Tests use the Debug build's launch arguments.
- **Run:** `xcodebuild test -project ios/GitaVani/GitaVani.xcodeproj -scheme GitaVani -destination 'platform=iOS Simulator,name=<a Simulator>' -only-testing:GitaVaniUITests`. Results: `xcrun xcresulttool get test-results summary --path <bundle>`.
- **Test names:** Home's chapter rows are `chapter.row.N`.
- **SweepTests:** `testSweep` opens every main screen at three text sizes and runs Apple's audit for cut-off text, labels and tap areas, keeping a screenshot of each. `testThemes` runs the contrast audit in all four themes; the screenshot's pixels overrule the audit on see-through glass (`AuditRules.swift`, from AmritBani). Flags a person has looked at and found whole go in `SweepReviewed.swift`. Run them on an iPhone and an iPad.
- **Contrast targets:** `scripts/check_theme_contrast.py` checks each theme's color pairs it lists: gray text at least 7:1 and the other theme text colors at least 4.5:1 on the backgrounds they sit on (Dec 8, 2026). Colors outside `AppTheme`, such as onboarding's saffron, are checked by `SweepTests.testThemes` on screen. Text on an accent-filled control uses the theme's background color (`AppTheme.textOnAccentColor`). Run the script before each build.
- **WalkThroughTests:** leaving Home's search and a chapter's search, then coming back. No keyboard on return, Home's search closed unless the reader typed a search.
- **Keyboard on screen changes:** `ContentView` gives the NavigationStack a path binding that puts the keyboard away before every push and pop. Without it, iOS brought a search's keyboard back on return.

## 3. Data Model (Swift)

### 3.1 Chapter

```swift
struct Chapter: Codable, Identifiable {
    let chapterNumber: Int
    let versesCount: Int
    let name: String              // Sanskrit name in Devanagari
    let translation: String       // English name
    let transliteration: String   // Romanized name
    let meaning: LocalizedText
    let summary: LocalizedText

    var id: Int { chapterNumber }
}
```

### 3.2 Verse

```swift
struct Verse: Codable, Identifiable {
    let id: String                // "BG1.1"
    let chapter: Int
    let verse: Int
    let slok: String              // Sanskrit in Devanagari
    let transliteration: String   // Romanized Sanskrit
    let translations: [Translation]
    let commentaries: [Commentary]
}
```

### 3.3 Translation & Commentary

```swift
struct Translation: Codable, Identifiable {
    let author: String
    let language: Language
    let text: String

    var id: String { "\(author)-\(language.rawValue)" }
}

struct Commentary: Codable, Identifiable {
    let author: String
    let language: Language
    let text: String

    var id: String { "\(author)-\(language.rawValue)-commentary" }
}

enum Language: String, Codable, CaseIterable {
    case hindi
    case english
    case sanskrit
}
```

### 3.4 LocalizedText

```swift
struct LocalizedText: Codable {
    let en: String
    let hi: String
}
```

### 3.5 GitaData (top-level wrapper)

```swift
struct GitaMetadata: Codable {
    let source: String
    let sourceUrl: String
    let license: String
    let generatedAt: String
    let totalChapters: Int
    let totalVerses: Int
}

struct GitaData: Codable {
    let metadata: GitaMetadata
    let chapters: [Chapter]
    let verses: [Verse]
}
```

JSON uses `keyDecodingStrategy = .convertFromSnakeCase` so `chapter_number` maps to `chapterNumber` automatically.

---

## 4. Screen Flow

```
┌──────────────────────────────────────────────────┐
│                                                  │
│   First Launch: Onboarding (4 swipeable pages)   │
│   - Welcome to GitaVani                          │
│   - Multiple Translations                        │
│   - Transliteration                              │
│   - Make It Yours (themes/fonts)                 │
│   [Skip] / [Next] / [Get Started]                │
│                                                  │
│   ↓ After onboarding (or on subsequent launches) │
│                                                  │
│   Home (Chapter List)           [?]  [♥]  [⚙]   │
│   ┌──────────────────────────────────────────┐   │
│   │       📖 GitaVani                        │   │
│   │    The Bhagavad Gita                     │   │
│   │    18 chapters · 701 verses              │   │
│   ├──────────────────────────────────────────┤   │
│   │ (search: the system's field, in the bar) │   │
│   ├──────────────────────────────────────────┤   │
│   │ ▸ Continue Reading: Ch 2, Verse 14       │   │
│   ├──────────────────────────────────────────┤   │
│   │ 1  Arjun Viṣhād Yog                 [47] │   │
│   │    अर्जुन विषाद योग                         │   │
│   ├──────────────────────────────────────────┤   │
│   │ 2  Sānkhya Yog                      [72] │   │
│   │    गीता का सार                              │   │
│   ├──────────────────────────────────────────┤   │
│   │ ...                                      │   │
│   └──────────────────────────────────────────┘   │
│                                                  │
│   ↓ Tap chapter                                  │
│                                                  │
│   Chapter Detail (Reading View, 1.2)             │
│   ┌──────────────────────────────────────────┐   │
│   │ Search this chapter...                   │   │
│   │ Chapter Summary (3-line preview)         │   │
│   │ Read more...                             │   │
│   │ English · A.C. Bhaktivedanta Swami ... ⌄ │   │
│   ├──────────────────────────────────────────┤   │
│   │ Verse 47 >                               │   │
│   │ कर्मण्येवाधिकारस्ते मा फलेषु कदाचन |        │   │
│   │ karmaṇyevādhikāraste mā phaleṣu ...      │   │
│   │ You have a right to perform your ...     │   │
│   ├──────────────────────────────────────────┤   │
│   │ ...                                      │   │
│   ├──────────────────────────────────────────┤   │
│   │            Verse 47 of 72                │   │
│   │ 1x    |◀   ▶   ▶|           ✓ Follow     │   │
│   └──────────────────────────────────────────┘   │
│                                                  │
│   ↓ Tap verse                                    │
│                                                  │
│   Verse Detail (Main Reading Screen)             │
│   ┌──────────────────────────────────────────┐   │
│   │ Chapter 1, Verse 1          (bar: [⚙])   │   │
│   │                                          │   │
│   │ धृतराष्ट्र उवाच |                          │   │
│   │ धर्मक्षेत्रे कुरुक्षेत्रे समवेता युयुत्सवः |    │   │
│   │ मामकाः पाण्डवाश्चैव किमकुर्वत सञ्जय ||    │   │
│   │                                          │   │
│   │ dhṛtarāṣṭra uvāca ...  (transliteration)│   │
│   │                                          │   │
│   │ [Play] [Romanize] [Save] [Share] [Learn] │   │
│   │ Word by word ⌄                           │   │
│   │ [English] [Hindi]                        │   │
│   │ [Author 1] [Author 2] [Author 3]        │   │
│   │                                          │   │
│   │ "Dhritarashtra said: O Sanjaya, what     │   │
│   │  did my sons and the sons of Pandu do    │   │
│   │  when they assembled..."                 │   │
│   │ Swami Sivananda                          │   │
│   │                                          │   │
│   │ ─────────── Commentary ─────────────     │   │
│   │ [Hindi] [English] [Sanskrit]             │   │
│   │ [Author 1] [Author 2] ...               │   │
│   │ Commentary text... Read more...          │   │
│   │                                          │   │
│   │          [← Prev]  [Next →]              │   │
│   └──────────────────────────────────────────┘   │
│   ← Swipe left/right also navigates verses →     │
│                                                  │
│   Favorites (accessible via ♥ icon)              │
│   ┌──────────────────────────────────────────┐   │
│   │ [Recent] [Chapter Order]                 │   │
│   ├──────────────────────────────────────────┤   │
│   │ Chapter 2, Verse 47              ♥       │   │
│   │ कर्मण्येवाधिकारस्ते...                       │   │
│   │ "You have a right to perform..."         │   │
│   └──────────────────────────────────────────┘   │
│                                                  │
│   Settings Screen                                │
│   ┌──────────────────────────────────────────┐   │
│   │ Theme: [Sattva] [Parchment]              │   │
│   │        [Dusk]   [Lotus]                  │   │
│   │ Font Size: [A ─────●──── A]              │   │
│   │ Default Language: [English] [Hindi]      │   │
│   │ Transliteration: [toggle]                │   │
│   │ About GitaVani >                         │   │
│   └──────────────────────────────────────────┘   │
│                                                  │
│   Help Screen (accessible via ? icon)            │
│   ┌──────────────────────────────────────────┐   │
│   │ How to use GitaVani: 15 items, from      │   │
│   │ Read a Chapter to Chapter Summary        │   │
│   │ (Views/Common/HelpView.swift)            │   │
│   └──────────────────────────────────────────┘   │
│                                                  │
└──────────────────────────────────────────────────┘
```

### 4.1 Navigation Pattern
- **NavigationStack** with programmatic `NavigationPath` for drill-down: Home → Chapter → Verse
- **DragGesture + buttons** for verse-to-verse navigation (works across chapter boundaries)
- **Search** via `.searchable` on home (global, the system's default placement) and chapter detail (chapter-scoped, always shown), debounced 300ms
- **Favorites** accessible via heart icon from Home and chapter detail toolbars
- **Share** via iOS share sheet from verse detail (themed image card)
- **Settings** accessible via gear icon from all screens (Home, chapter detail, verse detail)
- **Help** accessible via ? icon from Home screen
- **About** accessible from Settings screen (credits, license, privacy)
- **Resume reading** banner on Home screen: opens the chapter at the saved verse, or the verse screen on top of it if that's where the reader was (`ChapterPlace`, `lastReadScreen`)
- **Onboarding** shown as full-screen cover on first launch only

---

## 5. SwiftUI View Hierarchy

```
GitaVaniApp.swift                    (App entry point: creates shared services)
│
├── ContentView.swift                (Root view with NavigationStack + onboarding)
│
├── Views/
│   ├── Onboarding/
│   │   └── OnboardingView.swift     (4-page first-launch walkthrough)
│   │
│   ├── Chapters/
│   │   ├── ChapterListView.swift    (Home screen: book cover header + chapter list)
│   │   ├── ChapterRowView.swift     (Single chapter row component)
│   │   ├── ChapterDetailView.swift  (Reading view: summary, translator menu, every verse, player)
│   │   ├── ReadingVerseView.swift   (One verse with its translation, highlight and lit word)
│   │   └── PlayerBarView.swift      (Listen and read along controls)
│   │
│   ├── Verses/
│   │   ├── VerseDetailView.swift    (Main reading screen: swipe + nav buttons)
│   │   ├── ShlokView.swift          (Sanskrit text + transliteration toggle)
│   │   ├── TranslationView.swift    (Language toggle + author picker + text)
│   │   ├── WordByWordView.swift     (Collapsible word-by-word meanings card)
│   │   ├── CommentaryView.swift     (Commentary language/author picker + truncation)
│   │   ├── ShareCardView.swift      (Themed card rendered to image for sharing)
│   │   └── VerseNavigationView.swift (Prev/Next buttons)
│   │
│   ├── Favorites/
│   │   └── FavoritesView.swift      (Saved verses list with sort toggle)
│   │
│   ├── Settings/
│   │   ├── SettingsView.swift       (Main settings screen)
│   │   ├── ThemePickerView.swift    (Visual 2x2 grid theme selector)
│   │   ├── FontSizeView.swift       (Font size slider with preview)
│   │   └── AboutView.swift          (Credits, license, privacy info)
│   │
│   └── Common/
│       ├── ResumeReadingBanner.swift (Shows on Home: tap to resume)
│       ├── HelpView.swift           (Feature guide for older users)
│       └── ShareSheetView.swift     (UIActivityViewController wrapper)
│
├── Models/
│   ├── Language.swift
│   ├── LocalizedText.swift
│   ├── Translation.swift            (includes Commentary)
│   ├── Chapter.swift
│   ├── Verse.swift
│   ├── GitaData.swift               (includes GitaMetadata)
│   └── ChantData.swift              (Word by word: VerseWords, WordLine, WordPart)
│
├── Services/
│   ├── GitaDataService.swift        (Async load + dictionary lookups, word times)
│   ├── ReadingLogic.swift           (The reading view's rules, tested in ios/ReadingLogicTests)
│   ├── ChapterPlayer.swift          (Listen and read along: queue, speed, lock screen, word clock)
│   └── AudioService.swift           (The verse screen's Play and Learn's reciter)
│
├── State/
│   ├── AppSettings.swift            (Font size, language, transliteration, preferred authors, favorites)
│   └── ReadingProgress.swift        (Last read chapter, verse and screen)
│
├── Theme/
│   ├── AppTheme.swift               (Theme definitions: 4 themes with colors)
│   └── ThemeManager.swift           (Theme switching + UINavigationBar appearance)
│
├── Resources/
│   └── gita_data.json               (Bundled dataset, 35.6 MB)
│
└── Assets.xcassets/
    └── AppIcon.appiconset/          (Lotus + book icon, saffron gradient)
```

---

## 6. State Management

### 6.1 Persisted State (survives app restart)

Using `@Observable` classes with `UserDefaults` persistence:

| Key | Type | Default | Purpose |
|-----|------|---------|---------|
| `selectedTheme` | String | "sattva" | Current visual theme |
| `fontSize` | Double | 18.0 on iPhone, 22.0 on iPad | Base font size |
| `defaultLanguage` | String | "english" | Default translation language |
| `showTransliteration` | Bool | true | Transliteration toggle |
| `lastReadChapter` | Int | 0 | Bookmark: last chapter |
| `lastReadVerse` | Int | 0 | Bookmark: last verse |
| `preferredHindiAuthor` | String | "" | Preferred Hindi translator |
| `preferredEnglishAuthor` | String | "" | Preferred English translator |
| `preferredCommentaryLanguage` | String | "" | Preferred commentary language |
| `preferredHindiCommentaryAuthor` | String | "" | Preferred Hindi commentator |
| `preferredEnglishCommentaryAuthor` | String | "" | Preferred English commentator |
| `preferredSanskritCommentaryAuthor` | String | "" | Preferred Sanskrit commentator |
| `favoriteVerseIds` | [String] (JSON) | [] | Saved favorite verse IDs |
| `hasSeenOnboarding` | Bool | false | First-launch onboarding flag |
| `showWordByWord` | Bool | false | Word by word card open or closed |
| `learnProgress` | {String: String} (JSON) | {} | Learn status per verse: "learning" or "learned" (LearnProgress) |
| `learnSeenNotCheckedNote` | Bool | false | The lesson's "Not checked" note has been shown |
| `lastReadScreen` | String | "" | "chapter" or "verse": where Continue Reading returns. Empty (before 1.2) reads as "verse" |
| `playbackSpeed` | Float | 1 | The chapter player's speed, one of 0.25 to 2 |
| `followAlong` | Bool | true | The page follows the verse being recited |

### 6.2 Transient State (in-memory only)

Using `@State`:
- Navigation path (NavigationStack)
- Currently selected language tab (Hindi/English) per verse view
- Currently selected author per verse view
- Currently selected commentary language and author
- Commentary expanded/collapsed state
- Chapter summary expanded/collapsed
- Current verse ID during navigation
- Search text and debounced search text
- Dynamic Type scale factor (from `@ScaledMetric`)

---

## 7. Theming System

### 7.1 Theme Definitions

| Theme | Background | Primary Text | Secondary Text | Accent | Vibe |
|-------|-----------|-------------|---------------|--------|------|
| **Sattva** | White (#FFFFFF) | Dark Gray (#1A1A1A) | Gray (#494949) | Teal (#006F6F) | Clean, modern |
| **Parchment** | Cream (#F5F0E8) | Dark Brown (#3E2C1C) | Brown (#534538) | Amber (#895510) | Classic book |
| **Dusk** | Dark (#1C1C2E) | Light (#E8E4DC) | Light Warm Gray (#CDC4B6) | Gold (#D4A843) | Night reading |
| **Lotus** | Soft Saffron (#FFF5E6) | Deep Red-Brown (#4A1C1C) | Warm Brown (#52402F) | Deep Saffron (#A13E00) | Devotional |

Secondary text and the accent were set on Dec 8, 2026 (#728) for readability: secondary at least 7:1 and the accent at least 4.5:1 on the background, the card and the highlight. In the light themes the highlight bar uses the accent's shade. `AppTheme.swift` and `scripts/check_theme_contrast.py` are the source of truth.

### 7.2 Theme Structure

```swift
struct AppTheme {
    let name: String
    let displayName: String
    let backgroundColor: Color
    let primaryTextColor: Color
    let secondaryTextColor: Color
    let accentColor: Color
    let cardBackgroundColor: Color
    let slippedColor: Color          // Learn's Slipped mark
    let highlightColor: Color        // behind the verse being recited (1.2)
    let highlightBarColor: Color     // margin bar, verse labels, player bar, the lit word's fill (1.2)
}
```

`python3 scripts/check_theme_contrast.py` checks every text and mark pair the reading view uses in all four themes.

### 7.3 Theme Application
- **ThemeManager** is `@Observable`, updates `UINavigationBarAppearance` on theme change
- Navigation bar background and title colors honor the active theme
- Status bar adapts via `preferredColorScheme` (dark for Dusk theme)
- Font size applies globally: chapter list, the reading view, the verse screen

### 7.4 Font Considerations
- Sanskrit (Devanagari): System font. iOS renders Devanagari natively
- English: System font (San Francisco), clean and readable
- Hindi: Same system Devanagari rendering
- Book cover header and app name: Serif design font
- Font size adjustable via settings slider (range: 14-28pt)
- Dynamic Type: `@ScaledMetric` scales custom font size with system accessibility setting

---

## 8. Project Structure

```
GitaVani/
├── CLAUDE.md                    (Development rules & workflow)
├── README.md                    (Project overview)
├── CURRENT_STATE.md             (What's built & status)
├── NOW.md                       (Current priorities)
├── CHANGELOG.md                 (Version history)
├── docs/
│   └── architecture.md          (This file)
├── scripts/
│   ├── fetch_gita_data.py       (API-based data pipeline)
│   └── validate_gita_data.py    (Data validation)
├── data/
│   └── gita_data.json           (Generated, 35.6 MB)
└── ios/
    └── GitaVani/
        ├── GitaVani.xcodeproj
        └── GitaVani/
            ├── GitaVaniApp.swift
            ├── ContentView.swift
            ├── Models/
            ├── Views/
            │   ├── Onboarding/
            │   ├── Chapters/
            │   ├── Verses/
            │   ├── Favorites/
            │   ├── Settings/
            │   └── Common/
            ├── Services/
            ├── State/
            ├── Theme/
            ├── Resources/
            │   └── gita_data.json
            └── Assets.xcassets/
```

---

## 9. Data Pipeline Scripts

### 9.1 fetch_gita_data.py
Fetches from API with 0.3s delay between calls, normalizes author-keyed format into clean arrays, filters "did not comment" placeholders. Uses `AUTHOR_MAP` with 22 author keys.

### 9.2 validate_gita_data.py
8-section validation: structure/schema, chapter metadata, verse continuity, content quality, author coverage, commentary quality, Swift compatibility, data size.

### 9.3 Author Key Mapping

| API Key | Author Name | Available Fields |
|---------|-------------|-----------------|
| `tej` | Swami Tejomayananda | ht |
| `siva` | Swami Sivananda | et, ec |
| `purohit` | Shri Purohit Swami | et |
| `chinmay` | Swami Chinmayananda | hc |
| `san` | Dr. S. Sankaranarayan | et |
| `adi` | Swami Adidevananda | et |
| `gambir` | Swami Gambirananda | et |
| `rams` | Swami Ramsukhdas | ht, hc |
| `raman` | Sri Ramanuja | sc, et |
| `abhinav` | Sri Abhinav Gupta | sc, et |
| `sankar` | Sri Shankaracharya | ht, sc, et |
| `prabhu` | A.C. Bhaktivedanta Swami Prabhupada | et, ec |
| `vallabh` | Sri Vallabhacharya | sc |
| `ms` | Sri Madhusudan Saraswati | sc |
| `srid` | Sri Sridhara Swami | sc |
| `dhan` | Sri Dhanpati | sc |
| `venkat` | Vedantadeshikacharya Venkatanatha | sc |
| `puru` | Sri Purushottamji | sc |
| `neel` | Sri Neelkanth | sc |
| `madhav` | Sri Madhavacharya | sc |
| `anand` | Sri Anandgiri | sc |
| `jaya` | Sri Jayatritha | sc |

---

## 10. Key Technical Decisions

| Decision | Choice | Rationale |
|----------|--------|-----------|
| Data storage | Bundled local JSON (35.6 MB) | Offline-first, instant load, static content |
| Navigation | NavigationStack + NavigationPath | Standard iOS drill-down with programmatic navigation |
| Verse navigation | DragGesture + prev/next buttons | Covers both gesture and tap users, works across chapters |
| State persistence | @Observable + UserDefaults | Simple, reactive, no database needed |
| Theming | Observable ThemeManager + UIKit appearance | Instant app-wide switching including nav bars |
| Minimum iOS | iOS 17+ | @Observable, modern SwiftUI features |
| Architecture | MVVM-lite | Views + Services + Observable state; no heavy frameworks |
| Dependencies | Zero external Swift packages | SwiftUI + Foundation + UIKit only |
| JSON decoding | .convertFromSnakeCase | Automatic snake_case → camelCase mapping |
| Dynamic Type | @ScaledMetric × custom slider | System accessibility setting multiplies custom font size |
| Search | .searchable + debounce | The system's search field (`.searchable`), 300ms debounce via Task.sleep |
| Favorites | JSON-encoded [String] in UserDefaults | Simple, ordered list of verse IDs |
| Share | ImageRenderer + UIActivityViewController | Themed card rendered at 3x as shareable image |
| App icon | AI-generated via Recraft | Lotus + open book, saffron gradient |

---

*This document serves as the single source of truth for GitaVani's architecture. Update as decisions evolve.*
