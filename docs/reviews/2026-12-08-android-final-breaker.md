# Breaker pass: Android 1.2.0, the whole app before release

**Date:** Dec 8, 2026
**Commit reviewed:** 1caab07 (steps 1 to 12 done, docs rewritten)
**Spec:** docs/android-1.2-spec.md, all of it, with sections 11 to 16 in full

The reviewer was an independent agent that hadn't seen the author's reasoning. It read every main Kotlin file, the manifests, build files, tests, scripts, workflows, fastlane metadata, the docs and the earlier breaker reports. It built the debug, release and test APKs, ran the unit tests and lint, and inspected the release APK (badging, merged manifest, dex strings, resources), the R8 mapping, and Compose, accessibility checker and Media3 bytecode. It used no device and changed nothing.

**Count:** 2 medium, 9 low, and 11 false doc claims. All 11 findings fixed; every doc claim corrected.

## Findings and answers

**1. Home's results lost their place on the way back from a result (medium). Fixed.**
Moving Home's search off the main thread (1caab07) started the results empty on every return. The list showed "No results" for a moment, and Compose's lazy list took that first layout as the place to keep, so it jumped to the top. The results now start as "not worked out yet" and show no rows until they are, so the first real layout has them. New test SearchTest.homeKeepsTheResultsScrollOnReturn: scroll the results, open one, Back; the top result stays out of view and "No results" never shows.

**2. TalkBack stopped twice on every word in Learn's parts (medium-low). Fixed.**
The part row merged its children and set one label, but it wraps the word-by-word row, which merges its own; Compose doesn't merge a child that merges. The part row now clears its children and sets the one label ("yadā, whenever, right"), as iOS reads one element.

**3. A double tap opened screens twice (low-medium). Fixed.**
Only the chapter screen and Learn ignored a second tap while a screen opened. NavGraph now has one guard for every navigation and every Back: only the screen in front, settled (RESUMED), moves. New test ReadingViewTest.doubleTapOnContinueReadingOpensOnce taps Continue Reading twice through the system's input, then checks that two Backs reach Home. Without the guard it failed: the second Back reached a second chapter screen, which opened the verse again. With it, it passes.

**4. Spec 15 and the README lacked F-Droid's pre-tag checks (low-medium). Fixed.**
Spec 15 now has a "before the tag" step: confirm F-Droid's build server runs Gradle 9.9.3 and installs compile platform 37.2; refresh fastlane's full_description.txt (still "New in 1.1") and the phone screenshots, both for Nikhil's OK, with changelogs/3.txt; run the full suite and a fresh sweep. The README's Releasing steps say the same.

**5. The release APK asked for two permissions the docs didn't list (low). Fixed.**
Media3's ExoPlayer adds ACCESS_NETWORK_STATE and WAKE_LOCK. ACCESS_NETWORK_STATE is removed in the manifest: the app plays only bundled files, and About says it makes no network calls. WAKE_LOCK stays, now used: the chapter player sets a local wake mode, so a chapter keeps the CPU awake with the screen off, as Media3 advises for background playback. The release APK's permissions are now RECORD_AUDIO, FOREGROUND_SERVICE, FOREGROUND_SERVICE_MEDIA_PLAYBACK, WAKE_LOCK and the app's own receiver permission. All chapter player tests pass after the change. Spec 6.3.9 and the architecture doc list them.

**6. The Continue Reading banner read only "Resume reading" (low). Fixed.**
The book icon's label replaced the banner's text for TalkBack. The icon has no label now, so the banner reads "Continue Reading" with the chapter and verse, and it has the button role.

**7. About's links were about 32 dp tall (low). Fixed.**
They are at least 48 dp tall now, with the button role.

**8. Every trip to the background emptied the commentary cache (low). Fixed.**
The trim callback released on UI_HIDDEN, which comes each time the app leaves the screen. It now releases on RUNNING_LOW, RUNNING_CRITICAL and BACKGROUND and up. The comment's "about one chapter on a 48 MB heap" was wrong by the code's own estimate: the cap is 8 MB, which holds the three largest chapters. The code comment, spec 5.5 and the architecture doc say so.

**9. The split task didn't check chapter numbers or counts (low). Fixed.**
The build now fails unless the verses file under exactly chapters 1 to 18 and each chapter has the number of verses its entry counts.

**10. The player bar's one-row rule used Configuration.screenHeightDp (low). Fixed.**
It now measures the window (LocalWindowInfo), as the chapter screen does since steps 7 to 9 #13. Lint has no warning left for it.

**11. Leftovers (low). Fixed.**
ChantListener's unused isPlayingTake flow is gone. Android Check now builds the UI tests (assembleDebugAndroidTest), so a compile break in them shows up in CI.

## Doc claims that were false, now corrected

- CURRENT_STATE: the Android section is rewritten for 1.2.0 (8 routes, target 37, steps 1 to 12, the reading view, the chapter player and word follow, the 142 MB APK, the Play status). The status line and the old "Android 16 target" item are updated. No em dashes left in the Android section.
- architecture.md and GitaDataService: "about one chapter" (see 8).
- architecture.md and spec 6.3.9: the permission list (see 5).
- Spec 6.3: the speed belongs to the app; each load applies the saved speed.
- README: the test table lists ReadingLogicDeviceTest and the new tests; 55 tests in 10 classes.
- CLAUDE.md: the assets hold audio/ and now_playing.png.
- Spec 15: the F-Droid check the steps 1-2 answer referred to now exists (see 4).

## Checked and found sound by the reviewer

- CI's unsigned build from android/GitaVani/app is green at 1caab07; the local release build is signed.
- The APK reports versionCode 3, versionName 1.2.0, target 37. release.yml fires only on vX.Y.Z tags and stops before publishing if the tag doesn't match versionName.
- Debug hooks' strings, ListenerSelfTestActivity and every test library are absent from the release APK.
- R8 keeps the model serializers and enum names, the window themes, the notification icon and the FileProvider paths.
- The FileProvider isn't exported; PlaybackService gives outside controllers only play, pause, next, previous, stop and the read commands.
- The two players can't play at once; rotation and fold touch neither.
- Home, the chapter, the verse and Learn restore after process death.
- Preference keys and types match 1.0 and 1.1, so updates keep settings, favorites and the reading place.
- Nothing on the device reads the 36 MB file; out-of-memory paths are caught.
- Earlier breaker fixes hold.

## Tests after the fixes

Unit tests and lint pass. All 55 UI tests pass on the Android 17 emulator, the accessibility checks among them. On the Android 8 emulator the 53 earlier tests pass, and the two new ones pass in their classes. The release APK is 142.4 MB.
