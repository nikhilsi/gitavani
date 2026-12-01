# Reading View and Listen Along: Spec

**Status:** Draft for the independent review. Nikhil approved the short plan in chat on Dec 1, 2026.  
**Written:** December 1, 2026  
**Release:** iOS 1.2 (build 9). Android later (idea #670).  
**Tasks:** #666 (the reading view), #669 (listen and read along). Speed covers #512.

---

## 1. Summary

**The reading view.** Opening a chapter shows the whole chapter top to bottom. Each verse shows its Sanskrit, its Roman letters when they're on, and one translation. You read the Gita like a book. Tap any verse to open today's verse screen: audio, Word by word, Learn and commentary.

**Listen and read along.** A player at the bottom of the chapter plays the verses one after another. The verse being recited is highlighted and the page follows it. You can slow it down or speed it up.

**Getting back.** Continue Reading on the home screen returns you to where you were: the chapter at your verse, or the verse screen if that's where you were.

---

## 2. Why

- Shilpa, a tester, Nov 30, 2026: she wants AmritBani's basic design, the verse and its English shown together. "That is enough for her to enjoy the verse while she keeps her focus on the English."
- Today a chapter lists each verse by its first Sanskrit line only. The English is one tap away per verse, below the buttons, Word by word and the language and translator choices.
- Nikhil, Dec 1: "reduce complexity and the goal needs to be to get user to their desired content and mode as fast as possible."
- Read-along was on the original roadmap (architecture.md 1.4, V3).

---

## 3. Decisions

| # | Decision | Date |
|---|----------|------|
| D1 | The chapter screen becomes the reading view (Nikhil chose screen 4 of the Dec 1 comparison). | Dec 1, 2026 |
| D2 | No switch between two designs. The reading view and the verse screen are the two modes, one tap apart. | Dec 1, 2026 |
| D3 | Build both the reading view and listen along for 1.2 (Nikhil: "build both"). | Dec 1, 2026 |
| D4 | iOS only for now. Android lags (Nikhil: "Android will probably lag behind in many new features. thats ok."). | Dec 1, 2026 |
| D5 | Testers get 1.2 through a public TestFlight link, as AmritBani did. Upload, beta review and the link wait for Nikhil's go. | Dec 1, 2026 |
| D6 | Playback works with the screen on only. Locked-phone playback and lock-screen controls are not in 1.2. | Dec 1, 2026 |
| D7 | Speeds are AmritBani's seven: 0.25x, 0.5x, 0.75x, 1x, 1.25x, 1.5x, 2x, natural pitch, remembered (#512). | Dec 1, 2026 |
| D8 | No new dependencies. SwiftUI, AVFoundation and UIKit only. | Dec 1, 2026 |

---

## 4. The Reading View (#666)

### 4.1 What the reader sees, top to bottom

1. The chapter header, as today: title, subtitle, the summary at 3 lines with Read more.
2. One translation line: "English · A.C. Bhaktivedanta Swami Prabhupada", in the secondary color, with a chevron. Tapping it opens the translation chooser (4.3).
3. Every verse of the chapter, in order. Each verse shows:
   - "Verse 47" in the accent color, semibold, at font size minus 2 (as today's list rows);
   - the Sanskrit (`slok`) at font size plus 2, primary color, line spacing 6, left aligned;
   - the Roman letters (`transliteration`) when `showTransliteration` is on, italic, secondary color, font size minus 2;
   - one translation at font size, primary color, line spacing 4 (4.2);
   - a divider between verses.
4. The player bar at the bottom (section 5).

Text sizes follow `settings.scaledFontSize`, so the slider and Dynamic Type both apply. Content is capped at 720 points wide and centered, for iPad. The layout copies AmritBani's reader: a ScrollView with a LazyVStack.

### 4.2 Which translation each verse shows

- The language is `settings.defaultLanguage` ("english" or "hindi").
- The translator is `preferredEnglishAuthor` or `preferredHindiAuthor`, the same keys the verse screen saves when someone taps a translator there.
- When the key is empty: the first author of that language in alphabetical order. That is the verse screen's rule today (TranslationView `pickPreferredAuthor`). In English that is A.C. Bhaktivedanta Swami Prabhupada.
- When a verse doesn't have the chosen translator: it shows the first author that verse has, in alphabetical order, and names the author under that translation ("Translation: Swami Sivananda"), so the header never misattributes it. Coverage, checked Dec 1: Prabhupada has 700 of 701 verses, Sri Shankaracharya 638 in English, Sri Abhinav Gupta 625.
- When a verse has no translation in the chosen language: it shows the English one, named the same way ("English: Swami Sivananda"). This happens for BG12.3 and BG12.18, which have no Hindi.
- Every verse has at least one English translation (checked Dec 1).

### 4.3 The translation chooser

A sheet, medium height, titled "Translation":

- Language: English or Hindi, a segmented control bound to `settings.defaultLanguage`. This is the same setting as Default Language in Settings. Changing it also changes chapter titles, as it does today.
- Translator: the authors of that language, alphabetical, with a checkmark on the one in use. Tapping one saves it to the preferred key for that language.
- Done closes it.

### 4.4 Tapping a verse

Opens today's verse screen at that verse. Nothing on the verse screen changes. Coming back to the chapter, the reading view scrolls to the verse that was open, if it's in this chapter. Someone who swiped from 47 to 52 on the verse screen comes back to 52.

### 4.5 Search

Search stays where it is today (`.searchable`, 300 ms debounce, 2 characters or more). Results use the same verse layout. While searching, the header, the translation line and the player bar are hidden, and playback stops.

### 4.6 Remembering the place

- `ReadingProgress` gains `lastReadScreen`: "chapter" or "verse". Existing installs have no value. They are treated as "verse", which is what Continue Reading does today.
- The reading view saves the verse at the top of the screen as the reader scrolls, with screen "chapter". While playing it saves the verse being recited. It saves nothing while the summary is at the top or while searching.
- The verse screen saves as today, with screen "verse".

---

## 5. Listen and Read Along (#669)

### 5.1 The player bar

It sits at the bottom of the reading view (`safeAreaInset(edge: .bottom)`), on the card background, which runs into the bottom safe area. One row, all in the accent color:

| Control | What it does | VoiceOver label |
|---|---|---|
| Speed ("1x") | A menu of the seven speeds, with a checkmark on the one in use | "Speed", value "1x" |
| Previous | Back to the start of this verse if more than 2 seconds in, else the previous verse | "Previous verse" |
| Play / Pause | Large, `@ScaledMetric` 48 points, capped at 64 | "Play" or "Pause" |
| Next | The next verse. Disabled on the last verse | "Next verse" |
| Follow | A checkmark circle and "Follow". Icon only at accessibility text sizes | "Follow along", value "On" or "Off" |

Above the row, only while the chapter is loaded: "Verse 47 of 72" in caption, secondary color.

The speed menu is built from plain buttons, not a Picker. AmritBani's phone test round 1 suspected that a Picker in a bar rebuilt on every tick loses its choice.

### 5.2 Where Play starts

- If this chapter is paused, Play resumes where it paused.
- Otherwise Play starts at the verse at the top of the screen, or at verse 1 when the header is at the top.
- Previous and Next work while paused too. They move the place and keep it paused.
- VoiceOver users get a "Play from this verse" action on each verse.

### 5.3 The highlight

The verse being recited gets the theme's highlight behind it and a 4-point bar in the margin, as in AmritBani (the bar means the highlight doesn't rely on color alone). Its "Verse 47" label turns the bar color. It gets the selected trait for VoiceOver.

New theme colors in `AppTheme`: `highlightColor` and `highlightBarColor`. The bar colors are AmritBani's. The highlight is AmritBani's in Sattva and a lighter mix toward the background in the other three. On AmritBani's highlights the Roman letters (secondary color) fall below 4.5:1 in Parchment (4.25), Dusk (4.22) and Lotus (4.49), checked Dec 1 with the WCAG formula.

| Theme | Highlight | Bar | Primary on highlight | Secondary on highlight | Bar on highlight |
|---|---|---|---|---|---|
| Sattva | (0.851, 0.941, 0.937) #D9F0EF | (0.0, 0.502, 0.502) | 14.63 | 4.83 | 4.01 |
| Parchment | (0.963, 0.908, 0.814) #F6E8D0 | (0.62, 0.37, 0.05) | 10.93 | 4.54 | 4.25 |
| Dusk | (0.198, 0.178, 0.28) #322D47 | (0.831, 0.659, 0.263) | 10.28 | 4.63 | 5.88 |
| Lotus | (0.989, 0.862, 0.711) #FCDCB5 | (0.74, 0.27, 0.0) | 10.88 | 4.59 | 4.00 |

The verse label in the bar color is large text (semibold, 16 points at the default size), so 3:1 applies. All four pass.

### 5.4 Follow

- Stored in `@AppStorage("followAlong")`, default on, as in AmritBani.
- When the verse being recited changes and Follow is on, the page scrolls that verse to the top (anchor `.top`, since a verse can be taller than half the screen). It animates over 0.35 s, and jumps instead when Reduce Motion is on.
- Scrolling by hand doesn't turn Follow off. The next verse scrolls back, as in AmritBani. Follow off stops that.

### 5.5 Speed

- `AVQueuePlayer`, with `audioTimePitchAlgorithm = .timeDomain` on every item, so the pitch stays natural from 0.25x to 2x (AmritBani spec 3.5; checked on the phone there).
- The speed sets `defaultRate`, and `rate` while playing. `play()` sets `defaultRate` again first, because `play()` alone starts at 1x.
- Saved in UserDefaults "playbackSpeed". A saved value not in the list falls back to 1x.
- Speed applies to the chapter player only. The verse screen's Play button stays at 1x, and Learn is unchanged.

### 5.6 How it plays

- A new `ChapterPlayer` (@Observable), one per reading view. The verses are a plain Swift array with an index. The queue player holds only the current verse and the next one (AmritBani's pattern).
- At each verse's end (`didPlayToEndTimeNotification`), the index moves on and the verse after next is queued.
- At the chapter's end: pause the player (AVQueuePlayer keeps its rate when the queue empties: AmritBani re-review finding 1), clear the highlight, and leave the place at the last verse.
- Files are the bundled `Resources/audio/BG<c>.<v>.mp3`, 701 of 701 present. Chapters run 5.5 to 19.1 minutes.

### 5.7 Screen, calls, headphones, background

- **Screen awake.** `isIdleTimerDisabled` only while this chapter plays, through AmritBani's token pattern (`ScreenAwake`), so a paused reader can sleep.
- **Calls and Siri.** When an interruption begins: note whether it was playing, mark it paused. When it ends, resume only with `.shouldResume` and only if it was playing (AmritBani player-review 3).
- **Headphones out** (`.oldDeviceUnavailable`): pause.
- **Background.** GitaVani has no background audio mode, so iOS stops the sound when the app leaves the screen. The player pauses on `scenePhase == .background`, so the Play button never says Pause over silence. `.inactive` (Control Center, a call banner) doesn't pause it.
- **Audio session.** The app's `.playback` category, set by AudioService today. Learn's switch to `.playAndRecord` and back is unchanged.

### 5.8 What stops it

- Leaving the chapter screen in any direction: back to home, or opening a verse, Settings or Favorites. The player unloads. Coming back, Play starts from the verse at the top of the screen.
- Starting a search.
- The verse screen's own Play button can't overlap with it, since the chapter player has already stopped.

---

## 6. Getting Back Fast

- Continue Reading on the home screen reads `lastReadScreen`:
  - "chapter": opens the chapter scrolled to the saved verse.
  - "verse": opens the chapter at that verse with the verse screen on top, so Back lands in the chapter at that verse.
- Opening a chapter from the list starts at its top, with the summary.
- Search results and Favorites open the verse screen as today.
- A new navigation value, `ChapterPlace(chapter: Int, verse: Int)`, sits next to today's `Int` (chapter) and `String` (verse id and named screens) destinations.

---

## 7. Words People Read

### 7.1 Help (drafts for Nikhil's OK, writing-rules 28)

New entries:

- **Read a Chapter.** "Open a chapter to read it top to bottom. Each verse shows the Sanskrit, the Roman letters and one translation. Tap the translator's name at the top to choose another. Tap a verse for its word meanings, commentary and Learn."
- **Listen and Read Along.** "Tap Play at the bottom of a chapter. The verses play one after another, from the verse at the top of your screen. The verse being recited is highlighted and the page follows it. Tap 1x to change the speed."

Changed entries:

- "reading screen" becomes "verse screen" in Navigate Verses, Switch Language, Transliteration, Word by Word and Share Verses, since the chapter is now where you read.
- **Chapter Summary.** "At the top of a chapter, tap Read more to see the whole summary." Today it says "tap 'Show Summary'", but the button says "Read more...".
- **Resume Reading.** "GitaVani remembers where you left off. Tap Continue Reading on the home screen to go back to that verse, in the chapter or on its own screen."
- **Search Verses.** Drop the em dash and "from its verse list": "Search from the home screen to find any verse by its Sanskrit, Roman letters or translation. Search inside a chapter to look in that chapter only."

### 7.2 Labels

"English · <translator>", "Translation", "Language", "Translator", "Done", "Translation: <author>", "English: <author>", "Verse 47 of 72", "Follow", "Speed", and the VoiceOver labels in 5.1.

### 7.3 Store and TestFlight text

The 1.2 "What to Test" and App Store "What's New" are drafted in chat for Nikhil's OK at the release step.

---

## 8. iOS Parts

| File | Change |
|---|---|
| Views/Chapters/ChapterDetailView.swift | Rebuilt as the reading view: ScrollViewReader, ScrollView, LazyVStack, `scrollPosition(id:)` for the top verse, the player bar inset |
| Views/Chapters/ReadingVerseView.swift (new) | One verse in the reading view, with its highlight |
| Views/Chapters/TranslationChooserView.swift (new) | The sheet in 4.3 |
| Views/Chapters/PlayerBarView.swift (new) | The bar in 5.1 |
| Services/ChapterPlayer.swift (new) | AVQueuePlayer, queue of two, speed, interruptions, route change |
| Services/ReadingLogic.swift (new) | Pure functions, tested: translation choice and fallback, alphabetical authors, where Play starts, the Previous rule, the speed list and its labels, the Continue target |
| Views/Common/ScreenAwake.swift (new) | AmritBani's token helper |
| State/ReadingProgress.swift | `lastReadScreen` |
| Theme/AppTheme.swift | `highlightColor`, `highlightBarColor` |
| Views/Chapters/ChapterListView.swift | Continue Reading uses 6 |
| ContentView.swift | `ChapterPlace` destination; debug aids `-GVOpenChapter 2.47` and `-GVPlay` |
| Views/Verses/VerseListRowView.swift | Deleted if nothing else uses it (today only ChapterDetailView does) |
| Views/Common/HelpView.swift | 7.1 |
| ios/ReadingLogicTests (new) | Swift package with ReadingLogic.swift linked in, like ChantScorerTests |

`ReadingLogic` is `nonisolated`, like ChantScorer, since the app's default actor isolation is MainActor.

---

## 9. Accessibility

- Each verse is one VoiceOver element: "Verse 47", then the Sanskrit, the Roman letters and the translation. Hint: "Opens the verse." Action: "Play from this verse."
- The verse being recited has the selected trait, plus the margin bar.
- Follow scrolling honors Reduce Motion.
- The player bar has no fixed widths. Follow becomes an icon at accessibility sizes. The Play button grows with text size up to 64 points.
- Every control in 5.1 is at least 44 points.

---

## 10. Testing

- `swift test` in ios/ReadingLogicTests: every rule in ReadingLogic, including the three fallback cases in 4.2 against the real data (BG12.3 in Hindi, a verse without Prabhupada, a verse without Shankaracharya).
- Simulator, iOS 27.2 and 26.3, iPhone 17 Pro Max, iPhone Duo and iPad Pro 13: all four themes, font sizes 14 and 28, the largest Dynamic Type size, Reduce Motion, VoiceOver labels.
- Audio by ear on Nikhil's iPhone 15 Pro (connected, iOS 27): back-to-back verses, each speed, a call or Siri, headphones out, locking the phone, the end of a short chapter (12, 20 verses).
- No iOS 17 or 18 simulator runtime is installed. The minimum stays iOS 17. Every API used must be marked available in iOS 17 in the SDK. `scrollPosition(id:anchor:)` and `scrollTargetLayout()` are (checked in the iOS 27.2 SDK's SwiftUI interface).

---

## 11. Build Steps

1. **Reading view** (#666). Done means: chapter screens render as in 4.1 in all four themes. The translation rules in 4.2 pass their tests. The chooser works. Tapping a verse and coming back lands on the right verse. Continue Reading follows 6. Simulator screenshots of each are taken.
2. **Listen and read along** (#669). Done means: the bar and every control in 5.1 work in the simulator. Highlight, Follow, speed, the end of a chapter, search and leaving the screen behave as in 5. The phone checks in section 10 pass by ear on Nikhil's iPhone.
3. **Words and docs.** Help after Nikhil's OK. Version 1.2 (9). CHANGELOG, CURRENT_STATE, NOW, README and architecture.md updated.
4. **Breaker pass.** A separate agent attacks the built change, the docs included. Every finding fixed or answered in docs/reviews/.
5. **Nikhil's phone check**, then TestFlight on his go: internal group, beta review, the public link.

---

## 12. Not Verified Yet

Each gets checked in step 1 or 2. The spec changes if one fails.

- What `scrollPosition(id:)` reports with a header and rows of different heights, and whether setting it on open lands on the right verse in a lazy stack.
- Whether the reading view's `onAppear` runs again when the verse screen pops (for 4.4).
- Where `.searchable` sits on iOS 26 and 27 next to a bottom bar. On iOS 26 the chapter screen's search field floats at the bottom (App Store screenshot, Nov 10). It may need to collapse into a button there.
- The gap between verses with a two-item AVQueuePlayer, by ear.
- What AVQueuePlayer reports after iOS suspends an app with no background mode.

---

## 13. Out of Scope

- Playback with the phone locked, lock-screen controls, Control Center (D6).
- Lighting each line of a verse. Learn's line timings exist (1,549 of 1,572 lines pass) but verse-level is enough here.
- Speed on the verse screen's Play button and in Learn.
- Android (idea #670).
