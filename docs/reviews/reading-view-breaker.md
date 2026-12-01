# Breaker Pass: Reading View and Listen Along

**Scope:** commits 29dcb31 (the reading view) and de4d550 (listen and read along), Dec 1, 2026  
**Breaker:** independent agent (Opus), read-only on the repo. It drove an instrumented copy of the app in the iOS 27.2 and 26.3 simulators with timed steps and logs, and scanned gita_data.json.  
**Answers:** Claude Code, Dec 1, 2026. Checked at the source before answering: B8 and B9 in the data (four placeholder entries; BG18.45 carries 5.10's text for seven of the eight translators), and B1, B2 and B3 reproduced in the simulator before and after the fix.

Result: no blockers, 3 major, 10 minor, 7 nits. Fixed in 813f738 except where the answer says otherwise.

---

| ID | Severity | Finding (short) | Answer |
|----|----------|-----------------|--------|
| B1 | Major | Continue Reading to the verse screen pushed two screens at once. The chapter underneath never saw the verse screen come or go, so the saved screen flipped to "chapter" and Back landed on the old verse. | **Fixed.** Continue pushes the chapter with `openVerse`. The chapter opens the verse itself, as a tap does. Checked: Continue to 3.10, two swipes, Back lands on 3.12 with screen "chapter". |
| B2 | Major | After a text size, letters or translator change, the page showed other verses while the bar and the saved place kept the old one. | **Fixed.** Those changes, a width change and a return from another screen put the reader's verse back at the top (`reanchor`). Checked with a system text size change on 2.40. |
| B3 | Major | Closing search didn't return to the verse. | **Fixed.** The scroll binding goes nil when search opens, so the view keeps the last place it named (`lastTop`). It returns there once the header is back. Checked on 2.30. |
| B4 | Minor | New results opened at the old scroll position. | **Fixed.** Results start at the first match. |
| B5 | Minor | "Play from This Verse" still played during search. | **Fixed.** The menu item is hidden and the action does nothing while searching, and nothing saves then. |
| B6 | Minor | A chapter that played to its end still started at verse 1 on a later visit. | **Fixed.** Unloading clears it. |
| B7 | Minor, product call | Swiping on the verse screen into the next chapter, then Back, moved the place backwards. | **Fixed.** The further place is kept. |
| B8 | Minor | Four placeholder entries ("There is no such translation for this sloka.") showed as text. | **Fixed.** They count as missing, so the next translator shows with its name. Tested. |
| B9 | Minor (data) | BG18.45 carries BG5.10's text for every translator but Prabhupada. | **Fixed in the reading view.** Text numbered for another verse counts as missing, so 18.45 shows Prabhupada (in Hindi, his English with its label). Tested on every verse and translator. The source data is unchanged. The verse screen still shows those entries as the source has them. |
| B10 | Nit | Ramsukhdas's BG18.2 opens with a byline. | **Fixed.** The byline goes, then the verse number. |
| B11 | Minor | The share card used the first translation in data order, not the verse screen's translator. | **Fixed.** It uses the same default rule. |
| B12 | Minor | iPad multiple windows would share one player. | **Accepted.** Multiple windows were possible before this change too, and sharing one player there is rare. Written down here. |
| B13 | Minor | "0.25x" wrapped onto three lines at the largest text size. | **Fixed.** One line, fixed size. |
| B14 | Nit | Play was about 41 points tall at the smallest text size. | **Fixed.** At least 44 points. |
| B15 | Nit | The player could give up an audio session it never took. | **Fixed.** It deactivates only a session it activated. |
| B16 | Nit | Previous's 2 seconds were media time, so 8 seconds at 0.25x. | **Fixed.** Listening time: media time over the speed. |
| B17 | Nit | One end observer per verse played built up until the next load. | **Fixed.** Each finished verse's observer goes. |
| B18 | Nit | Back after tapping a lower verse saved the tapped verse, not the top one. | **Accepted.** The verse the reader opened is where they were. |
| B19 | Nit | Follow lacked the toggle trait. | **Fixed.** |
| B20 | Minor | Docs and Help the change made wrong. | **Fixed** in 4cc5fb8 (Help) and the docs commit that follows it. |

## What the Breaker Found Sound

The translation rules and fallbacks against every verse, every contrast pair, speed through pause and resume, Next and Previous before Play, the chapter's end, the idle timer, unloading on search, a tap, Settings and Back, search staying at the top on iOS 26.3 and 27.2, and every API's iOS 17 availability.

## What It Could Not Test

Calls, AirPods, the lock screen and other apps' audio (checked since on Nikhil's iPhone: "yes. works"), Learn (no Learn button in the simulator), VoiceOver speech, rotation and iPad multiple windows, iOS 17 and 18 (no runtime installed), and chapter 18's scrolling on a device.
