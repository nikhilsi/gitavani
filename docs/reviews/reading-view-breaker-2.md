# Breaker Pass 2: Background Playback and Word Follow

**Scope:** commits c9d6661 (word times), 813f738 (background playback, word follow, fixes for the first pass), 4cc5fb8 (Help and em dashes), 8016bef (1.2 build 9), Dec 1, 2026  
**Breaker:** independent agent (Opus), read-only on the repo. It ran an instrumented copy (logging and test hooks only) on the iPhone 18 Pro iOS 27.2 simulator, compiled ReadingLogic against all 701 verses, and reran the word timing script from the cached transcripts.  
**Answers:** Claude Code, Dec 1, 2026. Checked at the source before answering: C1 and C2 in the code (the player's clock right after an item ends, and `pause()` never publishing), C6 and C7 in the data (2.72's spans and word times, the closing words after each chapter's last verse), and C11 by rerunning the script with a counter.

Result: no blockers, 2 major, 7 minor, 5 nits. Fixed in 4f91f5b except where the answer says otherwise.

---

| ID | Severity | Finding (short) | Answer |
|----|----------|-----------------|--------|
| C1 | Major | After each automatic verse change the lock screen got the old verse's end time, so its clock sat at the end all through background listening. | **Fixed.** The elapsed time comes from the verse's own item, not the player. |
| C2 | Major | Pause never updated the lock screen. | **Fixed.** `pause()` publishes: rate 0, the button turns to Play. |
| C3 | Minor | No verse length on the lock screen after Play, Next or Previous. | **Fixed.** The length is read from the file, then published. |
| C4 | Minor | With B13's fix, "0.25x" ran off the edge into Previous at the largest text size. | **Fixed.** The speed label's text stops growing at the first accessibility size. |
| C5 | Minor | Lock screen commands claimed success with nothing loaded, and couldn't pause the verse screen's single verse in the background. | **Fixed.** The commands are disabled when no chapter is loaded. The verse screen's single verse pauses when the app leaves the screen, as it did before 1.2. |
| C6 | Minor | The last verse's last word stayed lit through the chapter's closing words (22 to 39 s). | **Fixed.** Nothing lights after a line's end plus 0.75 s. Tested. |
| C7 | Minor | Word 1 always started at Learn's line start, sometimes seconds before the reciter reached it (BG2.72, BG10.42). | **Fixed.** Word 1 starts where it was heard when that's later. Nothing lights between the line's start and its first word. Data regenerated. |
| C8 | Minor | Back from a verse opened in search saved that verse while the page went back to the verse before search. | **Fixed.** Nothing saves while searching. When search closes, the verse opened is the place to return to, saved with screen "chapter". |
| C9 | Minor | App Store review notes still describe 1.1, but the build declares background audio (guideline 2.5.4). | **To do with Nikhil's OK on the text:** a line saying how to hear it play on with the phone locked. |
| C10 | Nit | Help: Follow isn't mentioned; "stops when you leave the chapter" misses search and opening a verse; "above Play" is "beside" in landscape; Favorites says "any verse"; the share card's Roman letters depend on the setting. | **To do with Nikhil's OK on the text.** |
| C11 | Nit | "95% of words heard" couldn't be reproduced. The script never counted it. | **Fixed and corrected.** The script counts and prints it: 85.6% of the words in timed lines were placed where they were heard. The 95% (in c9d6661's message and the spec) came from a count that let two words share one heard word. The spec and CHANGELOG now give the right figures, and the one-word lines are counted apart. |
| C12 | Nit | The word was worked out ten times a second with the phone locked. | **Fixed.** Not while the app is in the background. |
| C13 | Nit | At accessibility sizes a long verse can push the lit word below the player bar. | **Accepted.** Follow pins the verse's top; the reader can scroll. Scrolling to the line inside a verse would need ids per line. |
| C14 | Nit | `ownsSession` was set even when activation failed; a media services reset wasn't handled. | **Fixed.** Set only on success. A reset unloads and drops the player; the next Play builds a new one. |

## What the Breaker Found Sound

Background playback advancing verses with another app in front, the merged Info.plist, the redraw scope of a new word (one verse), the clock observer's lifetime, the interruption handler, word_times.json against chant_data.json (every time in order and inside its line; the script reproduces the file byte for byte), all 6,304 timed words lighting in the Sanskrit and all 5,580 in the Roman letters matching their words, contrast of the lit word in all four themes, and the first pass's fixes B1, B3 and B4 by run and the rest by code or tests.

## What It Could Not Test

The real lock screen and Control Center, AirPods and headphone buttons, calls and Siri (Nikhil checked these on his iPhone: "yes. works"), rotation and iPad split view, Learn, iOS 17 and 18, and narrower phones for C4.
