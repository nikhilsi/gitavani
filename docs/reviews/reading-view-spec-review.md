# Review: Reading View and Listen Along Spec

**Spec:** docs/reading-view-spec.md (draft of Dec 1, 2026, commit c55b017)  
**Reviewer:** independent agent (Opus), Dec 1, 2026. Read-only. It recomputed the numbers from the bundled JSON, the MP3s and the iOS 27.2 SDK interfaces.  
**Answers:** Claude Code, Dec 1, 2026. Checked at the source before answering: S1 (text lengths per translator and language, the alphabetical Hindi first, repeats, BG1.47 and BG12.3/12.18), S3 and S4 (every contrast pair recomputed), S12 (AudioService activates the session in init), S20 (AVPlayer.h lines 168 to 175, AVAudioProcessingSettings.h line 20), and the iOS 17 availability of `searchable(text:isPresented:placement:)`, `contextMenu` and, iOS 26 only, `searchToolbarBehavior`.

Result: 1 blocker, 2 major, 14 minor, 5 nits. All accepted except S13, where the approved design stays and the edge it found is fixed. The spec has been rewritten to match.

---

| ID | Severity | Finding (short) | Answer |
|----|----------|-----------------|--------|
| S1 | Blocker | Three "translators" carry commentary-length text. With an empty key the alphabetical rule picks Sri Shankaracharya in Hindi (up to 24,287 characters a verse). A saved key from the verse screen (Ramanuja, say) would turn the whole chapter into it. | **Accepted.** The reading view offers eight translators (D9, 4.2). Defaults are named: Prabhupada and Swami Tejomayananda (D10). Tejomayananda has the tightest Hindi text (median 147, longest 279) and no repeated entries. A saved key outside the eight reads as the default there. The verse screen keeps all twelve and uses the same defaults when the key is empty. |
| S2 | Major | On iOS 26 and 27 the chapter's search field already floats at the bottom, where the bar goes. | **Accepted.** `.navigationBarDrawer` placement, checked on 26.3 and 27.2 in step 1, with `.searchToolbarBehavior(.minimize)` as the iOS 26 fallback (4.5). The bar stays one row in compact height (5.1). |
| S3 | Major | Accent on the card color fails contrast in three themes for the bar's labels, and the 3:1 floor for its icons in Parchment. | **Accepted.** The bar sits on the background with a top divider, in `highlightBarColor` (4.54 or more in every theme). The contrast script comes over from AmritBani with these pairs (5.1, 5.3). |
| S4 | Minor | 16 pt semibold is not WCAG large text, so the verse label on the highlight needs 4.5:1. | **Accepted.** "Verse 47" is in `highlightBarColor` on the background and in primary on the highlight (4.1, 5.3). |
| S5 | Minor | Nobody can see where Play will start, and the top verse is fuzzy near the end of a chapter. | **Accepted.** "Verse N of M" always shows the verse Play starts from or the one playing. Long press gives "Play from This Verse" (5.1, 5.2). |
| S6 | Minor | Edges left open: Previous on verse 1, Play after the end, the highlight while paused, Next and Previous before Play. | **Accepted.** All four are defined in 5.2. After the end the place goes back to verse 1. |
| S7 | Minor | Chapter search matches all twelve translations, but each verse now shows one, so most hits hide the word. Also: the bar above the keyboard, and where Cancel lands. | **Accepted.** Search looks at what is shown. Opening the field hides the bar and stops playback (`isPresented`, iOS 17). Cancel returns to the verse (4.5). |
| S8 | Minor, simpler | A LazyVStack plus ScrollViewReader plus `scrollPosition(id:)` is three mechanisms, and AmritBani never used `scrollPosition`. | **Accepted.** One plain VStack with one `scrollPosition(id:anchor: .top)` binding and a "header" id (4.1). The longest chapter is about 28,500 characters with the eight translators. Chapter 18's scrolling is checked on the iPhone. |
| S9 | Minor, simpler | ScreenAwake's tokens guard against two readers overlapping, which can't happen here. | **Accepted.** The player sets `isIdleTimerDisabled` itself (5.7). |
| S10 | Minor | `@State var player = ChapterPlayer()` would build a player and observers on every view rebuild. | **Accepted.** One ChapterPlayer owned by GitaVaniApp, with `load` and `unload`, and an init that does no audio work (5.6). |
| S11 | Minor | A periodic time observer would redraw the bar ten times a second, and AmritBani's speed Picker worked fine (the spec's reason was wrong). Other risks: reused items, a late interruption end after backgrounding, the session left inactive, notifications off the main thread. | **Accepted.** `currentTime()` is read on tap. Rows get `isCurrent`. Items are always fresh. Background clears "was playing". The session activates on play. Observers on the main queue. The speed menu uses AmritBani's Picker (5.1, 5.2, 5.6, 5.7). |
| S12 | Minor | AudioService activates a non-mixable session at launch, so opening GitaVani stops other apps' audio. | **Accepted.** Activated on play, deactivated with `.notifyOthersOnDeactivation` on stop, for the chapter player, verse Play and Learn (5.7). |
| S13 | Minor, product call | `lastReadScreen` adds a field, an old-install rule and an edge with a cancelled swipe back. Option: Continue always opens the chapter. | **Not taken; edge fixed.** Returning to the screen you were on is in Nikhil's approved plan, and his rule is to reach the reader's mode fast (D11). The reading view saves "chapter" only on the reader's own scrolling, on playback and on a return from the verse screen. The cancelled swipe edge is written down and accepted: the result is one tap from the verse (4.6). |
| S14 | Minor | The chooser's language is app-wide, the verse screen's isn't. | **Accepted, simpler.** One `Menu` with English and Hindi sections. One tap sets the language and the translator. No sheet. The app-wide effect is written down (4.3). |
| S15 | Minor | Help drafts: lock and leave aren't mentioned, "Tap 1x", Learn and Roman letters overpromised, a one-sentence entry, "beautiful", and em dashes in app text. | **Accepted.** Revised in 7.1 and 7.2. Because Nikhil had approved the first drafts, the revised wording goes back to him before it's built. |
| S16 | Minor | Test plan gaps: landscape, small phones, rotation, a Dynamic Type change while playing, Hindi with an empty key, a verse screen swiped into the next chapter, a cancelled swipe, AirPods. | **Accepted.** All added to section 10. |
| S17 | Minor | The spec named and quoted a tester in a public repo. | **Accepted.** Fixed forward: the spec says "a tester". The name stays in commit c55b017 (its message and that version of the file). Rewriting public history needs a force push, so it's Nikhil's call. |
| S18 | Nit | The fallback examples couldn't happen. | **Accepted.** Real ones: BG1.47 shows Dr. S. Sankaranarayan; BG12.3 and BG12.18 show Prabhupada (4.2). |
| S19 | Nit | Most translators start with the verse number, and grouped texts repeat under each verse. | **Accepted in part.** The verse's own leading number is removed. Group numbers stay, since they say the text covers several verses. Showing a group once is out of scope (4.2, 13). |
| S20 | Nit | Wrong reasons for `.timeDomain` and `defaultRate`; two destinations for one view; "today's verse screen". | **Accepted.** Reasons corrected from the SDK headers (5.5). One `ChapterPlace(chapter:verse: Int?)` (6). "the verse screen" throughout. |
| S21 | Nit | VoiceOver order and IAST, "1x" spoken as "one x", no tap affordance, scrolling after a plain Back. | **Accepted.** Verse label, translation, Sanskrit; Roman left out; value "1 times"; a chevron after the label; scroll on return only if the verse changed (4.1, 4.4, 5.1, 9). |
| S22 | Nit | Tests against the real data need their own decoder. | **Accepted.** ReadingLogic takes plain values. The tests decode gita_data.json with their own Decodable via #filePath (8). |

---

## Outside the Spec

The reviewer noted that AudioService (the verse screen's Play) has no interruption, headphone or background handling, so its button can say Pause over silence. **Accepted** into 5.7: it's a few lines in the same file this change already touches for S12.

## What the Reviewer Checked and Found Correct

Translation coverage (Prabhupada 700 of 701; BG1.47 the gap; no Hindi for BG12.3 and BG12.18; English on every verse), all 701 MP3s, chapter and verse lengths, every cell of the contrast table, the project settings (no background audio mode, MainActor default isolation, synchronized folders so new files need no project edits, minimum iOS 17), the SDK availability of every named API, the safe deletion of VerseListRowView, the Help mismatches, and every AmritBani reference.

## What It Could Not Check

Runtime behavior: scroll position reporting, onAppear after a pop, search placement on iOS 26 and 27, the gap between queued verses, behavior after suspension, AirPods and VoiceOver pronunciation. These are spec section 12 and get checked in build steps 1 and 2.
