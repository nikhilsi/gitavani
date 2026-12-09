# Breaker Pass: cf4250b (iOS fixes from the Dec 8 inventory, plus doc corrections)

Reviewed Dec 8, 2026, read only. Every changed file was read in full around the change, with its callers: LessonModel and LessonView, ChantListener (iOS and Android), SettingsView, FontSizeView, ChapterListView, ReadingLogic, WalkThroughTests, the two docs and the CHANGELOG. Data claims were checked with Python against data/gita_data.json and data/chant_data.json (the iOS and Android copies of chant_data.json are byte-identical to data/).

Verified and not reported: the Learn retry is correct for the path it targets. `supportedLocale()` is not cached (ChantListener.swift:77-80; only `deviceCanLearn()` caches), so Try Again really checks again. A Close during the retry's locale or model check is respected (`closed` is checked after each await, LessonModel.swift:73, 97). Lesson mode stays on from `open()` to `close()`, and a retry with a listener present behaves exactly as before. `.labelsHidden()` keeps the Toggle's label for VoiceOver, with no visual change. Every search path on Home now uses the trimmed text (results, snippet, "No results"), and the onDisappear rule already trimmed. "dharma" matches 43 verses and "dharma " 21. The data has 11 translators in 12 translator and language pairs. Both new UI tests would fail without the fix. No em dash or double hyphen in any added line. The tips, the VoiceOver 1 s delay, the iOS 10 s finish, the Android 5 s watchdog, the BG2.47 JSON sample, the 693 and 680 counts, the chapter names in the Home diagram, the iPad default of 22, the commentary order (Hindi, English, Sanskrit) and the 15 Help items all match the code and data.

Counts: 0 high, 2 medium, 10 low.

## 1. Medium: the Learn spec now says the language and model checks have no timeout; Android has a 10 s one

**Evidence.**
- docs/chant-coach-spec.md:141 (new): "The language and model checks have no timeout." The States table covers both platforms (the same cell names Android's watchdog).
- android/GitaVani/app/src/main/java/com/nikhilsi/gitavani/learn/ChantListener.kt:128-132: `suspend fun modelState(): ModelState = withTimeoutOrNull(10_000) { supportCheck() } ?: ModelState.NOT_ANSWERING`, commented "The check gives up after 10 s."
- android/.../ui/learn/LessonState.kt:126-127: NOT_ANSWERING shows "This device's speech recognition isn't answering. Try again in a minute, or restart the device."
- docs/android-architecture.md:138: "The language check gives up after 10 s."
- The source finding was iOS only: docs/reviews/2026-12-08-ios-parity-target.md:911 ("No timeout exists on the locale or model checks", citing ChantListener.swift). The commit widened it to both platforms and deleted the sentence that was true for Android ("A language check that doesn't answer in 10 s says so").

**Why it matters.** This spec feeds the Android 1.2 port. Read as written, it tells the porter the Pixel 8a protection doesn't exist or isn't wanted. It now also contradicts docs/android-architecture.md.

**Fix.** "On iOS the language and model checks have no timeout. On Android the model check gives up after 10 s and says the device's speech recognition isn't answering." Related, not introduced here: with no timeout on iOS, a hung `supportedLocale()` or `AssetInventory.status` still leaves the spinner up for good, with Close the only way out. Worth one line in the spec as a known gap, or a timeout like Android's.

## 2. Medium: the trailing-space UI test can read a stale count and fail falsely

**Evidence.** ios/GitaVani/GitaVaniUITests/WalkThroughTests.swift:186-188:
```swift
search.typeText("dharma")
XCTAssertTrue(resultCount.waitForExistence(timeout: 5), "the search counts its results")
let without = resultCount.label
```
`waitForExistence` returns at once if any count row exists. Home searches 300 ms after the last keystroke (ChapterListView.swift:201-208). If typing pauses past 300 ms anywhere after the second letter (keyboard warm-up, a Simulator hitch), a prefix's count is on screen when `typeText` returns, and `without` captures it before the final search lands. The prefixes give different counts: "dh" 470, "dha" 279, "dhar" 69, "dharm" 48, against 43 for "dharma". The test then compares "43 results" (after the space, with the fix) to the stale label and fails. It can't pass falsely (no prefix gives 21), so this is a flake, not a hole. The sister test sleeps after typing (line 158); this one sleeps only after the space. A second, smaller risk: the space can trigger autocorrect on the search field. It passed on the iPhone 17, so "dharma" is in the lexicon there.

**Fix.** Wait for the count to settle on the expected value, and assert it both times, which also pins the data:
```swift
let count43 = app.staticTexts["43 results"]
XCTAssertTrue(count43.waitForExistence(timeout: 5))
search.typeText(" ")
sleep(1)
XCTAssertTrue(count43.exists, "a trailing space doesn't change the results")
```
Or `sleep(1)` before reading `without`.

## 3. Low: two quick Try Again taps can leave an orphaned listener and a calibration that Close can't stop

**Evidence.** LessonModel.swift:123-130 and 71-80. `retrySetup()` checks `listener == nil` before awaiting `supportedLocale()`. Two Try Again tasks (LessonView.swift:80 starts an unstructured `Task` per tap; the button goes away only once the first task has run and the view redraws) both see nil, both make a `ChantListener`, and the second overwrites the first without `close()`. Both then run `continueSetup()` to `.ready`, and `startCalibration()` runs twice. `calibration` holds only the second task, so `close()` (line 84) can't cancel the first. That one keeps transcribing the reciter's recording after the lesson is gone, through the orphaned listener. Before this commit the download-failure retry could already run `continueSetup()` twice. The commit adds the orphaned listener.

**Fix.** At the top of `retrySetup()`: `guard case .failed = setup else { return }`. Or in `makeListener()`, after the await: `if listener != nil { return true }`.

## 4. Low: VoiceOver now hears the Transliteration and Font Size names twice, and the slider's two "A"s

**Evidence.** SettingsView.swift:40-56. The row has three VoiceOver stops: Text "Transliteration", Text "Show romanized Sanskrit text", then the switch "Transliteration, switch button, on, Shows romanized Sanskrit text." The name and the description are each read twice. FontSizeView.swift:9-26: the heading "Font Size", then "A", then the slider "Font Size, 18 points", then "A", then "Preview text at 18pt". The two size glyphs aren't hidden.

**Fix.** Make the visible texts the Toggle's own label and drop `.labelsHidden()` and the hint: `Toggle(isOn:) { VStack { Text("Transliteration"); Text("Show romanized Sanskrit text") } }`. That gives one stop, "Transliteration, Show romanized Sanskrit text, switch button, on". Put `.accessibilityHidden(true)` on the two "A" texts. The new test still finds `app.switches["Transliteration"]` if the label begins with that word. Check by hand that it does.

## 5. Low: the headphones row reads as both platforms, but Android 1.2 pauses Learn's reciter

**Evidence.** docs/chant-coach-spec.md:136 (new): "The reciter keeps playing on the new route." That holds on iOS (AudioService.swift:53-60 skips the pause in lesson mode). docs/android-1.2-spec.md:121-127: Learn's reciter runs on the verse player's ExoPlayer with `setHandleAudioBecomingNoisy(true)`, and "It pauses ... when headphones come out."

**Fix.** "On iOS the reciter keeps playing on the new route; on Android it pauses when headphones come out (android-1.2-spec 6.1)." Or settle on one behavior in both specs.

## 6. Low: Scoring rule 3 was edited to match the code but still leaves out the gap cost

**Evidence.** docs/chant-coach-spec.md:183: "Weighted edit distance ... Dropping or adding "a" or "h" costs 0.3." ChantScorer.swift:12 sets `gapOpen = 1.0`, and lines 96-103 use affine gaps. A single dropped "a" costs 1.3, more than a consonant swap (1.0). An extra heard letter inside the line charges half its cost plus half the gap to the letter before it (lines 140-150). Rule 2 (line 182) also leaves out x and ksh to ks, and the IAST folds that run first (ṛ to ri, then ri to r). The commit touched line 183 to "match the code", so this was the moment to say it.

**Fix.** "Affine-gap alignment: a vowel for a vowel costs 0.5, any other swap 1; an unheard or extra letter costs 0.3 for a or h, else 1, plus 1 to open each run. Extra letters inside the line count half. Speech before and after the line is free." Point to scripts/chant_scorer.py as the reference.

## 7. Low: "Next line, which becomes Next after the last line" is off by one step

**Evidence.** docs/chant-coach-spec.md:102. LessonView.swift:364-368: the button reads "Next Line" only while more lines follow. On the last line itself it already reads "Next".

**Fix.** "Next line, or Next on the last line and after it; hidden on the final step."

## 8. Low: the 8.1 field notes are "as built" but not quite the data

**Evidence.** docs/chant-coach-spec.md:231: "`audio` ... or null." None of the 1,572 lines has a null `audio`. When timings are missing the script leaves the key out rather than writing null (scripts/build_chant_data.py:413-416), and the Swift model is optional (ChantData.swift:25). Line 232: "`skip`: stretches that aren't practiced ... the iOS app doesn't read it." The stretches are seconds in the recording (BG2.47's are empty; 35 verses have some, for example [[17.96, 40.7]]). Android doesn't read `skip` either (android/.../model/ChantData.kt has no such field). Line 228 says 693 verses, line 236 "About 692".

**Fix.** "`audio`: [start, end] in seconds; left out when a verse has no timings (none in the current data)." "`skip`: [start, end] stretches in seconds; neither app reads it." Make 8.2 say 693.

## 9. Low: architecture.md still says pull-down search, and the diagram puts the field in the list

**Evidence.** docs/architecture.md:688, decisions table: "Native iOS pull-down search". The commit took "pull-down" out of the diagram (line 325) and section 4.1 but left this row. Line 325 also keeps the search field between the cover and Continue Reading. `.searchable` with the default placement (ChapterListView.swift:189) puts the field in the system's bar area, not in a list row, so it never sits under the cover. The file also keeps 17 em dashes in old lines (the settings table's two Bookmark rows and the view tree's notes, among others). That's not new, but the commit retitled the doc to remove one.

**Fix.** Line 688: ".searchable (system placement on Home, always shown in a chapter), 300 ms debounce". Move the search line above the cover in the diagram, under the bar. Clear the remaining em dashes in a docs pass.

## 10. Low: Android got the scholars fix but not the search trim

**Evidence.** The commit edits AboutScreen.kt and OnboardingScreen.kt. Android Home and chapter search still match the untrimmed text: ChapterListScreen.kt:83-91 (`isSearching` trims; `val query = debouncedText.lowercase()` doesn't) and ChapterDetailScreen.kt:80-88, the same. docs/android-1.2-spec.md:326 says "Trim it on both platforms." On the Android build that's out now, "dharma " still finds 21.

**Fix.** Either the two one-line trims now, alongside the strings already changed, or a line in the CHANGELOG and spec 14 saying Android's trim waits for 1.2.

## 11. Low: "12 scholars" survives where a porter or reader will see it

**Evidence.**
- docs/reviews/2026-12-08-ios-parity-target.md:48 and 285 quote "12 scholars" as the iOS text Android 1.2 is built to match (lines 931-932 flag it, but the quoted target text is unchanged).
- docs/android-1.2-spec.md:173 (PT 1.1: "Fix "12 scholars" to 11 on both platforms") and 320-328 (section 14) still describe items 1 to 4 as open, with line references (`LessonModel.swift:68-71, 85, 117-120`) that this commit moved.
- fastlane/metadata/android/en-US/changelogs/1.txt:1: "translations from 12 scholars", user-visible on F-Droid as 1.0.0's changelog, and it has an em dash. CHANGELOG.md:126 and 283 say "12 scholars" and "12 authors" in old release entries.

**Fix.** Mark spec 14 items 1 to 4 done on iOS (and the scholars text on Android), with this commit's hash. Add a note at parity-target lines 48 and 285 that the text is now "11 scholars". Leave the historical changelogs, or make a deliberate call on fastlane 1.txt.

## 12. Low: test record and status docs lag the change

**Evidence.** The commit message says the four walk-through tests passed on the iPhone 17 Simulator only. CLAUDE.md says to test on iPhone and iPad, and CHANGELOG.md:8 still says "Both pass on an iPhone 17 and an iPad Pro 11 Simulator", for what are now four tests. CHANGELOG.md:28 files the new tests under Fixed, not under Added with the other test entries. CURRENT_STATE.md (last updated Dec 2) doesn't mention these fixes. CLAUDE.md says to update it after completing work.

**Fix.** Run the two new tests on the iPad Pro 11 Simulator and update line 8 ("all four pass on ..."). Move line 28 under Added. Add the four fixes under "Testing setup from AmritBani (#728)" or a new line in CURRENT_STATE.md.

---

## Answers (Dec 8, 2026)

| # | Answer |
|---|---|
| 1 | Fixed: the Learn spec now says the language and model checks have no timeout on iOS, and that Android's model check gives up after 10 s. |
| 2 | Fixed: the test waits 2 s after typing before it reads the count, past the 300 ms search wait. |
| 3 | Fixed: Try Again does nothing while a check is already running, and a new calibration cancels any old one. |
| 4 | Fixed: the switch's label is now the row's title and description, so VoiceOver reads them once with the switch. The two "A" marks by the slider are hidden from VoiceOver. "Font Size" is read as the heading and as the slider's name, the usual iOS pattern for a titled control. The test matches the switch by the start of its name. |
| 5 | Answered: Android 1.2's spec (6.2.3) now turns headphone handling off during a lesson, as iOS does, so the reciter keeps playing on both. |
| 6 | Fixed: rule 3 now gives the full costs, including the 1.0 for opening a gap. |
| 7 | Fixed: "Next line while more lines remain, then Next, hidden on the final step." |
| 8 | Fixed: `audio` has no nulls (every line has one, checked against the data); `skip` is in seconds and neither app reads it; 693 in both places. |
| 9 | Fixed: the architecture doc's search row and decision table, and all 17 old em dashes. |
| 10 | Fixed: Android's Home and chapter search now trim the query too. It builds and its unit tests pass on JDK 17. |
| 11 | Answered: the parity target is a dated snapshot of the code it read, so its quotes stay. The spec's version 2 marks these fixes done. The F-Droid 1.0.0 changelog is the published note for that release and stays as it was. |
| 12 | Fixed: the four walk-through tests ran on the iPad Pro 11 Simulator too (all pass). The CHANGELOG's test entry moved under Added and names both devices, and CURRENT_STATE lists the fixes. |
