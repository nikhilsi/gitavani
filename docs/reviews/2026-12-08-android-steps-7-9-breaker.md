# Breaker pass: Android 1.2 steps 7 to 9

**Date:** Dec 8, 2026
**Commits:** 82cf5e7 (step 7, the reading view), ba115af (step 8, word follow), 6189a8e (step 9, chapter search tests)
**Spec:** docs/android-1.2-spec.md sections 6.4, 7.1, 7.4, 10 and 12.2

The reviewer was an independent agent that hadn't seen the author's reasoning. It read every changed file in full with what they depend on and the iOS originals. It confirmed Compose, Navigation and Lifecycle behavior in library bytecode and built the app, its unit tests, lint and the UI test APK. It touched no device. The answers were checked on the Android 8 and Android 17 emulators.

**Count:** 4 medium, 9 low. 12 fixed, 1 answered.

## Findings and answers

**1. Search jumped back to the first match on every return (medium). Fixed.**
The scroll to the first match ran on every fresh composition, and the chapter is recomposed on Back from a result, on rotation and on return from Settings. It now remembers the query it last scrolled for (saved) and scrolls only for a new one. New test: backFromAResultKeepsTheResultsScroll.

**2. The lit word was stale while paused (medium). Fixed.**
Next or Previous while paused kept the old verse's word on the new verse, a restart of the same verse kept it, and after a rotation a paused verse showed none. The word is now cleared and read once on every change of verse, playing state, connection, or a Previous or Next tap, then polled only while playing.

**3. TalkBack, keyboard and mouse scrolling never saved the place (medium). Fixed.**
Only a drag marked a scroll as the reader's. The verse at the top is now also saved when the reader leaves the screen (on pause), with the same rules: not the header, not during search, not while a verse plays. App scrolls save nothing, as before. Spec 7.4.10 says so now.

**4. Next and Previous before Play didn't follow or save (medium, parity). Fixed.**
On iOS they make a paused load, which is the place and which Follow brings to the top. Now the chosen start is saved with screen "chapter" and Follow scrolls to it. New test: nextBeforePlaySavesThePlace.

**5. Every row read "Not selected" (medium-low, TalkBack). Fixed.**
Compose reads any node with a Selected property and no Tab role as checkable. Only the current row sets it now, and rows have the button role, as iOS's button trait.

**6. Continue Reading jumped after the screen showed (low-medium). Fixed in part.**
The list now starts at Continue Reading's verse (initialFirstVisibleItemIndex), so there's no header-then-jump. The verse screen still opens on top with the normal push transition: Navigation Compose sets transitions per destination, and a special case for this one push isn't worth the code.

**7. TalkBack read "Double tap to Opens the verse." (low). Fixed.**
The click labels are "open the verse" and "choose a translator".

**8. Follow didn't scroll to the same verse after an unload (low). Fixed.**
The last followed verse is forgotten when the chapter unloads.

**9. The resume handler could read stale state (low). Fixed.**
Its body is read through rememberUpdatedState.

**10. Tests that couldn't fail (low). Fixed or answered.**
- closingReturnsToTheVerseFromBefore now moves the place elsewhere while searching, so only closing the search can save the verse.
- searchLooksOnlyAtWhatIsShown now waits for 2.3, which has no "uvāca", to drop out.
- longPressPlaysFromThatVerse: answered. It also waits for music to play, which only Play from This Verse can start there.
- ReadingLogicTest now counts words with the app's own function (ReadingLogic.wordCount, which the reading view uses) and asserts iOS's figures exactly: 6,304 timed words, all lit in the Sanskrit, 5,580 in the Roman letters.

**11. Line heights were tighter than iOS (low, parity). Fixed.**
Spec 10.4 read iOS's line spacing as font size plus spacing. iOS adds the spacing to the font's natural height. Latin text is now about 1.2 times its size plus iOS's spacing, and the Sanskrit keeps Devanagari's natural height. The same rule applies to the verse screen's translation and commentary.

**12. A fast double tap could push two verse screens (low). Fixed.**
Opening a verse, Settings or Favorites from the chapter does nothing until the screen is resumed again.

**13. A lint warning on screenWidthDp (low). Fixed.**
The re-anchoring key reads the window's width from LocalWindowInfo.

## Commit-message claims

- 82cf5e7, "each row reads as one item with iOS's label": the other rows also read "Not selected" (finding 5).
- 82cf5e7, "first match on each query": it also jumped on every return (finding 1).
- 82cf5e7, "only the reader's own drags save": true to the code, narrower than the spec (finding 3).
- ba115af, "Paused, the word stays": not after Next, Previous or a rotation (finding 2).
- ba115af, the ReadingLogicTest coverage claim: the counts printed were right, but only the Sanskrit share was asserted, with a different word split (finding 10).
- 6189a8e, "closing it ... saves it": the test's save check couldn't fail (finding 10).

## Checked and found sound by the reviewer

savePlace's guards and the playing check. itemIndex and startIndex with and without the header, during search and with the "none" row. The appeared, away and openedVerseId flags across rotation, process death, the background and returns. Continue Reading pushing once. The BackHandler. Matching per PT 2.3. The word count against Swift's split, litRange and the AnnotatedString bounds. Only the current row recomposing per word. repeatOnLifecycle on the entry's lifecycle. timing() against iOS. The WordTimes serializer under R8. The translation menu's one tap and semantics. Follow's animation scale. The re-anchoring keys. 517f38e's iOS change.
