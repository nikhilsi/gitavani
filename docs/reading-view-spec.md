# Reading View and Listen Along: Spec

**Status:** Live on the App Store as iOS 1.2 (10) since Dec 2, 2026. Submitted for App Review Dec 1 at 12:34 PM PT. Reviewed before the build (docs/reviews/reading-view-spec-review.md) and attacked after it (docs/reviews/reading-view-breaker.md). Background playback (D12) and word follow (D13) were added on Nikhil's ask after the review.  
**Written:** December 1, 2026  
**Release:** iOS 1.2 (build 10). Android later (idea #670).  
**Tasks:** #666 (the reading view), #669 (listen and read along), #688 (word follow). Speed covers #512.

---

## 1. Summary

**The reading view.** Opening a chapter shows the whole chapter top to bottom. Each verse shows its Sanskrit, its Roman letters when they're on, and one translation. You read the Gita like a book. Tap any verse to open the verse screen: audio, Word by word, Learn and commentary.

**Listen and read along.** A player at the bottom of the chapter plays the verses one after another. The verse being recited is highlighted, its words light up one by one, and the page follows it. You can slow it down or speed it up. It keeps playing with the phone locked.

**Getting back.** Continue Reading on the home screen returns you to where you were: the chapter at your verse, or the verse screen if that's where you were.

---

## 2. Why

- A tester, Nov 30, 2026: she wants AmritBani's basic design, the verse and its English shown together. That is enough for her to enjoy the verse while she keeps her focus on the English.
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
| D6 | Replaced by D12. (Was: playback works with the screen on only.) | Dec 1, 2026 |
| D7 | Speeds are AmritBani's seven: 0.25x, 0.5x, 0.75x, 1x, 1.25x, 1.5x, 2x, natural pitch, remembered (#512). | Dec 1, 2026 |
| D8 | No new dependencies. SwiftUI, AVFoundation and UIKit only. | Dec 1, 2026 |
| D9 | The reading view offers only the eight translators whose entries are translations. Sri Shankaracharya, Sri Ramanuja and Sri Abhinav Gupta stay on the verse screen (review S1). | Dec 1, 2026 |
| D10 | Default translators: A.C. Bhaktivedanta Swami Prabhupada in English, Swami Tejomayananda in Hindi, on both screens (review S1). | Dec 1, 2026 |
| D11 | Continue Reading returns to the screen you were on (Nikhil's approved plan). The reviewer's simpler option, always the chapter, was weighed and not taken (review S13). | Dec 1, 2026 |
| D12 | Playback keeps going on the home screen and with the phone locked, with play, pause, next and previous on the lock screen (Nikhil: "I thought it would keep playing"). Leaving the chapter inside the app still stops it. | Dec 1, 2026 |
| D13 | The word being recited lights up inside the highlighted verse, in 1.2 (Nikhil: "Why not both now?"). AmritBani's method (#673 there). No setting to turn it off, unlike AmritBani, to keep it simple. | Dec 1, 2026 |

---

## 4. The Reading View (#666)

### 4.1 What the reader sees, top to bottom

1. The chapter header, as today: title, subtitle, the summary at 3 lines with Read more.
2. The translation menu: "English · A.C. Bhaktivedanta Swami Prabhupada" with a chevron, in the secondary color (4.3).
3. Every verse of the chapter, in order. Each verse shows:
   - "Verse 47" in `highlightBarColor`, semibold, at font size minus 2, with a small chevron after it to show it opens;
   - the Sanskrit (`slok`) at font size plus 2, primary color, line spacing 6, left aligned;
   - the Roman letters (`transliteration`) when `showTransliteration` is on, italic, secondary color, font size minus 2;
   - one translation at font size, primary color, line spacing 4 (4.2);
   - a divider between verses.
4. The player bar at the bottom (section 5).

Text sizes follow `settings.scaledFontSize`, so the slider and Dynamic Type both apply. Content is capped at 720 points wide and centered, for iPad.

Layout: a ScrollView holding a plain VStack (not lazy) with `.scrollTargetLayout()`, and one `.scrollPosition(id:anchor: .top)` binding. The binding is read for the verse at the top, set to restore a place, and set inside `withAnimation` to follow the recitation. The header has its own id, "header". A chapter has at most 78 verses. With the eight translators the longest chapter is about 28,500 characters, so a plain stack is small enough and avoids lazy height estimates (review S8). Step 1 checks the longest chapter (18) for scroll smoothness on Nikhil's iPhone.

### 4.2 Which translation each verse shows

The eight translators the reading view offers:
- English: A.C. Bhaktivedanta Swami Prabhupada, Dr. S. Sankaranarayan, Shri Purohit Swami, Swami Adidevananda, Swami Gambirananda, Swami Sivananda.
- Hindi: Swami Ramsukhdas, Swami Tejomayananda.

The other three (Sri Shankaracharya, Sri Ramanuja, Sri Abhinav Gupta) carry commentary-length text. Median and longest, checked Dec 1: English Shankaracharya 760 and 35,403 characters, Ramanuja 677 and 21,005, Abhinav Gupta 162 and 7,300; Hindi Shankaracharya 474 and 24,287. The six English translators above have medians of 146 to 178.

The rule, as a tested function in ReadingLogic:
1. The language is `settings.defaultLanguage`.
2. The translator is the saved preferred key for that language (`preferredEnglishAuthor`, `preferredHindiAuthor`) when it names one of the eight. Otherwise the default: Prabhupada or Tejomayananda (D10).
3. When the verse doesn't have that translator: the first of the eight, in that language, that the verse has, in alphabetical order. The translation is then followed by a caption naming its author. BG1.47 is the one English case for Prabhupada; it shows "Translation: Dr. S. Sankaranarayan".
4. When the verse has none of the eight in that language: the English one by the same rule, captioned "English: A.C. Bhaktivedanta Swami Prabhupada". This happens for BG12.3 and BG12.18 in Hindi; each has Prabhupada only.
5. A leading verse number that is this verse's own ("2.47", "2.47.", "।।2.47।।") is removed, since "Verse 47" already sits above. A group number such as "1.23. - 1.24." stays, since it tells the reader one text covers both verses.

The verse screen keeps all twelve translators. When the key is empty it now starts on the D10 defaults too, in place of the first name alphabetically (which in Hindi is Sri Shankaracharya).

### 4.3 The translation menu

A SwiftUI `Menu` (no sheet). It has two sections, English and Hindi, each listing its translators from 4.2 with a checkmark on the one in use. Choosing one sets both the language (`settings.defaultLanguage`) and that language's preferred key, in one tap. Picking a Hindi translator switches the app's language to Hindi, which also changes chapter titles and summaries, exactly as Default Language in Settings does today (review S14).

### 4.4 Tapping a verse

Opens the verse screen at that verse. Nothing else on the verse screen changes. Coming back, the reading view scrolls to the verse that was open only if it changed (someone who swiped from 47 to 52 comes back to 52) and only if it's in this chapter. A long press offers "Play from This Verse" (5.2).

### 4.5 Search

- The chapter's search field sits at the top: `.searchable(text:isPresented:placement: .navigationBarDrawer)`. On iOS 26 the default puts it at the bottom, where the player bar goes (App Store screenshot, Nov 10). Step 1 checks it stays at the top on iOS 26.3 and 27.2. If it doesn't, iOS 26 and later use `.searchToolbarBehavior(.minimize)` (review S2).
- When the field opens, the header, the translation menu and the player bar hide, and playback stops (`isPresented`).
- Search looks only at what the reader can see: the Sanskrit, the Roman letters when they're on, and the translation 4.2 shows. Today it matches all twelve translations, so most hits wouldn't show the word (review S7). 2 characters or more, 300 ms debounce, as today.
- After Cancel, the page returns to the verse it was on.
- The home screen's search is unchanged.

### 4.6 Remembering the place

- `ReadingProgress` gains `lastReadScreen`: "chapter" or "verse". Existing installs have no value and are treated as "verse", which is what Continue Reading does today.
- The reading view saves the verse at the top of the screen when the reader scrolls (not when the app scrolls the page), with screen "chapter". While playing, it saves the verse being recited. It saves nothing while the header is at the top or while searching. When the verse screen pops back to it, it saves screen "chapter".
- The verse screen saves as today, with screen "verse".
- Known edge: an interactive swipe back that is cancelled may run the reading view's onAppear while the verse screen stays on top. Continue Reading would then open the chapter at that verse, one tap from the verse screen. Accepted.

---

## 5. Listen and Read Along (#669)

### 5.1 The player bar

It sits at the bottom of the reading view (`safeAreaInset(edge: .bottom)`), on the background color with a divider on top, like the verse screen's Previous and Next bar. Controls and labels are in `highlightBarColor`, which passes 4.5:1 on the background in all four themes (4.77, 4.54, 7.55, 4.86). The accent on the card color would not (review S3).

First line, caption, secondary color: "Verse 47 of 72". Before Play it names the verse Play will start from. While loaded it names the verse playing or paused (review S5).

Second line, one row:

| Control | What it does | VoiceOver |
|---|---|---|
| Speed ("1x") | A `Menu` with a `Picker` of the seven speeds, as in AmritBani | "Speed", value "1 times" |
| Previous | Back to the start of this verse if more than 2 seconds in, else the previous verse. On verse 1 it restarts verse 1 | "Previous verse" |
| Play / Pause | `@ScaledMetric` 48 points, capped at 64 | "Play" or "Pause" |
| Next | The next verse. Disabled on the last verse | "Next verse" |
| Follow | A checkmark circle and "Follow". Icon only at accessibility text sizes | "Follow along", value "On" or "Off" |

In a compact height (iPhone landscape), "Verse 47 of 72" moves into the row, so the bar stays one row.

### 5.2 Where Play starts, and the edges

- If this chapter is loaded and paused, Play resumes where it paused.
- Otherwise Play starts at the verse "Verse N of M" names: the verse at the top of the screen, or verse 1 when the header is at the top.
- Long press on a verse, or the VoiceOver action, gives "Play from This Verse".
- Previous and Next work before the first Play and while paused. They move the place, keep it paused, move the highlight and follow it.
- After the last verse ends: the highlight clears, the player unloads and the place goes back to verse 1. Play then starts at verse 1 and the page follows it there.
- The 2-second rule reads `currentTime()` when Previous is tapped. There is no periodic time observer, so nothing redraws ten times a second (review S11).

### 5.3 The highlight

The verse being recited, or paused, gets the theme's highlight behind it and a 4-point bar in the margin, as in AmritBani (the bar means the highlight doesn't rely on color alone). On the highlight, its "Verse 47" label turns primary. It gets the selected trait for VoiceOver. Each verse view receives a plain `isCurrent` value, never the player.

New theme colors in `AppTheme`: `highlightColor` and `highlightBarColor`. The bar colors are AmritBani's. The highlight is AmritBani's in Sattva and a lighter mix toward the background in the other three. On AmritBani's highlights the Roman letters (secondary color) fall below 4.5:1 in Parchment (4.25), Dusk (4.22) and Lotus (4.49). WCAG 2.x formula, checked Dec 1 and again by the reviewer.

| Theme | Highlight | Bar | Primary on highlight | Secondary on highlight | Bar on background |
|---|---|---|---|---|---|
| Sattva | (0.851, 0.941, 0.937) #D9F0EF | (0.0, 0.502, 0.502) | 14.63 | 4.83 | 4.77 |
| Parchment | (0.963, 0.908, 0.814) #F6E8D0 | (0.62, 0.37, 0.05) | 10.93 | 4.54 | 4.54 |
| Dusk | (0.198, 0.178, 0.28) #322D47 | (0.831, 0.659, 0.263) | 10.28 | 4.63 | 7.55 |
| Lotus | (0.989, 0.862, 0.711) #FCDCB5 | (0.74, 0.27, 0.0) | 10.88 | 4.59 | 4.86 |

The margin bar against the highlight is 4.01, 4.25, 5.88 and 4.00, above the 3:1 for marks. `scripts/check_theme_contrast.py` comes over from AmritBani with these pairs, so later theme changes get checked.

Dec 8, 2026 (#728): the bar and the secondary text were changed after 1.2 for readability. The bar now uses the accent's shade in the light themes, at least 5:1 on the background, and secondary text is at least 7:1. The table above shows the 1.2 values. Current ones are in `AppTheme.swift` and `scripts/check_theme_contrast.py`.

### 5.4 Follow

- Stored in `@AppStorage("followAlong")`, default on, as in AmritBani.
- When the verse being recited changes and Follow is on, the page puts that verse at the top (anchor `.top`, since a verse can be taller than half the screen). It animates over 0.35 s, and jumps instead when Reduce Motion is on.
- Scrolling by hand doesn't turn Follow off. The next verse scrolls back, as in AmritBani. Follow off stops that.

### 5.5 Speed

- Saved in UserDefaults "playbackSpeed". A saved value not in the list falls back to 1x.
- The speed sets the player's `defaultRate` (iOS 16), and `rate` while playing. Since iOS 16, `play()` starts at `defaultRate` (AVPlayer.h), so a pause doesn't lose the speed.
- Pitch stays natural: `.timeDomain` is the playback default for apps linked on iOS 15 or later (AVAudioProcessingSettings.h). Items set it anyway, as AmritBani does, so the intent is written down.
- Speed applies to the chapter player only. The verse screen's Play button stays at 1x, and Learn is unchanged.

### 5.6 How it plays

- One `ChapterPlayer` (@Observable), owned by GitaVaniApp next to AudioService and handed down, with `load(chapter:)` and `unload()`. Its init does no audio work (review S10).
- The verses are a plain Swift array with an index. An `AVQueuePlayer` holds only the current verse and the next one, always as freshly made items (AmritBani's pattern).
- At each verse's end (`didPlayToEndTimeNotification` on our own item), the index moves on and the verse after next is queued.
- At the chapter's end: pause the player first, because AVQueuePlayer keeps its rate when the queue empties (AmritBani re-review finding 1). Then 5.2's end rule.
- Files are the bundled `Resources/audio/BG<c>.<v>.mp3`, 701 of 701 present. Chapters run 5.5 to 19.1 minutes, verses 11.2 to 51.5 seconds.
- Observers use `queue: .main` with `MainActor.assumeIsolated`, as AmritBani does, since the app's default isolation is MainActor.

### 5.7 Screen, calls, headphones, background, other apps

- **Screen awake.** `UIApplication.shared.isIdleTimerDisabled` is true while the chapter plays and false on pause, stop and unload. Only one reading view can exist at a time, so AmritBani's token helper isn't needed (review S9).
- **Calls and Siri.** When an interruption begins: note whether it was playing, mark it paused. When it ends, resume only with `.shouldResume` and only if it was playing (AmritBani player-review 3).
- **Headphones out** (`.oldDeviceUnavailable`): pause.
- **Background (D12).** The audio background mode, in ios/GitaVani/GitaVani-Info.plist (Xcode's generated Info.plist can't express it). The chapter keeps playing with the phone locked or another app in front. The lock screen and Control Center get play, pause, and next and previous verse (MPRemoteCommandCenter), with "Chapter 2, Verse 47", the verse's length and place, and the app icon (MPNowPlayingInfoCenter). Unloading clears them.
- **Other apps' audio.** Today AudioService activates the audio session at launch, so just opening GitaVani stops someone's music or podcast. From 1.2 the session is activated when something plays (chapter player, verse Play, Learn) and deactivated with `.notifyOthersOnDeactivation` when it stops, so their audio can resume (review S12).
- **The verse screen's Play** gets the same pause on interruption and headphones out, so its button never says Pause over silence (reviewer's note outside the spec). It's a few lines in AudioService.

### 5.8 What stops it

- Leaving the chapter screen in any direction: back to home, or opening a verse, Settings or Favorites. The player unloads. Coming back, Play starts from the verse at the top of the screen.
- Opening the search field.
- The verse screen's own Play can't overlap with it, since the chapter player has already stopped.

### 5.9 The word being recited (#688, D13)

- **Data.** data/word_times.json, from scripts/build_word_timings.py: for each verse line of chant_data.json, the start of each of its Devanagari words, or null. Apple's recognizer (hi-IN, with word times) hears each recording once. Its words are matched to the line's words inside Learn's line span, by AmritBani's rules: at least half the words heard, heard words in order, the rest spaced by length. Word 1 starts where it was heard when that's later than the line's start, else with the line (breaker C7). 1,447 of the 1,509 lines of two or more words (95.9%) have word times, and the 63 one-word lines get the line's start. In the timed lines, 85.6% of the words were placed where they were heard (an earlier "95%" was wrong: breaker C11). Null lines light as a whole verse, as before. Nothing lights after a line's end plus 0.75 s, so the chapter's closing words don't keep the last word lit (breaker C6).
- **App.** ChapterPlayer reads its own verse's clock ten times a second and publishes the word only when it changes (`litWord`). Only the highlighted verse reads it, so a new word redraws one verse.
- **Drawing.** The word is drawn in the page's color on the bar color (4.54:1 or more in every theme). It lights in the Sanskrit, and in the Roman letters where their words line up one for one with the Sanskrit's: all 6,304 timed words light in the Sanskrit, and 5,580 in the Roman letters (ReadingLogicTests).

---

## 6. Getting Back Fast

- One navigation value, `ChapterPlace(chapter: Int, verse: Int?)`, opens the reading view. It replaces today's `Int` chapter destination. A chapter row passes no verse and opens at the top, with the summary. Continue Reading passes the saved verse.
- Continue Reading reads `lastReadScreen`:
  - "chapter": opens the chapter scrolled to the saved verse.
  - "verse": opens the chapter at that verse with the verse screen on top, so Back lands in the chapter at that verse.
- Search results and Favorites open the verse screen as today.

---

## 7. Words People Read

### 7.1 Help

Nikhil approved the first drafts on Dec 1. The review (S15) found problems in them, so the revised wording goes back to him at step 3 before it's built.

New entries, revised:

- **Read a Chapter.** "Open a chapter to read it top to bottom, each verse with one translation. Tap the translator's name at the top to choose another. Tap a verse for its word meanings, commentary and Learn (iOS 27)."
- **Listen and Read Along.** "Tap Play at the bottom of a chapter to hear it from the verse named above Play. The page follows the verse being recited and highlights each word. Tap the speed to change it. Playback keeps going when you lock the phone and stops when you leave the chapter." (Updated for D12 and D13.)

Changed entries:

- "reading screen" becomes "verse screen" in Navigate Verses, Switch Language, Transliteration, Word by Word and Share Verses.
- **Share Verses** also drops "beautiful": "Tap the share icon on the verse screen to share a verse as a themed image card. The card includes the Sanskrit text, transliteration, and translation."
- **Chapter Summary.** "Tap Read more at the top of a chapter to see the whole summary. Tap Show less to fold it again." Today it says "tap 'Show Summary'", but the button says "Read more...".
- **Resume Reading.** "GitaVani remembers where you left off. Tap Continue Reading on the home screen to go back there. It opens the screen you were on: the chapter or the verse."
- **Search Verses.** "Search from the home screen to find any verse by its Sanskrit, Roman letters or translation. Search inside a chapter to look in that chapter only." This drops an em dash.

### 7.2 Other text

- Labels: "English · <translator>", "Hindi · <translator>", "Translation: <author>", "English: <author>", "Verse 47 of 72", "Follow", "Speed", "Play from This Verse", and the VoiceOver labels in 5.1.
- Em dashes in app text the user reads, replaced (writing-rules 19):
  - ResumeReadingBanner: the dash before "Verse 47" becomes a middle dot ("Chapter 2: गीता का सार · Verse 47").
  - TranslationView and CommentaryView attribution lines: the dash before the author's name goes ("Swami Sivananda").
  - Shared text and the share card: the same for the author, and "Bhagavad Gita, Chapter 2, Verse 47" takes a comma.
  - OnboardingView's first page: the dash goes from "Read all 701 verses across 18 chapters in Sanskrit, Hindi, and English." (found while building).
  These go to Nikhil with 7.1.

### 7.3 Store and TestFlight text

The 1.2 "What to Test" and App Store "What's New" are drafted in chat for Nikhil's OK at the release step.

---

## 8. iOS Parts

| File | Change |
|---|---|
| Views/Chapters/ChapterDetailView.swift | Rebuilt as the reading view: ScrollView, VStack, one `scrollPosition(id:anchor:)` binding, the translation menu, the player bar inset, search |
| Views/Chapters/ReadingVerseView.swift (new) | One verse, given `isCurrent` |
| Views/Chapters/PlayerBarView.swift (new) | The bar in 5.1 |
| Services/ChapterPlayer.swift (new) | AVQueuePlayer, queue of two, speed, interruptions, route change, idle timer, session |
| Services/ReadingLogic.swift (new) | Pure functions on plain values, tested: the eight translators, the default and fallback rule, the number prefix, chapter search over shown text, where Play starts, Previous, the end rule, the speed list and labels, the Continue target |
| Services/AudioService.swift | Session activated on play and deactivated on stop; pause on interruption, headphones out and background |
| State/ReadingProgress.swift | `lastReadScreen` |
| Theme/AppTheme.swift | `highlightColor`, `highlightBarColor` |
| Views/Verses/TranslationView.swift | D10 defaults when the key is empty; attribution without the em dash |
| Views/Verses/CommentaryView.swift, ShareCardView.swift, VerseDetailView.swift | Em dashes in 7.2 |
| Views/Common/ResumeReadingBanner.swift | Em dash in 7.2 |
| Views/Chapters/ChapterListView.swift | Chapter rows and Continue Reading use `ChapterPlace` (6) |
| ContentView.swift | `ChapterPlace` destination; debug aids `-GVOpenChapter 2.47` and `-GVPlay` |
| GitaVaniApp.swift | Owns the ChapterPlayer; pauses players on background |
| Views/Verses/VerseListRowView.swift | Deleted. Only ChapterDetailView used it (checked by the reviewer) |
| Views/Common/HelpView.swift | 7.1 |
| ios/ReadingLogicTests (new) | Swift package with ReadingLogic.swift linked in, like ChantScorerTests. Tests decode gita_data.json with their own small Decodable via #filePath, as ScorerFixtureTests does |
| scripts/check_theme_contrast.py (new) | AmritBani's contrast check, with the pairs in 5.1 and 5.3 |

`ReadingLogic` is `nonisolated` and takes plain values (author, language, text), since the app's models default to MainActor.

---

## 9. Accessibility

- Each verse is one VoiceOver element. It reads "Verse 47", then the translation, then the Sanskrit. The Roman letters are left out, since an English voice garbles them. Hint: "Opens the verse." Action: "Play from This Verse."
- The verse being recited has the selected trait, plus the margin bar.
- Follow scrolling honors Reduce Motion.
- The player bar has no fixed widths. Follow becomes an icon at accessibility sizes. The Play button grows with text size up to 64 points.
- Every control in 5.1 is at least 44 points.

---

## 10. Testing

- `swift test` in ios/ReadingLogicTests: every rule in ReadingLogic, against the real data where it matters: BG12.3 in Hindi, BG1.47 in English, a saved key naming Sri Ramanuja, an empty key in each language, the number prefix on every translator, the group prefix, and chapter search.
- `python3 scripts/check_theme_contrast.py` passes.
- Simulator, iOS 27.2 and 26.3, on iPhone 17 Pro Max, iPhone 17e or SE, iPhone Duo and iPad Pro 13:
  - all four themes, at font sizes 14 and 28 and the largest Dynamic Type size;
  - iPhone landscape, and rotating mid-chapter;
  - a Dynamic Type change from Control Center while playing;
  - Reduce Motion, and the VoiceOver labels;
  - Hindi with an empty key;
  - the verse screen swiped into the next chapter, then Back;
  - Continue Reading on a fresh install and with an old install's progress.
- Audio by ear on Nikhil's iPhone 15 Pro (iOS 27):
  - back-to-back verses, and each speed;
  - a call or Siri, headphones out, AirPods taken out;
  - locking the phone;
  - the end of a short chapter (chapter 12, 20 verses);
  - music from another app before opening GitaVani: it keeps playing until Play.
- No iOS 17 or 18 simulator runtime is installed. The minimum stays iOS 17. Every API used must be marked available in iOS 17 in the SDK. `scrollPosition(id:anchor:)`, `scrollTargetLayout()`, `searchable(text:isPresented:placement:)` and `defaultRate` are.

---

## 11. Build Steps

1. **Reading view** (#666). Done means:
   - chapter screens render as in 4.1 in all four themes;
   - the rules in 4.2 pass their tests, and the menu works;
   - search stays at the top;
   - tapping a verse and coming back lands on the right verse;
   - Continue Reading follows 6;
   - simulator screenshots of each are taken.
2. **Listen and read along** (#669). Done means:
   - the bar and every control in 5.1 work in the simulator;
   - highlight, Follow, speed, the end of a chapter, search and leaving the screen behave as in 5;
   - the phone checks in section 10 pass by ear on Nikhil's iPhone.
3. **Words and docs.** Help and 7.2 after Nikhil's OK. Version 1.2 (9). CHANGELOG, CURRENT_STATE, NOW, README and architecture.md updated (architecture.md 423 still lists VerseListRowView).
4. **Breaker pass.** A separate agent attacks the built change, the docs included. Every finding is fixed or answered in docs/reviews/.
5. **Nikhil's phone check**, then TestFlight on his go: internal group, beta review, the public link.

---

## 12. What the Build Found

- A scroll view ignores a starting `scrollPosition`. Continue Reading sets it once the view is laid out.
- The binding goes nil when the layout changes under it (search opening, the header coming back), and it keeps naming the old verse after a text size change. The view keeps the last named place and puts it back (breaker B2, B3).
- `onAppear` runs again when a tapped verse pops, but not when two screens were pushed at once. Continue Reading to a verse now pushes the chapter, which opens the verse itself (breaker B1).
- `.navigationBarDrawer(displayMode: .always)` keeps the search field at the top on iOS 26.3 and 27.2.
- Verses play back to back and the lock screen shows the verse, checked on Nikhil's iPhone 15 Pro (iOS 27.2.1). A call and AirPods out pause it.

---

## 13. Out of Scope

- Playing on after leaving the chapter inside the app (D12).
- A setting to turn word follow off (D13).
- Speed on the verse screen's Play button and in Learn.
- Showing a grouped translation once instead of under each verse it covers (review S19).
- Android (idea #670).
