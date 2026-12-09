# Breaker pass: Android 1.2 steps 5 and 6, and the UI tests

**Date:** Dec 8, 2026
**Commits:** 470a56f (step 5, the verse player), 3ea848b (UI tests), 74ff297 (step 6, the chapter player)
**Spec:** docs/android-1.2-spec.md sections 6, 12.2 and 12.5

The reviewer was an independent agent that hadn't seen the author's reasoning. It read every changed file in full with the files they touch, checked Media3 1.11.1, Compose and JUnit behavior in decompiled library bytecode, and built the app, its unit tests, lint and the UI test APK. It touched no device. The answers were checked on the Android 8 and Android 17 emulators: 23 UI tests pass on both.

**Count:** 5 medium, 9 low. 13 fixed, 1 answered.

## Findings and answers

**1. A chapter that ended was remembered forever (medium). Fixed.**
`unload()` returned before clearing it on an empty player, and `load()` cleared it only for the same chapter. So after chapter 2 played to its end, a later visit always started at verse 1. iOS clears it on every unload and load (ChapterPlayer.swift, its breaker B6). Now Android does too, including an unload asked for before the controller connects. New test: leavingForgetsTheEndedChapter.

**2. A test claimed the not-loaded path and tested the loaded one (medium). Fixed.**
The chapter service outlives each test's activity, staying in the foreground for 10 minutes while paused. So nextBeforePlayMovesTheStart connected to the chapter the previous test left loaded. The shared ReadingProgress and the ended chapter leaked the same way. TestApp.reset() now stops and empties the chapter player through its own MediaController, clears the ended chapter, and resets the shared place. All 23 tests pass on both emulators with it.

**3. Follow scrolled again after every reconnect (medium-low). Fixed.**
It was keyed on whether this chapter was loaded, which flips on rotation, unlock and return from another app. A reader who scrolled away from a paused verse was pulled back to it. Follow now remembers the verse it last followed (saved across rotation) and scrolls only when the recited verse changes. Turning Follow on no longer scrolls either, as in PT 2.1.3.

**4. Speed's TalkBack node lost its click and disabled state (medium). Fixed.**
A clearing semantics block on TextButton's modifier sits outside the button's own clickable, so it dropped the click action and the disabled state. The button now has plain semantics (role, "Speed", "1 times"), and only the label's own text is cleared, so it's read once.

**5. Previous and Next before Play survived leaving (medium-low). Fixed.**
The chosen start was saved with the screen. On iOS that state is a paused load, and leaving unloads it. It's now cleared on opening a verse, Settings or Favorites, and on opening search. New test: leavingForAVerseForgetsTheChosenStart.

**6. The notification icon was tiny (low-medium). Fixed.**
It used the adaptive icon's monochrome layer, whose glyph fills 29% of its square. A 24 dp ic_notification at five densities, cut to the lotus glyph, replaces it. Checked in the shade's media card on the Android 17 emulator.

**7. Outside controllers kept queue, repeat, shuffle and speed commands (low). Fixed.**
They now get only play and pause, next, previous, stop, prepare and the commands that read what's playing. The platform session's actions while playing are STOP, PAUSE, SKIP_PREV, SKIP_NEXT, PLAY_PAUSE and PREPARE, plus SET_RATING, which Media3 always adds. `onAddMediaItems` refuses any id that isn't a bundled recording, instead of passing it through with no audio.

**8. The app's controller guessed Previous by ExoPlayer's rule first (low). Fixed.**
A MediaController moves its own state at once by the session's `maxSeekToPreviousPositionMs` before the service answers. PreviousRule now publishes 2,000 ms times the speed, which is the same rule in media time. The service's own handler still runs ReadingLogic's rule.

**9. An unload before the controller connected did nothing (low). Fixed.**
It's remembered and done when the controller connects.

**10. The bar said Pause during a short focus loss (low). Fixed.**
While a call rings or the assistant holds the audio, the player reports a suppression reason. The bar now shows Play then, as iOS marks itself paused, and the screen no longer stays on over silence.

**11. Follow was 36 dp wide at large text (low). Fixed.**
It's at least 48 by 48 dp now.

**12. The verse player paused 700 ms after the app left (low). Fixed.**
ProcessLifecycleOwner waits 700 ms. MainActivity's onStop now pauses it, unless the stop is a rotation (spec 6.1.3). This may also explain the single hardening "muted" entry seen once after a reinstall; that stays on the phone checks list.

**13. The tests read a device-wide "music playing" flag (low). Answered.**
With finding 2's reset, each test starts with the chapter player stopped, so the flag is GitaVani's. The chapter tests also check the bar's own labels and text.

**14. Leftovers (low). Fixed, one kept on purpose.**
The `player.bar` test tag is added (spec 10.8). `VersePlayer.pause` is now used by MainActivity. `ChapterPlayerConnection.playFrom` stays for step 7's Play from This Verse, which is next. The README and architecture doc's "audioService" and CLAUDE.md's audio line are updated. The verse player builds its ExoPlayer on the first Play, as iOS does.

Also fixed while answering: the "Verse N of M" text uses tabular digits (spec 10.4) instead of a monospace font. And the play debug hook could miss its moment after the hook rework: its flag is now Compose state, so the chapter screen sees it whenever it's set.

## Commit-message claims

- 74ff297, "All 21 pass": one of them passed through the loaded path (finding 2). 23 now pass on both emulators with a real reset.
- 74ff297, the Previous rule "for the app": the app's bar showed ExoPlayer's guess for a moment (finding 8).
- 74ff297, "other apps get no seeking": true for the scrubber, but they kept other commands (finding 7).
- 74ff297, "remembers it ended": it never forgot (finding 1).
- 74ff297, "Media3 stops the service" after the 11-minute pause: Media3 takes it out of the foreground, and Android's limits on background services stop it.

## Checked and found sound by the reviewer

PreviousRule runs for both previous commands, with no placeholder state. The default onSetMediaItems keeps the start index. Platform actions come from the notification controller, without SEEK_TO. The asset artwork loads. Stop plus clear removes the notification. The Info-frame MP3s use constant-bitrate seeking. The controller's connect and disconnect races. VersePlayer's load counter, cleanup, cancellation and release order. The leaving rule for both players. Follow's header offset. Speed saving and pitch. The manifest. ReadingProgress's locking. The UI test script.
