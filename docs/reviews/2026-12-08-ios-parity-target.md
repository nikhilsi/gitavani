# GitaVani iOS: Parity Target for the Android Rewrite

**Source:** `main` at 759d610 (Dec 8, 2026). This includes the unreleased Dec 8 fixes (beed097 readability, 8e9b85f search keyboard). Marketing version 1.2, build 10 (`ios/GitaVani/GitaVani.xcodeproj/project.pbxproj:328,346`). Minimum iOS 17.0 (pbxproj:255), iPhone and iPad (`TARGETED_DEVICE_FAMILY = "1,2"`, pbxproj:355).

**Method:** all 46 Swift files under `ios/GitaVani/GitaVani` read in full, plus `GitaVani-Info.plist`, the build settings, `PrivacyInfo.xcprivacy`, the asset catalog, the docs named in the brief, and the three data files (inspected with `python3 -c`). Nothing was built or run, so every runtime and visual claim comes from reading code. Citations are `file:line` relative to `ios/GitaVani/GitaVani/` unless a path is given. Items I could not confirm from code are marked **UNVERIFIED**.

---

## 0. App Shell

- **Shared objects.** The app creates seven: GitaDataService, ThemeManager, AppSettings, ReadingProgress, AudioService, LearnProgress, ChapterPlayer (`GitaVaniApp.swift:12-18`). All views get them passed down.
- **Data load.** Starts at app init, off the main thread (`Services/GitaDataService.swift:18-35`). `gita_data.json` is decoded with snake_case to camelCase conversion. Then `chant_data.json` and `word_times.json` load, each optional: a failure is logged in debug only and the app works without them (`GitaDataService.swift:45-70`).
- **Root screen states** (`ContentView.swift:40-111`), inside one NavigationStack:
  - Loading: a spinner with "Loading..." in the secondary color (105-110).
  - Error: triangle icon (48 pt, secondary), "Unable to Load" (title2, semibold), then the error text (91-104). Error texts: "Data file not found in app bundle." or "Failed to load Gita data: <description>" (`GitaDataService.swift:25,77`).
  - Loaded: Home.
- **Routes** (`ContentView.swift:50-90`):
  - `ChapterPlace(chapter, verse?, openVerse)` opens the chapter reading view (`Models/ChapterPlace.swift:5-9`).
  - The strings "settings", "help", "about", "favorites" open those screens.
  - Any other string is a verse id ("BG2.47") and opens the verse screen.
- **Keyboard.** Every push and pop goes through one path binding that first dismisses the keyboard (`ContentView.swift:30-38`). Without it, iOS brought a search keyboard back when the reader returned to a screen (#728).
- **Theme at the root.** Tint is the accent. The color scheme is dark for Dusk and light for the other three (`ContentView.swift:112-113`). Nav bars use UINavigationBarAppearance (`Theme/ThemeManager.swift:24-35`): opaque, background = theme background, title = primary text, tint = accent. Every screen also sets its toolbar background to the theme background, always visible.
- **Onboarding.** A full-screen cover on appear when `hasSeenOnboarding` is false. It shows whether or not the data has loaded (`ContentView.swift:114-123`).
- **Toolbars:**

| Screen | Title | Leading | Trailing |
|:-|:-|:-|:-|
| Home | none (no `navigationTitle`) | Help (`questionmark.circle`) | Favorites (`heart`, or `heart.fill` when any are saved), Settings (`gearshape`) |
| Chapter | "Chapter N", inline | Back | Favorites, Settings |
| Verse | none | Back | Settings only |
| Favorites, Settings, About, Help | "Favorites", "Settings", "About", "Help", inline | Back | none |
| Lesson | "Abhyāsa", inline (its own NavigationStack in a full-screen cover) | "Close" | none |

  Sources: `Views/Chapters/ChapterListView.swift:215-238`, `Views/Chapters/ChapterDetailView.swift:216-236`, `Views/Verses/VerseDetailView.swift:148-159`, `Views/Learn/LessonView.swift:29-41`.
- **Orientations.** iPhone: portrait and both landscapes, no upside down. iPad: all four (pbxproj:340-341).
- **Debug-only launch arguments.** Not user features, listed so Android test hooks can mirror them: `-GVOpenChapter 2` or `2.47`, `-GVOpenVerse <id|route>`, `-GVBackAfter n` (`ContentView.swift:129-150`); `-GVListenerSelfTest` (151-156, `Services/ListenerSelfTest.swift`); `-GVFavorites a,b` (`State/AppSettings.swift:90-98`); `-GVContinue` (`ChapterListView.swift:206-214`); `-GVSearch`, `-GVSearchHideKeyboard`, `-GVSearchCloseAfter`, `-GVScrollTo`, `-GVTapVerse`, `-GVPlay`, `-GVPlayerNext` (`ChapterDetailView.swift:338-384`); `-GVScrollToCommentary`, `-GVNextVerses`, `-GVOpenLesson` (`VerseDetailView.swift:105-112,175-191`). Debug builds install as "GitaVani (test)", bundle id `com.nikhilsi.GitaVani.debug` (pbxproj:333,347).

---

## 1. Screens

### 1.1 Onboarding (`Views/Onboarding/OnboardingView.swift`)

- **Entry and exit.** A full-screen cover on first launch. "Get Started" (last page) or "Skip" (pages 1 to 3) calls `onComplete`, which sets `hasSeenOnboarding = true` and closes the cover (`ContentView.swift:115-118`). There is no other way back to it.
- **Look.** Not themed: system background (92) and `.primary` text. Accent color "onboarding saffron" (0.748, 0.314, 0.0) = #BF5000; white text on it reads 4.82:1 (12).
- **Pages.** A paged TabView with dots always shown, on a background (48-55). Each page scrolls when its text is taller than the screen and is centered otherwise (101-108). Page layout (111-143): icon at 64 pt in saffron, title (`.title`, bold), subtitle (`.title3`), description (`.body`, 32 pt side padding, line spacing 4). Page text, verbatim (19-44):
  1. `book.fill`. "Welcome to GitaVani" / "The Bhagavad Gita, beautifully presented" / "Read all 701 verses across 18 chapters in Sanskrit, Hindi, and English. No ads, no clutter, just the sacred text."
  2. `text.book.closed.fill`. "Multiple Translations" / "12 scholars, 2 languages" / "Switch between Hindi and English translations. Choose from renowned scholars like Swami Sivananda, Swami Gambirananda, and more."
  3. `character.book.closed.fill`. "Transliteration" / "Sanskrit in Roman script" / "Can't read Devanagari? Toggle transliteration to see Sanskrit verses in Roman letters, making them accessible to everyone."
  4. `paintpalette.fill`. "Make It Yours" / "4 themes, adjustable font size" / "Choose from Sattva (light), Parchment (warm), Dusk (dark), or Lotus (saffron). Adjust the font size to your comfort."
- **Bottom button** (58-74). "Next" (animates to the next page) or "Get Started" on the last page. Headline font, full width, saffron fill, white text, corner radius 14, 24 pt side padding, 40 pt bottom padding.
- **Skip** (76-90). Subheadline, a 44 by 44 target, primary color. On the last page a 64 pt spacer holds its place so the layout doesn't jump.

### 1.2 Home: Chapter List (`Views/Chapters/ChapterListView.swift`)

- **Layout.** A plain List on the theme background (181-183). No nav title.
- **Normal state, top to bottom:**
  1. **Cover header** (126-151). `book.fill` (36 pt, accent); "GitaVani" (scaledFontSize + 10, bold, serif, primary); "The Bhagavad Gita" (scaledFontSize, serif italic, secondary); "18 chapters  ·  701 verses" (counts from the data, scaledFontSize − 4, secondary). 20 pt vertical padding, no row background, no separator.
  2. **Continue Reading banner** (153-167). Shown when `lastReadChapter > 0 && lastReadVerse > 0` and that chapter exists (`State/ReadingProgress.swift:19-21`). See `Views/Common/ResumeReadingBanner.swift:11-37`: a card (card color, corner 12, padded) with `book.fill` (title3, accent); "Continue Reading" (subheadline, semibold, primary); "Chapter N: <chapter meaning in the *opposite* language> · Verse V" (caption, secondary); a chevron. In English the line reads like "Chapter 2: गीता का सार · Verse 47". Tapping it runs Continue Reading (section 2.5).
  3. **18 chapter rows** (170-178). Each opens `ChapterPlace(chapter, verse: nil)` and carries the identifier `chapter.row.N`. Row content (`Views/Chapters/ChapterRowView.swift:11-47`):
     - Number: scaledFontSize + 4, bold, accent, in a 40 pt column.
     - Title: scaledFontSize, semibold. English: `transliteration` ("Sānkhya Yog"). Hindi: Devanagari `name` ("सांख्ययोग").
     - Subtitle: scaledFontSize − 2, secondary. The `meaning` in the opposite language: English shows the Hindi meaning, Hindi shows the English one.
     - Trailing badge: `versesCount` at scaledFontSize − 4, secondary text on the card color, corner 8.
- **Search** (184). `.searchable` with the default placement and prompt "Search verses...". Matching rules are in 2.3.
  - Below 2 characters (trimmed), the list stays in its normal state (78, 125).
  - With results: a caption row "N result" or "N results" (96-102), then rows of "Chapter X, Verse Y" (caption, accent) and a snippet (scaledFontSize − 2, primary, up to 3 lines). Tapping a row opens the verse screen (103-123).
  - No results: `magnifyingglass` (36 pt) and "No results for "<query>"" (subheadline, secondary) (80-94).
- **Leaving with search open.** If fewer than 2 characters are typed, the search closes and clears (189-195). A real search stays, with its results, for coming back from a verse. The note there explains why: iOS hides the bar buttons while searching on iPhone.
- **Search debounce:** 300 ms (196-203).

### 1.3 Chapter: the 1.2 Reading View (`Views/Chapters/ChapterDetailView.swift`, `ReadingVerseView.swift`, `PlayerBarView.swift`)

**Layout.** A ScrollView over a plain (not lazy) VStack with `scrollTargetLayout` and one `scrollPosition(id:, anchor: .top)` binding named `top` (122-152). Content is capped at 720 pt and centered (143-144). Bottom padding is 24 and side padding 6.

**Header** (388-425), id "header". Hidden while search is open (124-132).
- Title: Hindi → Devanagari `name`, English → `transliteration`. scaledFontSize + 2, semibold, primary (103-106, 391-393).
- Subtitle: `meaning` in the opposite language. scaledFontSize − 2, secondary (108-111, 395-397).
- Summary: `summary` in the app language, scaledFontSize, primary, 3 lines until expanded. Identifier `chapter.summary` (399-404).
- "Read more..." or "Show less": toggles the summary with animation. scaledFontSize − 4, in `highlightBarColor`, a 44 pt target (406-415).
- Translation menu (428-457). The label is "English · <translator>" or "Hindi · <translator>" with `chevron.down`, at scaledFontSize − 3, secondary, a 44 pt target. It is a menu, not a sheet, with two sections:
  - "English": A.C. Bhaktivedanta Swami Prabhupada, Dr. S. Sankaranarayan, Shri Purohit Swami, Swami Adidevananda, Swami Gambirananda, Swami Sivananda.
  - "Hindi": Swami Ramsukhdas, Swami Tejomayananda.
  - The current one has a checkmark. Picking one sets `defaultLanguage` and that language's preferred author in one tap (459-474). This changes the whole app's language: chapter titles, summaries, the Home rows.
  - Accessibility: label "Translation", value is the title, hint "Choose a translator."
- A divider under the header.

**Verse rows** (476-503, `ReadingVerseView.swift`). Each verse in order:
- "Verse N" plus a small `chevron.right`, at scaledFontSize − 2, semibold. Color is `highlightBarColor`, or primary when the verse is the current one (21-28).
- Sanskrit `slok`: scaledFontSize + 2, primary, line spacing 6, left aligned (30-33).
- Roman `transliteration` when `showTransliteration` is on: scaledFontSize − 2, italic, secondary, line spacing 4 (35-41).
- One translation picked by the reading-view rule (section 2.12): scaledFontSize, primary, line spacing 4 (43-47).
- A caption when the author isn't the header's translator: "Translation: <author>" or "English: <author>", at max(scaledFontSize − 5, 11), secondary (48-53, 97-103).
- Padding 14 on all sides; a divider between verses (499-501).
- **The current verse** (loaded in the player, playing or paused):
  - A rounded fill (radius 10) in `highlightColor` (59).
  - A 4 pt bar of `highlightBarColor` at the leading edge, radius 2, inset 8 pt top and bottom (60-67).
  - The word being recited is drawn in the background color on a `highlightBarColor` fill, in the Sanskrit and in the Roman letters wherever their words line up (74-94; section 2.1.4).
- **Tap** opens the verse screen. The chapter remembers which verse it opened (291-296).
- **Long press** shows a context menu with "Play from This Verse" (`play` icon). It is hidden while search is open (489-493).
- **Accessibility.** Each verse is one element, children ignored. Label: "Verse N. <translation>. <caption>. <Sanskrit>" (no Roman letters) (`ReadingVerseView.swift:107-109`). Hint "Opens the verse." Traits: button, plus selected when current. Custom action "Play from This Verse" (494-498).

**Player bar** (`PlayerBarView.swift`). A bottom safe-area inset. Shown unless search is open or the chapter has no verses (154-169).
- Theme background with a divider on top. Identifier `player.bar` (52-54).
- **Line 1:** position text in caption, monospaced digits, secondary (57-63):
  - "Verse N of M" names the verse loaded (playing or paused).
  - Otherwise it names the verse Play would start from (`ChapterDetailView.swift:95-99`).
- **Line 2, left to right:**
  - **Speed menu.** A Picker of the seven speeds. The label is "1x" (subheadline, semibold, monospaced, never wraps), with Dynamic Type capped at accessibility1, in `highlightBarColor`, at least 44 by 44. Accessibility: label "Speed", value "1 times" (65-85).
  - **Previous** (`backward.end.fill`, title2), 44 by 44, label "Previous verse".
  - **Play or Pause** (`play.circle.fill` or `pause.circle.fill`). Scaled from 48 pt relative to title2, capped at 64, at least 44 tall, with 14 pt side padding. Label "Play" or "Pause", value is the position text (99-113).
  - **Next** (`forward.end.fill`), label "Next verse". Disabled at 40% opacity when there is no next verse (39-43).
  - **Follow toggle**: `checkmark.circle.fill` or `circle` plus "Follow" (caption). Icon only at accessibility text sizes. Accessibility: label "Follow along", value "On" or "Off", toggle trait (115-130, 134-146).
  - All of these use `highlightBarColor`.
- **Compact height** (iPhone landscape): the position text moves into the row, so the bar stays one row (22, 29-38).
- What each control does: section 2.1.2.

**Search in a chapter** (170-194).
- The field is always visible at the top (`.navigationBarDrawer(displayMode: .always)`), prompt "Search this chapter...".
- Opening it hides the header (and with it the translation menu) and the player bar, and unloads the player, which stops playback (178-181).
- With 2 or more characters (trimmed), after a 300 ms debounce, only matching verses show. The rows look the same as above. Matching rules: 2.3.
- On each new query the list scrolls to the first match (190-194).
- No matches: `magnifyingglass` (36 pt) and "No results in this chapter" (subheadline, secondary) (505-516).
- With fewer than 2 characters, every verse shows, still without the header and player.
- Closing search scrolls back to the verse that was at the top before search opened, once the header is laid out again, and saves it as the place (182-188, 127-131).

**Coming and going.**
- Leaving the chapter in any direction (back to Home, or to a verse, Settings or Favorites) unloads the player (212).
- On appear, the chapter loads the word timings for its verses into the player (248-250).
- First appearance with a starting verse (Continue Reading): it scrolls to that verse and, if `openVerse` is set, pushes that verse's screen without animation (251-263).
- Returning from a verse screen:
  - If the reader swiped to another verse in this chapter, it scrolls to that verse.
  - If they swiped into another chapter, it leaves that further place alone.
  - Otherwise it puts the same verse back at the top (273-286).
  - Returning while search is still open keeps search open, and the verse opened becomes the place to return to when search closes (264-271).
- **Re-anchoring.** A change of text size, Roman letters, language or translator puts the verse at the top back at the top (203-209). So does a change of width: rotation or iPad split view (145-150).

**Settings that change it:** font size and Dynamic Type, Roman letters, app language and translators, theme, `followAlong`, `playbackSpeed`.

### 1.4 Verse Screen (`Views/Verses/VerseDetailView.swift` and subviews)

- **Entry.** Tapping a verse in a chapter, a Home search result or a favorite; or Continue Reading when the saved screen is "verse".
- **Navigation bar.** No title. Trailing Settings button only (148-159).
- **Unknown id:** "Verse not found" in secondary (143-146).
- **Content, top to bottom.** A ScrollView with 20 pt spacing and padding (49-104):
  1. "Chapter X, Verse Y" (subheadline, secondary) (52-54).
  2. **Sanskrit card** (`ShlokView.swift:10-33`):
     - `slok` centered at scaledFontSize + 2, primary, line spacing 6.
     - If Roman letters are on: a divider, then `transliteration` centered, italic, at scaledFontSize − 2, secondary.
     - Card color, corner 12, padded.
  3. **Action bar** (66-69, 214-248). Five buttons of equal width: Play, Romanize, Save, Share, and Learn when allowed. The layout (`Views/Common/EqualWidthRow.swift`) shows icon plus word when every word fits in its equal share at full size, else icons only.
     - Each button: icon at title3 over a word in caption (one line, minimum scale 0.9), at least 52 pt tall (253-269).

     | Button | Icon | Word | Color | VoiceOver | Action |
     |:-|:-|:-|:-|:-|:-|
     | Play | `speaker.wave.2`, `.fill` while playing | "Play" or "Pause" | accent | "Play audio" or "Pause audio" | Toggles this verse's recording (2.1.1) |
     | Romanize | `character.book.closed`, `.fill` when on | "Romanize" | accent | "Show transliteration" or "Hide transliteration" | Flips the global `showTransliteration`, which is saved |
     | Save | `heart` or `heart.fill` | "Save" or "Saved" | accent, or `slippedColor` when saved | "Add to favorites" or "Remove from favorites" | Toggles the favorite |
     | Share | `square.and.arrow.up` | "Share" | accent | "Share verse" | Opens the share sheet (2.6) |
     | Learn | `graduationcap`, `.fill` when learned | "Learn", "Learning" or "Learned" | accent | "Learn to chant this verse", value "New", "Learning" or "Learned" | Stops the verse audio and opens the lesson full screen |

     Learn shows only when the device can learn (checked asynchronously when the screen appears, so the button can appear a moment late) and the verse's `learn` flag is true (174, 244-246, 272-282).
  4. **Word by word card** (`WordByWordView.swift`). Shown when chant_data.json has the verse (all 701 do).
     - Header: "Word by word" (scaledFontSize, semibold, primary) with `chevron.down` or `chevron.up` in accent, a 44 pt target. It flips the global, saved `showWordByWord` with a 0.2 s animation. VoiceOver: "Show word by word meanings" or "Hide word by word meanings" (17-34).
     - Open, with an available verse that has parts: one group per line that has parts (speaker lines are skipped), dividers between groups. Each part (`WordPartRow`, 70-106):
       - Devanagari (scaledFontSize, primary) and Roman (scaledFontSize − 3, italic, secondary) side by side, or stacked when they don't fit.
       - Then the meaning (scaledFontSize − 2, primary).
       - The row reads as one VoiceOver element.
     - Footer: "Word meanings: Swami Sivananda" (max(scaledFontSize − 5, 11), secondary) (50).
     - Otherwise: "Word meanings aren't available for this verse yet." (55).
     - Card color, corner 12.
  5. **Translation** (`TranslationView.swift`).
     - A two-button switch, "English" and "Hindi", each at least 44 pt. The selected one is accent-filled with `textOnAccentColor` text and semibold (28-33, 76-91). This switch is **local to the screen** and resets on every verse (`.id(currentVerseId)`, `VerseDetailView.swift:89`). It does not change `defaultLanguage`.
     - Author chips when the language has more than one author: a horizontal scroll of the authors sorted alphabetically, caption font, padding 10 by 6, corner 16, at least 44 pt tall. The selected chip is accent-filled with `textOnAccentColor`; the others have secondary text on the card color (36-58). Tapping a chip saves that author as the preferred one for the language (`preferredEnglishAuthor` or `preferredHindiAuthor`) (107-113).
     - All twelve author-language pairs are offered here, including Sri Shankaracharya, Sri Ramanuja and Sri Abhinav Gupta.
     - The starting author is picked by the verse-screen rule (2.12) (93-105).
     - Text: the **raw** translation text at scaledFontSize, primary, line spacing 4. Raw means it keeps its leading verse number ("2.47 Thy right is...") and placeholders such as "5.29. There is no such translation for this sloka." Then the author's name (caption, secondary) (61-70).
     - If the language has no translation for the verse, nothing shows (no message).
  6. A divider.
  7. **Commentary** (`CommentaryView.swift`). Hidden when the verse has no commentaries (48); every verse has some.
     - "Commentary" (headline).
     - A language switch when more than one language exists. The order is **Hindi, English, Sanskrit** (the order of `Language.allCases`, 15-18). Side by side when the names fit, else one per row (56-65).
     - Author chips styled like the translation's (68-90).
     - Text at scaledFontSize. If longer than 1,500 characters it is cut at 1,500 with "..." and a "Read more..." or "Show less" button (subheadline, accent, 44 pt) (13, 33-45, 99-112).
     - The author's name (caption, secondary).
     - Fallback text: "No commentary available for this language." (118).
     - Starting language: the saved `preferredCommentaryLanguage` if the verse has it; else Hindi when the app is in Hindi and the verse has it; else English; else the first available (159-173).
     - Starting author: the saved one for that language if present, else the first alphabetically (175-187).
     - Changing the language saves `preferredCommentaryLanguage` and resets the expansion. Tapping an author saves it per language (124-132, 189-195).
     - State resets on every verse (`.id("commentary-<id>")`).
- **Bottom bar** (`VerseNavigationView.swift`). Below a divider, on the theme background:
  - "< Previous" and "Next >" (subheadline). Accent when enabled, secondary at 40% when not. At least 44 by 44. VoiceOver: "Previous verse", "Next verse".
  - These step through **all 701 verses in data order** (canonical BG1.1 to BG18.78), so they cross chapter boundaries (`VerseDetailView.swift:23-42, 320-334`).
  - Disabled at BG1.1 and BG18.78.
- **Swipe.** A drag of at least 50 pt across the whole screen: right goes to the previous verse, left to the next (128-137).
- **Every verse change:**
  - stops the verse audio;
  - animates over 0.2 s;
  - saves progress as (chapter, verse, screen "verse") (138-142).
  - Appearing also saves (160-167).
- **Leaving the screen** stops the verse audio, unless the lesson cover is what hid it (168-172).
- **Settings that change it:** font size and Dynamic Type, Roman letters, the saved authors, `defaultLanguage` (the translation's starting language), commentary preferences, `showWordByWord`, theme. Favorites and Learn progress change the button states.

### 1.5 Learn Lesson, "Abhyāsa" (`Views/Learn/LessonView.swift`, `LessonModel.swift`; iOS 27+)

- **Entry.** The Learn button opens a full-screen cover with its own NavigationStack (`VerseDetailView.swift:193-202`). The title is "Abhyāsa", inline. "Close" (accent) at leading closes the model and the cover (`LessonView.swift:29-41`). Content is capped at 700 pt and centered; theme background (24-28). Verse swiping can't happen inside.
- **Setup states** (`LessonView.swift:53-101`, `LessonModel.swift:64-120`):

  | State | Shows | Button |
  |:-|:-|:-|
  | checking | spinner | none |
  | needsMic | `mic` icon (40 pt accent), "GitaVani listens while you chant so it can show where you slipped. Audio stays on your device." | "Allow Microphone": asks for the mic, then continues |
  | micDenied | `mic.slash`, "The microphone is off for GitaVani. Turn it on in Settings to use Learn." | "Open Settings": the app's page in the Settings app |
  | needsModel | `arrow.down.circle`, "Learn needs a download from Apple: the Hindi speech model. It stays on your device. Learn works offline after this." | "Download" |
  | downloading | a progress bar (0 to 1) and "Downloading from Apple…" | none |
  | failed | `exclamationmark.circle` and the message: "Learn isn't available on this device." or "The download didn't finish. Check your connection and try again." | "Try Again" |
  | ready | the lesson | |

  Buttons are bordered-prominent with `textOnAccentColor` text (95-97).
- **Header** (136-148):
  - The step title: "Listen", "Line n of m", "All lines together", "From memory, with first letters", "From memory", "Learned".
  - Once calibration has finished: "c of t words checked" (scaledFontSize − 4, secondary).
- **Verse card** (160-192). Card color, corner 12:
  - Listen and Learned steps: every line. Devanagari at scaledFontSize + 2, primary (secondary for speaker lines); Roman at scaledFontSize − 2, italic, secondary.
  - Line, Join: only the lines the step covers, in the same style.
  - Memory with hints: each practice line's Roman words cut to their first letter ("y… y… h…") at scaledFontSize + 2.
  - Memory without hints: "Chant the verse from memory." (secondary).
- **Listen step controls** (299-326):
  - "Hear the Verse" (`speaker.wave.2`), or "Stop" (`stop.fill`) while the reciter plays. Bordered, primary text, 44 pt tall.
  - "Start Learning", bordered-prominent. It reads "Getting ready…" and is disabled until calibration finishes.
  - The verse plays automatically when this step appears.
  - A message line if there is one.
- **Practice steps** (Line, Join, Memory):
  - Parts list (207-228), hidden in Memory steps until a take is scored (202-205). Each row:
    - A mark: `checkmark.circle.fill` accent (Right); `circle.fill` `slippedColor` (Slipped); `circle` secondary (Not checked); none before a take.
    - Then the `WordPartRow`.
    - VoiceOver: "<roman>, <meaning>[, right|slipped|not checked]".
    - A take where nothing was heard shows no marks.
  - The first time a result contains Not checked, a note shows: "Not checked: this device can't hear this word reliably yet." When it disappears, `learnSeenNotCheckedNote` is set and it never shows again (221-226).
  - Tip line (254-295; texts in 2.2). A Slipped tip is a button with a speaker icon that replays the line holding that word. Hint: "Plays the reciter's line."
  - Message line (116-120).
  - Mic button (332-344): `mic.circle.fill` or `stop.circle.fill` at 64 pt, accent, over "Tap and chant" or "Listening… tap when done", at least 100 pt tall. VoiceOver: "Start chanting" or "Stop listening".
  - Small buttons (bordered, primary text, scaledFontSize − 3, 44 pt tall), all disabled while listening (346-380):
    - "Hear Reciter": plays the step's lines.
    - "Hear My Try": only after a take; plays the recording from memory.
    - "Try Again": only after a result; clears the result and the take.
    - "Next Line" while more lines remain, else "Next". Hidden on the final Memory step.
  - The whole control group is disabled until the listener exists (361).
- **Learned** (382-400): `checkmark.seal.fill` (48 pt, accent), "You chanted this verse from memory. It's marked Learned.", and a "Done" button that closes.
- **Leaving the foreground.** Any scene phase other than active (background, or inactive such as pulling down Control Center) discards a take in progress and stops all playback (45-47, `LessonModel.swift:296-300`).

### 1.6 Favorites (`Views/Favorites/FavoritesView.swift`)

- **Entry.** The heart on the Home or Chapter toolbar. Title "Favorites".
- **Empty** (42-58): `heart` (48 pt, secondary), "No Favorites Yet" (headline), "Tap the heart icon on any verse to save it here." (subheadline, secondary).
- **List** (60-135):
  - A sort switch: "Recent" or "Chapter Order". Accent fill with `textOnAccentColor` for the selected one, 44 pt tall. It is in-memory only, starts on Recent every visit and is **not saved** (3-6, 13, 62-85).
    - Recent is the saved order. New favorites go to the front, so it is newest first (`AppSettings.swift:64-70`).
    - Chapter Order sorts by (chapter, verse).
  - Each row (89-130):
    - "Chapter X, Verse Y" (caption, accent).
    - A trailing `heart.fill` button in `slippedColor`, 44 by 44, VoiceOver "Remove from favorites". It removes the favorite at once, with no confirmation or undo.
    - The first line of the Sanskrit (scaledFontSize − 2, 1 line).
    - A translation snippet: the reading-view rule (2.12), with the verse's own number removed, cut to 120 characters plus "...". scaledFontSize − 4, secondary, 2 lines (29-38).
    - Both previews have the identifier `favorite.preview`.
  - Tapping a row opens the verse screen.

### 1.7 Settings (`Views/Settings/SettingsView.swift`)

- **Entry.** The gear on Home, Chapter or Verse. Title "Settings". A scrolling column with dividers (10-82).
- **Theme** (`ThemePickerView.swift`). "Theme" (headline), then a 2 by 2 grid:
  - Each tile: a swatch 60 pt tall in that theme's background, corner 8. Inside it, "Aa" in its primary color and a 30 by 3 bar in its accent. The selected tile has a 2 pt border in its accent.
  - Under it, the name in caption: accent when selected, secondary otherwise.
  - Tap applies the theme with a 0.3 s animation. VoiceOver: "<Name> theme" plus ", selected".
- **Font Size** (`FontSizeView.swift`). "Font Size", then a small "A" (14 pt), a slider from 14 to 28 in steps of 1 tinted accent, and a large "A" (28 pt). Under it, "Preview text at Npt" drawn at the scaled size.
- **Default Language.** An "English" and "Hindi" switch: accent fill when selected, 44 pt tall (23-34, 90-105). It sets `defaultLanguage`.
- **Transliteration.** "Transliteration" (headline) and "Show romanized Sanskrit text" (caption), with a switch tinted accent (40-55).
- **About.** A row reading "About GitaVani" / "Credits, license, and privacy" with a chevron. It opens About (61-79).
- No other settings exist: nothing for audio, speed, Follow or Learn, and no reset.

### 1.8 About (`Views/Settings/AboutView.swift`)

- **Header** (22-36): `book.fill` (scales from 40 pt), "GitaVani" (scales from 24 pt, bold, serif), "Version <short version> (<build>)" (caption).
- **Sections** (headline titles; subheadline secondary body; verbatim):
  - **About:** "GitaVani is a clean, ad-free reader for the Bhagavad Gita. All 701 verses across 18 chapters, with Sanskrit text, transliteration, and translations from 12 scholars in Hindi and English."
  - **Data Source:** "Verse data sourced from the Vedic Scriptures Bhagavad Gita project by Pt. Prashant Tripathi. Includes translations and commentaries from renowned scholars including Swami Sivananda, Swami Ramsukhdas, Sri Shankaracharya, and others." Then the link "Vedic Scriptures Project" to https://github.com/vedicscriptures/bhagavad-gita.
  - **License:** "Verse data is used under the LGPL-3.0 license. The original Sanskrit shlokas of the Bhagavad Gita are ancient public domain text."
  - **Privacy:** "GitaVani collects no personal data. All data is stored locally on your device. No analytics, no tracking, no network calls. Your reading is entirely private. Learn uses the microphone while you chant. Speech recognition runs on your device. The audio is never saved or sent." Then the link "Privacy Policy" to https://gitavani.app/privacy.
  - Link "Support & FAQ" to https://gitavani.app/support.
- **Links** (106-123): accent text with `arrow.up.right.square`, 44 pt tall. They open in the browser.

### 1.9 Help (`Views/Common/HelpView.swift`)

- **Entry:** the `?` on Home only. Title "Help".
- **Layout:** a "How to use GitaVani" heading (title2, bold), then 15 items. Each item: an icon (title3, accent, 32 pt column), a title (headline), and a description (subheadline, secondary, line spacing 3).
- **Items, verbatim** (12-88):
  1. `book.pages` **Read a Chapter**: "Open a chapter to read it top to bottom, each verse with one translation. Tap the translator's name at the top to choose another. Tap a verse for its word meanings, commentary and Learn (iOS 27)."
  2. `play.circle` **Listen and Read Along**: "Tap Play at the bottom of a chapter to hear it from the verse named in the player. The verse being recited is highlighted word by word. Follow keeps it on screen and the speed button sets the pace. Playback keeps going when you lock the phone and stops when you open a verse, search or leave the chapter."
  3. `hand.draw.fill` **Navigate Verses**: "Swipe left or right on the verse screen to move between verses. You can also use the Previous/Next buttons at the bottom."
  4. `globe` **Switch Language**: "On the verse screen, tap English or Hindi to switch the translation language. Tap an author's name to see their translation."
  5. `character.book.closed.fill` **Transliteration**: "Tap the book icon on the verse screen to show Sanskrit verses in Roman script. You can also toggle this in Settings."
  6. `list.bullet.rectangle` **Word by Word**: "Tap Word by word on the verse screen to see each word of the verse in Devanagari and Roman letters, with its meaning. Meanings are from Swami Sivananda."
  7. `graduationcap` **Learn to Chant**: "Tap Learn on a verse to practice chanting it, one line at a time. The reciter chants a line, then you chant it back. GitaVani listens on the device and marks each word Right or Slipped, with one tip for the next try. The lesson ends when you chant the whole verse from memory. Headphones help. Audio stays on your device. Learn needs iOS 27 and a one-time download from Apple. The lesson is called Abhyāsa, practice, after verse 6.35: the restless mind is steadied by practice and letting go."
  8. `text.book.closed.fill` **Commentaries**: "Scroll below the translation on any verse to find commentaries from 17 scholars in English, Hindi, and Sanskrit. Use the language and author tabs to switch between them."
  9. `magnifyingglass` **Search Verses**: "Search from the home screen to find any verse by its Sanskrit, Roman letters or translation. Search inside a chapter to look in that chapter only."
  10. `heart.fill` **Favorites**: "Tap the heart icon on the verse screen to save a verse as a favorite. Access your saved verses from the heart icon in the toolbar. Sort by recent or chapter order."
  11. `square.and.arrow.up` **Share Verses**: "Tap the share icon on the verse screen to share a verse as a themed image card. The card has the Sanskrit and the translation. It adds the Roman letters when they're on."
  12. `paintpalette.fill` **Change Theme**: "Go to Settings (gear icon) to choose between 4 themes: Sattva (light), Parchment (warm), Dusk (dark), or Lotus (saffron)."
  13. `textformat.size` **Adjust Font Size**: "In Settings, use the font size slider to make text larger or smaller (14–28pt). The app also responds to your system Dynamic Type setting."
  14. `bookmark.fill` **Resume Reading**: "GitaVani remembers where you left off. Tap Continue Reading on the home screen to go back there. It opens the screen you were on: the chapter or the verse."
  15. `text.alignleft` **Chapter Summary**: "Tap Read more at the top of a chapter to see the whole summary. Tap Show less to fold it again."
- For Android: "Dynamic Type", "iOS 27" and "a one-time download from Apple" need Android wording.

### 1.10 Sheets, Menus and Covers

- Full-screen covers: Onboarding (`ContentView.swift:114`), the Learn lesson (`VerseDetailView.swift:193`).
- Sheet: Share, a system share sheet inside a SwiftUI sheet (`VerseDetailView.swift:203-210`, `Views/Common/ShareSheetView.swift`).
- Menus: the translation menu (`ChapterDetailView.swift:428-457`) and the speed menu (`PlayerBarView.swift:65-85`).
- Context menu: "Play from This Verse" on a verse row (`ChapterDetailView.swift:489-493`).
- There are no alerts or confirmation dialogs anywhere in the app.

---

## 2. Systems

### 2.1 Audio

**Files.** 701 bundled MP3s, `Resources/audio/BG<c>.<v>.mp3`. Stereo, 44.1 kHz, about 96 kbps (BG2.47: 13.9 s). 126 MB in all. Every verse has one.

**Audio session.** The category is set to `.playback` at launch but **not activated**, so opening the app doesn't stop other apps' music (`Services/AudioService.swift:19-29`). The session is activated when something plays. It is deactivated with "notify others" on pause or stop, so their audio can resume (`AudioService.swift:31-39`; `Services/ChapterPlayer.swift:289-305`). The chapter player gives up only a session it activated itself (`ChapterPlayer.swift:44-46, 302`).

#### 2.1.1 Verse-screen Play (`AudioService`, `AVAudioPlayer`)

- Tapping Play on a verse that is playing pauses it. On a paused one it resumes. On another verse it stops the old one and plays the new one from the start (64-101). Always 1x; speed doesn't apply.
- At the end it resets to not playing and deactivates the session (179-184).
- Stops on: a verse change (swipe or buttons), leaving the screen (`VerseDetailView.swift:168-172, 320-334`), and opening Learn.
- Pauses on:
  - the app going to the background (`GitaVaniApp.swift:33-37`, `AudioService.swift:123-126`). The lock-screen controls belong to the chapter player, so this audio couldn't be controlled from there;
  - the start of an interruption such as a call, Siri or an alarm, with no automatic resume (45-52);
  - headphones being unplugged (53-60).
- No lock-screen or Now Playing info for this player.

#### 2.1.2 Chapter Play, Listen and Read Along (`ChapterPlayer`, `AVQueuePlayer`)

- **One app-owned instance.** The reading view loads it and unloads it. It holds the current item and the next one only, always freshly created (132-174).
- **Play button** (`ChapterDetailView.swift:315-321`):
  - Playing: pause.
  - Paused in this chapter: resume where it paused.
  - Not loaded: load at the start index and play (`ChapterPlayer.swift:64-69`).
- **Start index** (`ChapterDetailView.swift:90-92`, `ReadingLogic.swift:270-272`):
  - verse 1 if this chapter last played to its end;
  - else the verse at the top of the screen;
  - else verse 1 (the header is at the top).
- **Play from This Verse.** Loads at that verse and plays, whether or not something was loaded. Ignored while search is open (`ChapterDetailView.swift:323-327`, `ChapterPlayer.swift:72-75`).
- **Previous** (`ChapterPlayer.swift:93-99`, `ReadingLogic.swift:276-278`):
  - Loaded: if more than 2 s of *listening* has passed, it restarts the current verse; otherwise it goes to the previous verse. Listening time is media time divided by speed, so the rule means the same at 0.25x (103-106).
  - On verse 1 it restarts verse 1.
  - Not loaded: it moves to the verse before the start index (or verse 1) and loads it **paused**.
- **Next** (87-91). Moves to the next verse. Disabled on the last one. Works before the first Play and while paused: it loads the target paused.
- **Moving keeps the state.** If it was playing, it keeps playing; if paused, it stays paused (126-130). A paused, loaded verse is "current", so it gets the highlight and Follow scrolls to it.
- **Verse to verse.** When a verse ends, the queue moves to the next, the index advances, and the verse after it is queued (187-202).
- **End of chapter.** After the last verse, everything unloads: no highlight, no Now Playing, session released. The chapter is remembered as ended, so the next Play starts at verse 1 (206-210). The position text then reads "Verse 1 of M".
- **Unload** (109-122). Pause, clear the queue, clear the state, clear Now Playing, release the session. It runs on:
  - leaving the chapter screen (`ChapterDetailView.swift:212`): Home, a verse, Settings or Favorites;
  - opening the chapter's search (181);
  - a media services reset (`ChapterPlayer.swift:333-342`).
- **Speed** (23-30, 53-54; `ReadingLogic.swift:252-267`):
  - Seven speeds: 0.25, 0.5, 0.75, 1, 1.25, 1.5, 2. Labels "0.25x" through "2x"; spoken as "0.25 times".
  - Saved as a float under `playbackSpeed`. A missing or unknown value means 1.
  - Applies at once, including while playing.
  - Pitch stays natural at every speed (`audioTimePitchAlgorithm = .timeDomain`, 225).
- **Screen awake.** The idle timer is off while playing and back on when paused or unloaded (254-258).
- **Place saving while playing.** The verse being recited (or stepped to) is saved as the reader's place, with screen "chapter". Scrolling by hand doesn't save while playing (`ChapterDetailView.swift:195-202, 331-336`).

#### 2.1.3 Follow and Auto-Scroll

- `followAlong` is a saved boolean, default true (`ChapterDetailView.swift:15`).
- When the current verse changes and Follow is on, the page scrolls that verse to the top. The animation is ease-in-out over 0.35 s, or a jump when Reduce Motion is on (331-336).
- Scrolling by hand doesn't turn Follow off. The next verse change scrolls back.
- No scrolling while search is open.

#### 2.1.4 Word Follow and Highlighting (#688)

- **Clock.** A periodic time observer, 10 times a second, while a chapter is loaded (`ChapterPlayer.swift:263-269`). Each tick finds the word being recited and publishes it only when it changes. It skips the work while the app is in the background, and ignores ticks for any other item (276-285).
- **Lit word rule** (`ReadingLogic.swift:169-179`). The line is the last one whose start ≤ t, provided t ≤ that line's end + 0.75 s. The word is the last word start ≤ t on that line. Nothing is lit before the line's first word starts, more than 0.75 s after the line ends, or on a line with no word times.
- **Line spans** come from chant_data.json's `audio`. **Word starts** come from word_times.json. If either file lacks the verse, or their line counts differ, the verse has no timing (`GitaDataService.swift:102-108`). Without timing the verse still gets the whole-verse highlight; it just has no lit word.
- **Placing the word in the text** (`ReadingLogic.swift:183-224`; `ReadingVerseView.swift:74-94`):
  - The displayed text's "word lines" are its lines with at least one word token. A token is a whitespace-separated run containing a letter, not starting with "||". Anything in parentheses is dropped.
  - The word lines must equal the chant_data line count.
  - The token count on the target line must equal that chant line's word count: its `deva` split on single spaces (`ChapterDetailView.swift:480-482`).
  - Otherwise that text shows no lit word.
  - This runs separately for the Sanskrit and the Roman letters.
- **Style.** The lit word is drawn in the theme background color on a `highlightBarColor` fill.
- **Coverage.**
  - Spec claim: all 6,304 timed words light in the Sanskrit, and 5,580 in the Roman letters (`docs/reading-view-spec.md` 5.9).
  - My Python approximation: the Sanskrit lines up in 701 of 701 verses and the Roman letters in 637 of 701 (**UNVERIFIED** against Swift's `isLetter`).
  - 62 of 1,572 lines have null word times.

#### 2.1.5 Background, Lock Screen, Control Center

- **Background mode.** `UIBackgroundModes: audio` (`ios/GitaVani/GitaVani-Info.plist`). The chapter keeps playing with the phone locked or another app in front.
- **Remote commands** (`ChapterPlayer.swift:355-394`). Set up on the first Play: play, pause, toggle play/pause, next track (next verse) and previous track (the Previous rule).
  - All disabled whenever nothing is loaded.
  - Next is disabled on the last verse; previous is always enabled when loaded (403-432).
  - No seek, skip-interval or change-position commands, so the lock-screen scrubber shouldn't be draggable (**UNVERIFIED**).
- **Now Playing info** (403-432):
  - Title "Chapter 2, Verse 47"; album "Bhagavad Gita"; artist "GitaVani".
  - Rate (the speed while playing, 0 while paused) and default rate (the speed).
  - Elapsed time from the current item's own clock, and the duration (loaded asynchronously, 155-163).
  - Artwork: the `NowPlayingArt` image (the app icon), 397-399.
  - Updated on every change of verse, state or speed. Cleared on unload.

#### 2.1.6 Interruptions and Headphones

- **Chapter player** (`ChapterPlayer.swift:307-351`):
  - When an interruption begins: remember whether it was playing, mark it paused, update Now Playing.
  - When it ends: resume only if the system says it should resume *and* it was playing.
  - Headphones unplugged (old device unavailable): pause.
  - Media services reset: unload and drop the player.
- **Verse player:** section 2.1.1.
- **Lesson:** section 2.2.

#### 2.1.7 Leaving a Screen

| Leaving | Effect |
|:-|:-|
| Chapter, in any direction (including opening a verse, Settings or Favorites) | Chapter player unloads (`ChapterDetailView.swift:212`) |
| Chapter search opened | Chapter player unloads (181) |
| Verse screen, popped or covered by a push | Verse audio stops (`VerseDetailView.swift:168-172`) |
| App to background | Chapter keeps playing; verse audio pauses (`GitaVaniApp.swift:36`); a lesson take is discarded and lesson audio stops (`LessonView.swift:45-47`) |
| Learn opened | Verse audio stops (`VerseDetailView.swift:275`) |

### 2.2 Learn: the On-Device Chant Coach

**Needs:**
- iOS 27.0 or later (`@available(iOS 27.0, *)`: `Services/ChantListener.swift:10`, `LessonModel.swift:7`, `LessonView.swift:4`).
- `SpeechTranscriber.isAvailable`, and hi-IN resolving through `supportedLocale(equivalentTo:)`. Checked once per launch and cached (`ChantListener.swift:68-80`).
- The verse's `learn` flag in chant_data.json. 680 of 701 verses have it.

**When unavailable:** the Learn button simply doesn't show (`VerseDetailView.swift:244`). There is no message. The Help text names iOS 27.

**Data used:** chant_data.json lines (`deva`, `roman`, `speaker`, `parts`, `key`, `audio`) and parts (`deva`, `roman`, `meaning`, `k`). Plus the verse MP3.

**Opening a lesson** (`LessonModel.swift:64-98`):
1. Switch the audio session to play-and-record with speaker output and Bluetooth A2DP allowed, and activate it (`AudioService.swift:157-175`).
2. Resolve the locale. If it fails: "Learn isn't available on this device."
3. Microphone: denied leads to micDenied; not yet asked leads to needsMic.
4. Check that the Hindi speech model is installed (`AssetInventory.status`). This is checked at every open, since the system can remove it. Missing leads to needsModel.
5. Ready. Start calibration.

**Model download** (`ChantListener.swift:88-100`). An `AssetInventory` installation request. Progress is polled every 250 ms. Failure shows "The download didn't finish...".

**Calibration** (`LessonModel.swift:124-142`; spec D9).
- Each practice line (non-speaker, with parts) of the reciter's recording, from `audio[0]` to `audio[1]`, is run through the same recognizer in 4,096-frame chunks (`ChantListener.swift:109-126`).
- Parts that don't score Right against the reciter become **Not checked** for that line (`Services/ChantScorer.swift:217-220`).
- When done, "Start Learning" is enabled and "c of t words checked" shows (`LessonModel.swift:145-150`).
- On error: "Something went wrong while getting ready. Close the lesson and try again." The lesson stays on "Getting ready…".

**Steps** (`LessonModel.swift:14-20, 223-249`):
- **Listen.** The reciter plays from the first practice line's start to the last practice line's end, automatically (`LessonView.swift:325`, `LessonModel.swift:186-190`).
- **Line 1..n.** Each practice line. Entering a line step plays the reciter's line automatically (246-248).
- **Join.** All practice lines together. Only when there is more than one practice line.
- **Memory with first letters**, then **Memory with nothing shown**.
- Next always moves forward (Next Line, then Join, then Memory with hints, then Memory). There is no Next on the last step.

**A take** (`LessonModel.swift:252-287`, `ChantListener.swift:134-221`).
- Tapping the mic marks the verse Learning (if it was New) and starts a take:
  - It records with an audio engine tap and streams to `SpeechAnalyzer` + `SpeechTranscriber` (hi-IN, volatile results). A fresh recognizer is used per take.
  - With VoiceOver running, it waits 1 s first so the take doesn't record the announcement (147).
- **Stop rules:**
  - a second tap ends the take and scores it;
  - 1.5 s after the last checkable part is first heard as Right;
  - 4 s with nothing new heard (not in the Memory steps);
  - 120 s as a safety limit (24-26, 177-185).
- **Discarded, not scored**, with "That take was stopped. Try again when you're ready." when:
  - an interruption begins;
  - headphones connect or disconnect;
  - the audio engine's configuration changes;
  - the app leaves the active state (44-55, 160-162; `LessonView.swift:45-47`).
- **Errors** show "Something went wrong while listening. Try again in a moment.":
  - no microphone input;
  - the engine fails to start;
  - the recognizer stalls with nothing heard. `finish` waits 10 s, then keeps what was heard so far, or fails if that's empty (331-359).
- **Hear My Try** plays the take's buffers from memory. Nothing is saved to disk (230-258).
- **Learned.** A take in "Memory, nothing shown" with at least one Right and no Slipped marks the verse Learned and shows the Learned step (`LessonModel.swift:280-283`).

**Scoring** (`ChantScorer.swift`; a port of `scripts/chant_scorer.py`, shared fixtures in `scripts/data/scorer_fixtures.json`, which the existing Kotlin port already tests against):
1. **Sound key** (47-63):
   - lowercase;
   - fold IAST (ṛ ṝ → ri, ḷ → li, ṃ → m, ḥ → h, ṅ ñ ṇ → n, ṭ → t, ḍ → d, ś ṣ → sh, ā ī ū → a i u);
   - decompose and keep only a to z;
   - then apply in order: x → ks, ksh → ks, sh → s, th → t, dh → d, bh → b, ph → p, kh → k, gh → g, jh → j, ch → c, f → p, w → v, ee → i, oo → u, ri → r, ru → r;
   - collapse doubled letters.
2. **Alignment** (69-156). Affine-gap edit alignment of the expected key against the heard key.
   - Substitution: 0 if equal, 0.5 vowel for vowel, else 1.
   - Insertion or deletion: 0.3 for "a" or "h", else 1. Opening a gap adds 1.0.
   - Speech before and after the line is free.
   - Traceback charges each expected letter its cost and marks it missed if deleted. Half of an inserted letter's cost goes to the letter before it.
3. **Per part** (stretch `k` = [start, end) of the line key): score = max(0, 1 − cost/length).
   - Right if score ≥ 0.6.
   - Otherwise Slipped. It is also "skipped" if at least 70% of its letters were missed.
   - Not-checked parts are excluded (160-183).
4. **Unfinished.** Two or more skipped parts at the very end (ignoring Not checked) mean the take stopped early (186-193).
5. **Tip priority:**
   1. the first skipped part that isn't in that early tail;
   2. else the first slipped part not in it;
   3. else "unfinished" if so;
   4. else "all right".
   - An empty transcript is "nothing heard", with every part Slipped (163-167, 195-201).
6. **Join and Memory** concatenate the line keys and offset the stretches. Speaker lines are left out (205-214).

**Tip texts** (`LessonView.swift:254-275`):
- Nothing heard: "Nothing was heard. Tap the mic and chant."
- Skipped: "You skipped <roman>."
- Slipped: "Listen again to <roman>." (tap replays that word's line)
- Unfinished: "That take didn't finish. Try the whole line." (Line steps) or "That take didn't finish. Try the whole verse."
- All right, nothing actually judged: "None of these words can be checked on this device yet."
- All right, a line with more lines after it: "All words right. Next line when you're ready."
- All right, Memory with hints: "All words right. Next, without the letters."
- All right, otherwise: "All words right. Next step when you're ready."

**Progress** (`State/LearnProgress.swift`):
- Key `learnProgress`: JSON `{ "BG4.7": "learning" | "learned" }`. A missing entry means New.
- Learning is set on the first take. Learned is never downgraded.
- Shown only on the Learn button.

**Close** (`LessonModel.swift:76-82`). Cancels calibration, closes the listener (discards any take, stops playback, removes observers), stops the reciter and restores the `.playback` session.

### 2.3 Search

**Home** (`ChapterListView.swift:16-65`):
- **Trigger.** The trimmed text has 2 or more characters, after a 300 ms debounce.
- **Matching.**
  - Case-insensitive (`lowercased` and `contains`) against every verse's `slok`, `transliteration`, and **every** translation text: all 12 author-language pairs, including the commentary-length ones and the placeholders.
  - The query itself is **not trimmed** for matching. Only the 2-character check trims, so a trailing space becomes part of the query (17 vs 22).
  - Results come in data order, which is canonical.
- **Snippet** (30-51, 53-65). The first that matches:
  1. a translation in the app language (first in data order);
  2. any translation;
  3. the transliteration;
  4. otherwise the Sanskrit's first line.
  - The snippet starts 40 characters before the match, runs 120 characters, and adds "..." at either cut end. No author is named.
  - If the match came from the Sanskrit, the snippet is the Sanskrit's first line.

**Chapter** (`ChapterDetailView.swift:113-120`, `ReadingLogic.swift:228-237`):
- Same 2-character threshold (trimmed) and 300 ms debounce.
- Matches case-insensitively against what the reader can see:
  - the `slok`;
  - the `transliteration`, only when Roman letters are on;
  - the translation the reading view shows (number stripped).
- The query is trimmed for matching here.

### 2.4 Favorites

- **Stored** under `favoriteVerseIds` as a JSON-encoded string array (`AppSettings.swift:52-58`).
- Added at the front, removed in place (64-70).
- **Toggled from:** the verse screen's Save button, and the hearts in the Favorites list.
- **Toolbar heart** on Home and Chapter is filled when any favorite exists.
- **Screen:** section 1.6.

### 2.5 Resume Reading (Continue Reading)

- **Saved state:** `lastReadChapter`, `lastReadVerse` (ints, 0 = none) and `lastReadScreen` ("chapter", "verse", or "" for pre-1.2 installs, which reads as "verse") (`State/ReadingProgress.swift`; `ReadingLogic.swift:241-248`).
- **Who saves:**
  - The verse screen, on appear and on every verse change, with "verse".
  - The reading view: the verse at the top when the reader scrolls (not when the app scrolls), or the recited verse while loaded, with "chapter".
  - The reading view never saves while the header is at the top or while search is open.
  - Returning from a verse screen in the same chapter re-saves as "chapter" (`ChapterDetailView.swift:242-245, 284, 331-333`).
- **Continue Reading** (`ChapterListView.swift:70-74`):
  - Pushes `ChapterPlace(lastChapter, lastVerse, openVerse: screen == verse)`.
  - "chapter": the chapter opens scrolled to that verse.
  - "verse": the chapter opens at that verse and pushes the verse screen on top, so Back lands in the chapter at that verse.

### 2.6 Share

- **Trigger.** The Share button on the verse screen (`VerseDetailView.swift:237-242`).
- **Sheet.** The system share sheet, given **one item**: the rendered image card. The plain text is used only if rendering fails (203-210).
- **Translator** (285-292):
  - Language: `defaultLanguage`. Not the verse screen's local English/Hindi switch.
  - Author: the saved preferred author if this verse has it; else the default (Prabhupada for English, Tejomayananda for Hindi); else the first alphabetically.
  - The **raw** text is used, with its leading verse number.
- **Image card** (`ShareCardView.swift:11-68`). Rendered at 3x from a 480 pt wide view (1,440 px wide), on the current theme's background with 32 pt padding, 20 pt spacing, everything centered:
  - "Bhagavad Gita" (14, medium, serif, secondary);
  - "Chapter X, Verse Y" (12, accent);
  - the `slok` (18, primary, line spacing 6);
  - the transliteration if Roman letters are on (13, italic, secondary, line spacing 3);
  - a 60 by 1 rule in accent at 30%;
  - the translation text (15, primary, line spacing 4) and the author (11, secondary);
  - branding: `book.fill` (10) plus "GitaVani" (11, medium, serif), in accent.
  - Font sizes are fixed: they ignore the slider and Dynamic Type.
- **Text fallback** (294-305):
  ```
  Bhagavad Gita, Chapter X, Verse Y

  <slok>
  [blank line, <transliteration>, if Roman letters are on]

  "<translation text>"
  <author>

  Shared via GitaVani
  ```

### 2.7 Settings and Storage Keys

All in UserDefaults (Android: SharedPreferences). Defaults as read in code:

| Key | Type | Default | Set by | Source |
|:-|:-|:-|:-|:-|
| `selectedTheme` | String | "sattva" (unknown names fall back to Sattva) | Settings theme grid | `Theme/ThemeManager.swift:13,20`, `AppTheme.swift:81-83` |
| `fontSize` | Double | **18 on iPhone, 22 on iPad** (until first changed) | Settings slider, 14 to 28 step 1 | `AppSettings.swift:6,74-75` |
| `defaultLanguage` | String | "english" ("hindi" is the other value) | Settings, the chapter's translation menu | `AppSettings.swift:10,76` |
| `showTransliteration` | Bool | true | Settings switch, the verse screen's Romanize | 14, 77 |
| `showWordByWord` | Bool | false | the Word by word header | 19, 78 |
| `preferredEnglishAuthor`, `preferredHindiAuthor` | String | "" | the chapter's translation menu, the verse screen's chips | 23-28, 79-80 |
| `preferredCommentaryLanguage` | String | "" | commentary language switch | 31, 81 |
| `preferredEnglishCommentaryAuthor`, `preferredHindiCommentaryAuthor`, `preferredSanskritCommentaryAuthor` | String | "" | commentary chips | 35-44, 82-84 |
| `favoriteVerseIds` | Data (JSON `[String]`) | [] | Save button, Favorites hearts | 52-58, 85-99 |
| `lastReadChapter`, `lastReadVerse` | Int | 0 | reading view, verse screen | `ReadingProgress.swift:5-11, 27-28` |
| `lastReadScreen` | String | "" (reads as "verse") | same | 15-17, 29 |
| `learnProgress` | Data (JSON `{id: "learning"|"learned"}`) | {} | lessons | `LearnProgress.swift:8-21` |
| `hasSeenOnboarding` | Bool | false | onboarding | `ContentView.swift:20` |
| `followAlong` | Bool | true | the player's Follow toggle | `ChapterDetailView.swift:15` |
| `learnSeenNotCheckedNote` | Bool | false | the lesson's Not checked note | `LessonView.swift:13` |
| `playbackSpeed` | Float | 1 (0 or unknown means 1) | the speed menu | `ChapterPlayer.swift:25,53` |

Not persisted: Favorites sort order, the verse screen's local translation language, commentary expansion, summary expansion, search text.

### 2.8 Themes (`Theme/AppTheme.swift:21-84`)

Exact values. The float literals in code are the source of truth; the hex is rounded from them.

| Role | Sattva | Parchment | Dusk | Lotus |
|:-|:-|:-|:-|:-|
| background | (1.0, 1.0, 1.0) #FFFFFF | (0.961, 0.941, 0.91) #F5F0E8 | (0.11, 0.11, 0.18) #1C1C2E | (1.0, 0.961, 0.902) #FFF5E6 |
| primaryText | (0.102, 0.102, 0.102) #1A1A1A | (0.243, 0.173, 0.11) #3E2C1C | (0.91, 0.894, 0.863) #E8E4DC | (0.29, 0.11, 0.11) #4A1C1C |
| secondaryText | (0.288, 0.288, 0.288) #494949 | (0.325, 0.269, 0.219) #534538 | (0.804, 0.767, 0.713) #CDC4B6 | (0.32, 0.252, 0.184) #52402F |
| accent | (0.0, 0.434, 0.434) #006F6F | (0.539, 0.335, 0.064) #895510 | (0.831, 0.659, 0.263) #D4A843 | (0.632, 0.243, 0.0) #A13E00 |
| cardBackground | (0.96, 0.96, 0.96) #F5F5F5 | (0.929, 0.906, 0.867) #EDE7DD | (0.157, 0.157, 0.231) #28283B | (0.976, 0.929, 0.863) #F9EDDC |
| slipped | (0.75, 0.2, 0.13) #BF3321 | (0.69, 0.13, 0.13) #B02121 | (1.0, 0.54, 0.48) #FF8A7A | (0.62, 0.1, 0.2) #9E1A33 |
| highlight | (0.851, 0.941, 0.937) #D9F0EF | (0.963, 0.908, 0.814) #F6E8D0 | (0.198, 0.178, 0.28) #322D47 | (0.989, 0.862, 0.711) #FCDCB5 |
| highlightBar | = accent #006F6F | = accent #895510 | = accent #D4A843 | = accent #A13E00 |
| textOnAccent | = background | = background | = background | = background |
| display name | "Sattva" | "Parchment" | "Dusk" | "Lotus" |

- **Order:** Sattva, Parchment, Dusk, Lotus (74).
- **Dark theme:** only Dusk, which sets the dark color scheme (`ThemeManager.swift:8-10`).
- **Onboarding** uses its own saffron, #BF5000 (`OnboardingView.swift:12`).
- **Contrast** (WCAG 2 formula, computed by me from these values):

  | Theme | primary on bg | secondary on bg | accent and bar on bg (also bg on accent) | secondary on card | primary on highlight | secondary on highlight | slipped on bg |
  |:-|:-|:-|:-|:-|:-|:-|:-|
  | Sattva | 17.40 | 8.94 | 6.02 | 8.19 | 14.63 | 7.52 | 5.65 |
  | Parchment | 11.69 | 8.17 | 5.46 | 7.54 | 10.93 | 7.64 | 6.00 |
  | Dusk | 13.19 | 9.66 | 7.55 | 8.32 | 10.28 | 7.53 | 7.29 |
  | Lotus | 13.20 | 9.11 | 6.07 | 8.50 | 10.88 | 7.51 | 7.35 |

- **Other color uses:**
  - Dividers are `secondaryText` at 30%.
  - Disabled navigation text is secondary at 40%.
  - The disabled Next in the player bar is 40% opacity.

### 2.9 Fonts and Dynamic Type

- **Fonts.** The system font everywhere, with iOS's own Devanagari rendering. Serif design for "GitaVani" on Home and About, and on the share card. Italic for Roman letters. No bundled fonts.
- **Reading size.** `scaledFontSize = fontSize × (ScaledMetric(16, relativeTo: .body) / 16)` (`ContentView.swift:22, 124-128`; `AppSettings.swift:46-50`). The slider sets the base (14 to 28); the system text size multiplies it. Every custom-sized text uses `scaledFontSize` plus or minus an offset: Home, chapter rows, reading view, verse screen, Favorites, lesson.
- **Offsets:**

  | Element | Size |
  |:-|:-|
  | Sanskrit | +2 |
  | Roman letters, "Verse N" label | −2 |
  | Chapter header title | +2 |
  | Chapter header subtitle | −2 |
  | Read more | −4 |
  | Menu label | −3 |
  | Captions | max(−5, 11) |
  | Chapter number | +4 |
  | Home app name | +10 |
  | Counts line | −4 |
  | Word part Roman | −3 |
  | Word part meaning | −2 |

- **System text styles** (`.caption`, `.subheadline`, `.headline`, `.title2`) scale on their own. That covers toolbars, Settings, Help, About text, the position text and the action-bar words.
- **Special cases:**
  - The speed label is capped at accessibility1 (`PlayerBarView.swift:78`).
  - The Play button scales from 48 relative to title2, capped at 64 (18, 104).
  - Follow becomes icon-only at accessibility sizes (121).
  - The action bar drops its words when they don't fit (`VerseDetailView.swift:66-69`).
  - The commentary language switch stacks (`CommentaryView.swift:59-62`).
  - The About heading and icon scale (`AboutView.swift:15-16`).
  - Onboarding pages scroll (`OnboardingView.swift:101-108`).
  - The share card has fixed sizes.

### 2.10 Accessibility

- **Labels and values on icon-only or ambiguous controls:**
  - Help, Favorites and Settings toolbar buttons.
  - Translation menu: "Translation", value "<lang> · <translator>", hint "Choose a translator."
  - Verse row: combined label, hint "Opens the verse.", button and selected traits, custom action "Play from This Verse".
  - Player bar: "Speed" with value; "Previous verse"; "Play" or "Pause" with the position as value; "Next verse"; "Follow along" with On/Off and the toggle trait.
  - Verse action bar: section 1.4.
  - "Previous verse" and "Next verse" on the verse screen.
  - Word by word header: show or hide label.
  - Theme tiles: "<Name> theme, selected".
  - Favorites hearts: "Remove from favorites".
  - Lesson: mic "Start chanting" or "Stop listening"; part rows "<roman>, <meaning>, <mark>"; Slipped tip hint "Plays the reciter's line".
  - About links labeled with their titles.
- **Identifiers (for UI tests):** `chapter.row.N` (`ChapterListView.swift:175`), `chapter.summary` (`ChapterDetailView.swift:403`), `player.bar` (`PlayerBarView.swift:54`), `favorite.preview` (`FavoritesView.swift:118,124`).
- **Tap targets of at least 44 pt** (the #728 change):
  - Read more (both), the translation menu, every player control;
  - verse Previous and Next;
  - language switches (Settings, translation, commentary);
  - translator and commentator chips (44 pt tall, chip look unchanged);
  - Favorites sort and hearts;
  - About links, onboarding Skip, the Word by word header;
  - lesson buttons (44, mic 100).
  - Action-bar buttons are at least 52 pt tall.
- **Color is never the only signal:**
  - The current verse also gets the margin bar and the selected trait.
  - Learn marks use distinct symbols.
  - Saved changes the icon and word as well as the color.
- **Reduce Motion** turns Follow scrolling into a jump (`ChapterDetailView.swift:16, 335`).
- **VoiceOver during Learn** adds a 1 s delay before recording (`ChantListener.swift:147`).
- **Gaps seen in code:**
  - Settings' transliteration switch is `Toggle("")` with its label hidden.
  - The font slider has no label.
  - How VoiceOver reads them is **UNVERIFIED**; probably unlabeled or picked up from nearby text.

### 2.11 iPad Differences

- Default font size 22 instead of 18 (`AppSettings.swift:74`).
- Reading view content capped at 720 pt and centered (`ChapterDetailView.swift:143`). Lesson content capped at 700 pt (`LessonView.swift:24`). The other screens (verse, Favorites, Settings, Help, About) are full width with no cap.
- The reading view re-anchors its verse on any width change: rotation, Split View or Slide Over (`ChapterDetailView.swift:145-150`).
- All four orientations, including upside down (pbxproj:340).
- The player bar's compact-height layout is for iPhone landscape. An iPad's vertical size class is regular, so the two-line layout stays.
- On iPad the Home toolbar buttons stay visible while searching (a comment at `ChapterListView.swift:185-188`).
- Share sheet presentation on iPad: **UNVERIFIED**. It sits in a SwiftUI sheet, so most likely a form sheet.

### 2.12 Translator Rules (`Services/ReadingLogic.swift`)

**Reading view and Favorites snippet** (`ReadingLogic.shown`, 60-71):
1. The language is `defaultLanguage`. Anything other than "hindi" counts as English.
2. The wanted translator is the saved preferred author for that language **if it is one of the eight offered** (38-42); otherwise the default, Prabhupada (English) or Tejomayananda (Hindi) (32-33, 53-57).
3. **Usable entries** are those in the language, among the offered eight, that pass `isUsable` (85-92):
   - not a placeholder containing "no such translation";
   - if the text opens with a verse reference or range, the reference must cover this verse (this drops BG18.45's copy of 5.10's text).
4. Pick the wanted author's entry if usable. Otherwise take the alphabetically first usable entry and caption it "Translation: <author>".
5. If Hindi has nothing usable, take the English rule with Prabhupada wanted and caption it "English: <author>". Per the spec this is BG12.3 and BG12.18.
6. **Strip the verse's own leading number** (126-149): "2.47 ", "2.47. ", "।।2.47।।", and Ramsukhdas's "Hindi Translation By Swami Ramsukhdas" byline in BG18.2. A range such as "1.23. - 1.24." or "2.42-2.43" stays, to show that one text covers several verses.

**Verse screen and share** (`verseScreenAuthor`, 116-121):
- All authors in the language are available.
- Start on the saved author if the verse has it; else the default (Prabhupada or Tejomayananda) if present; else the alphabetically first.
- No stripping, no usability filter.

These rules are tested in `ios/ReadingLogicTests` (not run here).

---

## 3. Data

### 3.1 `gita_data.json` (37.3 MB)

- **Top level:** `metadata`, `chapters`, `verses`.
- **`metadata`:** `source`, `source_url`, `license` (the value is "GPL-3.0"), `generated_at` ("2026-02-11T08:22:06Z"), `total_chapters` (18), `total_verses` (701). It is decoded but **never displayed** (`Models/GitaData.swift:3-10`).
- **Chapter record** (18, in order). Fields: `chapter_number`, `verses_count`, `name` (Devanagari), `translation` ("Sankhya Yoga"), `transliteration` ("Sānkhya Yog"), `meaning` {`en`, `hi`}, `summary` {`en`, `hi`}. The `translation` field is decoded but **unused** in the UI.
- **Verse record** (701, canonical order BG1.1 to BG18.78). Fields: `id` ("BG2.47"), `chapter`, `verse`, `slok` (Devanagari, lines split by "\n", ending in "||२-४७||"), `transliteration` (IAST, lines split by "\n", ending in "||2-47||"), `translations` [{`author`, `language`, `text`}], `commentaries` [{`author`, `language`, `text`}].
  - `language` is "english", "hindi" or "sanskrit".
- **Translations:** 12 author-language pairs from 11 distinct people. English (9): Prabhupada (700 verses), Sankaranarayan, Purohit Swami, Adidevananda, Gambirananda, Sivananda, Ramanuja (695 each), Shankaracharya (638), Abhinav Gupta (625). Hindi (3): Tejomayananda (699), Ramsukhdas (699), Shankaracharya (652). 13 texts are "There is no such translation" placeholders.
- **Commentaries:** 17 authors. English 2 (Sivananda, Prabhupada), Hindi 2 (Chinmayananda, Ramsukhdas), Sanskrit 13. Every verse has at least one.

| Field | Used by |
|:-|:-|
| chapter `chapter_number` | Home rows, chapter title, routes |
| chapter `verses_count` | Home row badge |
| chapter `name` / `transliteration` | Home row title and chapter title (Hindi / English) |
| chapter `meaning` | Home row subtitle, chapter subtitle, Continue Reading banner (all in the opposite language) |
| chapter `summary` | chapter header (app language) |
| verse `id` | routes, favorites, progress, audio file name, chant and word-time lookup |
| verse `chapter`, `verse` | labels, sorting, progress |
| `slok` | reading view, verse card, Home and chapter search, Favorites first line, share, word lighting |
| `transliteration` | same, when Roman letters are on (Home search always) |
| `translations` | reading view (8 offered), verse screen (all 12), Home search (all), chapter search (shown one), Favorites snippet, share |
| `commentaries` | verse screen only |

### 3.2 `chant_data.json` (1.2 MB)

- **Top level:** `{ "source": "Word lists from Swami Sivananda's English commentary in gita_data.json", "verses": { "<id>": VerseWords } }` (`Models/ChantData.swift`).
- **VerseWords:**
  - `available`: Bool. 693 of 701; false for BG6.38, 8.1, 8.5, 10.2, 10.7, 12.3, 12.18, 18.45.
  - `learn`: Bool. 680.
  - `lines`: an array.
  - `skip`: an array of [start, end] pairs. Present in the file but **not decoded by iOS**.
- **WordLine:**
  - `deva`, `roman`;
  - `speaker` (Bool; e.g. "श्रीभगवानुवाच");
  - `parts` (empty for speaker lines and unavailable verses);
  - `key`: the line's sound key;
  - `audio`: [start, end] in seconds within the verse MP3, or null.
- **WordPart:** `deva`, `roman`, `meaning` (English), `k` = [start, end) indices into the line's `key`.
- **Sample, BG2.47 line 1:**
  - deva "कर्मण्येवाधिकारस्ते मा फलेषु कदाचन", key "karmanyevadikarastemapalesukadacana", audio [0.22, 6.44];
  - first part {deva "कर्मणि", roman "karmaṇi", meaning "in work", k [0, 7]}.
- **Uses:**
  - **Word by word card:** `available`, lines, parts, `deva`, `roman`, `meaning`. Lines with empty parts are skipped.
  - **Learn:**
    - `learn` gates the button;
    - lines and `speaker` choose the practice lines;
    - `audio` drives the reciter playback and calibration spans;
    - `key` and `k` drive scoring;
    - `roman` builds the first-letter hints and tip words.
  - **Word follow:**
    - `audio[0]` and `audio[1]` are the line start and end (null means never lit);
    - `deva` split on spaces gives each line's word count;
    - the number of lines must match word_times.

### 3.3 `word_times.json` (43 KB)

- **Shape:** `{ "source": "Apple SpeechAnalyzer (hi-IN) word times, aligned by scripts/build_word_timings.py", "verses": { "<id>": [ [Double] | null, one entry per chant_data line ] } }` (`GitaDataService.swift:111-115`).
- **Sample:** BG2.47 is [[0.96, 2.82, 3.27, 4.62], [6.78, 8.34, 9.54, 11.16]]. Each number is the start of one space-separated word of that line's `deva`. BG2.11 is [[0.44], [4.56, 6.06, 9.48], [11.86, 14.88, 16.56]]; its speaker line has one word.
- **Coverage:** all 701 verses, 1,572 lines, 62 null. Line counts match chant_data for every verse.
- **Used only by** the reading view's word follow (2.1.4).

### 3.4 Audio

`Resources/audio/BG<c>.<v>.mp3`, 701 files, 126 MB. The file name is the verse id. Per the CURRENT_STATE doc they come from shlokam.org.

**Used by:**
- the verse-screen Play;
- the chapter player;
- Learn: the reciter spans, calibration, and as the `transcribe` source.

The chapter's last verse recording includes the chapter's closing words: 22 to 39 s past the last line (`ReadingLogic.swift:166-169`).

### 3.5 Assets

- `AppIcon`.
- `NowPlayingArt`, the lock-screen artwork.
- `AccentColor`, empty, so it has no effect. The app sets its tint from the theme.

---

## 4. iOS-Only Pieces With No Direct Android Equivalent

Each item is flagged with what Android will need. This is a pointer, not a design.

1. **Speech:** `SpeechAnalyzer`, `SpeechTranscriber`, `AssetInventory` (iOS 27+). The on-device hi-IN recognizer, the model install and its progress, volatile results, the analyzer format converter.
   - Android: an on-device `SpeechRecognizer` (`createOnDeviceSpeechRecognizer`, `checkRecognitionSupport`, `triggerModelDownload`, API 33+, per `docs/chant-coach-spec.md` 7.2).
   - Results, timing and Not-checked calibration will differ by recognizer.
   - The OS gate and its "device can learn" check need an Android definition.
2. **AVAudioSession categories and options.** `.playback` vs `.playAndRecord` with `.defaultToSpeaker` and `.allowBluetoothA2DP`; activate on play; deactivate with `.notifyOthersOnDeactivation`.
   - Android: audio focus requests and abandonment, plus the audio attributes and routing for recording.
3. **Interruption notifications with `.shouldResume`.** Android: transient focus loss and regain.
   - Route change "old device unavailable" (headphones out): Android's "becoming noisy" broadcast.
   - "New device available" (used by Learn to discard a take): an audio device callback.
   - Media services reset: no equivalent.
4. **`UIBackgroundModes: audio`.** Android: a media playback foreground service with a notification.
5. **`MPRemoteCommandCenter` and `MPNowPlayingInfoCenter`.** The lock screen, Control Center, headset buttons, artwork, elapsed time, and rate.
   - Android: a MediaSession, a media-style notification, and Bluetooth media buttons.
6. **`AVQueuePlayer`** with `defaultRate` (the speed persists through pause) and `.timeDomain` pitch. Android: a playlist player with speed set and pitch held at 1.0.
7. **`isIdleTimerDisabled`.** Android: keep the screen on.
8. **`UINavigationBarAppearance`, `toolbarBackground`, `preferredColorScheme`.** Android: top bar colors, status and navigation bar icon contrast, and a dark scheme for Dusk only.
9. **`.searchable`.** A pull-down search on Home with the system's default placement, which on iOS 26+ may sit elsewhere (**UNVERIFIED**). A drawer always visible at the top of a chapter, a system Cancel, and the system hiding bar buttons while searching on iPhone.
   - Android: an explicit search bar. Its open and close behavior must reproduce 1.2 and 1.3.
   - That includes the Home rule about closing with fewer than 2 characters, and the chapter's return-to-place on close.
10. **Keyboard dismissal on every navigation** (`resignFirstResponder`). Android: hide the soft keyboard and clear focus on navigation. Whether Android has the same "keyboard comes back" bug is unknown.
11. **`scrollPosition(id:anchor: .top)`** with `scrollTargetLayout`: the verse at the top is both read and written. Android: a lazy list state's first visible item. The re-anchoring rules (text size, translator, rotation, search close, return from a verse) have to be redone by hand.
12. **`contextMenu` long press and `accessibilityAction(named:)`.** Android: a long-click menu and semantic custom actions.
13. **Accessibility traits** (`.isSelected`, `.isToggle`, `.isButton`), `accessibilityElement(children: .ignore)` with a composed label, and VoiceOver detection.
    - Android: semantics (`selected`, `toggleableState`, `role`), merged descendants, and the touch-exploration check.
14. **Dynamic Type via `@ScaledMetric`, multiplied by the in-app slider.** Android: font scale.
    - Decide whether the slider value maps to sp, which already includes font scale, so the multiplication isn't doubled.
    - Caps such as `.dynamicTypeSize(...accessibility1)` and "accessibility size" checks need font-scale thresholds.
15. **Reduce Motion.** Android: the system's remove-animations setting.
16. **`ViewThatFits` and the custom `EqualWidthRow` layout** (the action bar's words-or-icons rule, the commentary switch stacking, word parts side by side or stacked). Android: a custom or subcompose layout.
17. **`ImageRenderer`** (the share card at 3x) and **the system share sheet** (image only, text as fallback). Android: draw to a bitmap, then a send intent through a content provider. The current Android app already does this (CURRENT_STATE).
18. **`fullScreenCover`, page-style `TabView` with dots, and `.sheet`.** Android: a full-screen route or dialog, a pager with indicators, and a bottom sheet or the system chooser.
19. **`AttributedString` background color for the lit word.** Android: an annotated string with a background span. Line spacing values need matching.
20. **SF Symbols** (every icon name in this report). Android: Material icons, chosen one by one.
21. **System fonts.** SF, the serif design, iOS Devanagari, italic IAST, monospaced digits.
    - Android: the default family, the serif family, Noto Sans Devanagari, and the tabular-numbers font feature.
    - Check that IAST diacritics in italic render well.
22. **Swift `Character` (grapheme) counting.**
    - Places that count: the 1,500-character commentary cut, the 120-character Favorites snippet, and the Home snippet's 40 before and 120 window.
    - Kotlin `String.length` counts UTF-16 units. For Devanagari these differ, so cut points will differ unless grapheme-aware.
    - Swift `contains` and `lowercased` may also apply canonical equivalence (**UNVERIFIED** nuance).
23. **`UIDevice.userInterfaceIdiom == .pad`** for the default font, and `verticalSizeClass == .compact` for the player bar. Android: window size classes or smallest width.
24. **`openSettingsURLString`** (Learn, mic denied) and mic permission through `AVAudioApplication`. Android: the app-details settings intent and the RECORD_AUDIO runtime permission.
25. **`scenePhase` active, inactive, background.**
    - Learn discards a take even on "inactive", such as Control Center or Notification Center.
    - Android lifecycle has no exact "inactive"; ON_PAUSE is the nearest.
26. **The interactive swipe-back gesture** and its known edge (`docs/reading-view-spec.md` 4.6: a cancelled swipe may re-run the chapter's appear logic). Android: back gesture and predictive back.
27. **`PrivacyInfo.xcprivacy`** (UserDefaults reason CA92.1, no tracking, no data collected). Android: the Play data-safety form, not code.
28. **Debug launch arguments.** Android: intent extras or instrumentation arguments.

---

## 5. Docs vs Code

Code wins in every case below.

### 5.1 Docs Claim, Code Does Otherwise

1. **`docs/reading-view-spec.md` 5.2** says "There is no periodic time observer, so nothing redraws ten times a second." The code has a 10 Hz observer for word follow (`ChapterPlayer.swift:263-269`). Spec 5.9 describes it, so the spec contradicts itself.
2. **Reading-view spec 5.3 table** gives the 1.2 bar colors, e.g. Sattva (0.0, 0.502, 0.502). The code now sets the bar equal to the accent in all four themes, and secondary text is darker (`AppTheme.swift`). The spec notes the Dec 8 change.
3. **Reading-view spec 7.1** Help drafts for "Listen and Read Along" and "Share Verses" differ from the shipped text in `HelpView.swift:21, 66` (section 1.9 has the real text).
4. **Reading-view spec 9:** the verse's VoiceOver reading is "Verse 47, the translation, then the Sanskrit." The code also inserts the caption ("Translation: X") between them (`ReadingVerseView.swift:108`).
5. **`docs/chant-coach-spec.md` 6.7 "App goes to background":** "GitaVani has no background audio mode." It has one since 1.2 (`GitaVani-Info.plist`). The lesson still discards takes, and also does so on "inactive".
6. **Chant spec 6.7, headphones connect or disconnect:** "Pause the step. Continue on the new route." The code discards the take in progress (`ChantListener.swift:49-54`). The reciter keeps playing, because AudioService's headphone pause is skipped in lesson mode (`AudioService.swift:57`).
7. **Chant spec 6.7:** "A language check that doesn't answer in 10 s says so." No timeout exists on the locale or model checks. The only 10 s timeout is on the recognizer's `finish` (`ChantListener.swift:331`).
8. **Chant spec 6.7, VoiceOver:** "Recording starts after VoiceOver finishes its announcement." The code waits a fixed 1 s (`ChantListener.swift:147`).
9. **Chant spec 6.3:**
   - "Buttons: Hear reciter, Hear my try, Try again, Next line. Next line is always available." In code, Hear My Try appears only after a take, and Try Again only after a result.
   - Next is hidden on the last step.
   - The Listen step has its own buttons (Hear the Verse, Start Learning).
10. **Chant spec 7.3:** "A transposition-aware cost gets tried." `ChantScorer.swift` has none.
11. **Chant spec 8.1 JSON shape is outdated:** it shows `span` and `skip_audio`. The file and model use `k` (key stretches) and `skip` (not decoded), plus `key`, `speaker`, `available`, `learn`, and the `{source, verses}` wrapper. `docs/architecture.md` 2.10 is closer.
12. **Chant spec 6.5:** only one "all right" tip text. The code has four variants, plus "nothing heard" and "none can be checked" (`LessonView.swift:260-273`).
13. **`docs/architecture.md` section 4 diagram:**
    - The verse screen shows [♥][📖][↗] in the header. They are in the action bar under the Sanskrit, with Play and Learn; the toolbar has Settings only.
    - Translations attributed with a dash before the author's name. There is no dash; the author sits on its own line.
    - Commentary languages as [English][Hindi][Sanskrit]. The real order is Hindi, English, Sanskrit.
    - Home rows as "Arjuna's Dilemma · 47 verses". In English the subtitle is the *Hindi* meaning and the count is a badge.
    - The Help list has 7 items. There are 15.
    - The Settings box lacks the About row.
14. **Architecture 6.1:** `fontSize` default 18.0. iPad defaults to 22 (`AppSettings.swift:74`).
15. **Architecture header** says "Status: V2 Complete, v1.0.0 on TestFlight". Stale.
16. **Architecture 5 (view tree)** omits Views/Learn, `EqualWidthRow`, `ChapterPlace`, `LearnProgress`, `ChantListener`, `ChantScorer`, `ListenerSelfTest`, and the `NowPlayingArt` asset (some appear in 2.11 and 2.12).
17. **Scholar counts disagree:**
    - Onboarding page 2 says "12 scholars, 2 languages" (`OnboardingView.swift:29`).
    - About says "translations from 12 scholars" (`AboutView.swift:44`).
    - The store description and README say 11.
    - The data has 11 distinct translators in 12 author-language pairs.
18. **License label:** About and the store say the verse data is LGPL-3.0. `gita_data.json`'s metadata and architecture 2.1 say GPL-3.0. This is a labeling question, not app behavior.
19. **Help "Learn to Chant"** says each word is marked "Right or Slipped". A third mark, Not checked, exists.
20. **`appstore/metadata/review_notes.txt`:** "Pull down on the home screen to search." The Home search uses the default placement, which the reading-view spec says is at the bottom on iOS 26 (**UNVERIFIED** on device).

### 5.2 Code Does, Docs Don't Mention (or Barely)

1. **Raw text on the verse screen and in share.** The verse screen and the share card/text show translations raw: the leading verse numbers ("2.47 ...") and the "There is no such translation" placeholders stay (`TranslationView.swift:62`, `ShareCardView.swift:45`, `VerseDetailView.swift:301`). Stripping and filtering apply only to the reading view, Favorites and chapter search.
2. **Share's language** is `defaultLanguage`, not the verse screen's local English/Hindi switch (`VerseDetailView.swift:286`). Share sends only the image; the text goes only when rendering fails.
3. **The verse screen's English/Hindi switch** is per-visit and unsaved; it resets on every verse. Tapping an author chip *does* save that author app-wide. Saving a non-offered translator (Ramanuja, Abhinav Gupta, Shankaracharya) leaves the reading view on its default.
4. **Romanize** on the verse screen flips the app-wide setting, which also affects the reading view, search scope and share.
5. **Home search:**
   - matches all 12 translation pairs, including the placeholders and commentary-length texts;
   - uses the untrimmed query (`ChapterListView.swift:22`);
   - names no author in the snippet.
6. **Favorites** sort resets to Recent on every visit. Removing a favorite has no confirmation or undo.
7. **Home and the verse screen** have no navigation title.
8. **The Learn button appears asynchronously**, after the device check on first view.
9. **Learn edge bug:**
   - If the locale check fails at open, the screen shows "Learn isn't available on this device." with "Try Again".
   - Try Again sets "checking" and returns at once, because no listener exists. The spinner then stays forever (`LessonModel.swift:68-71, 85, 117-120`).
   - Reachable only when the per-launch cached check said yes but a later check says no.
10. **Calibration failure** leaves "Getting ready…" disabled until the lesson is closed (`LessonModel.swift:134-137`). This is intended, per the message.
11. **The lesson's "Not checked" note** is shown once ever, then hidden for good (`learnSeenNotCheckedNote`). Architecture 6.1 lists the key; the specs don't describe this one-time behavior.
12. **Lesson discards a take on "inactive"** (Control Center, Notification Center), not just background.
13. **The chapter's word clock is skipped in the background.** The lit word catches up on return (`ChapterPlayer.swift:279-280`).
14. **The reading view's place isn't saved while playing**, except via the recited verse. Hand scrolling during playback doesn't move the saved place.
15. **Settings has no labels for VoiceOver** on the transliteration switch and the font slider.
16. **Chapter `translation` and the data `metadata`** are decoded but never shown. chant_data `skip` isn't decoded.

### 5.3 Docs That Match the Code

Checked and confirmed:
- the 8 offered translators and the defaults;
- the 2-character, 300 ms search;
- the 7 speeds, `playbackSpeed`, the 2-second Previous rule;
- `followAlong` default on, 0.35 s, Reduce Motion;
- background playback with lock-screen controls;
- session activated on play;
- calls and headphones pausing playback;
- the stop rules (1.5 s, 4 s, none in Memory);
- the 0.6, 0.7 and 2-part scorer constants;
- the Learn gate (iOS 27, hi-IN, `learn` flag);
- the mic and speech usage strings (pbxproj:335-336);
- the storage keys in architecture 6.1 (except the iPad font default).

---

## 6. UNVERIFIED Items

- Home search bar placement on iOS 26 and 27 (default `.searchable` placement).
- How VoiceOver reads Settings' unlabeled switch and slider.
- Whether the onboarding cover follows Dusk's dark scheme. It uses system colors; the root sets the scheme on the NavigationStack.
- Whether the lock-screen scrubber is draggable. There is no change-position command, so most likely not.
- Share sheet presentation on iPad.
- Word-lighting coverage in the Roman letters. My Python approximation is 637 of 701 verses; the spec's count is 5,580 of 6,304 words. `ReadingLogicTests` was not run.
- Whether `UINavigationBar.appearance()` changes repaint bars already on screen when the theme changes. Each screen also sets `toolbarBackground`, which likely covers it.
- Whether Swift's `contains` applies canonical equivalence for Devanagari search (parity nuance in 4.22).
