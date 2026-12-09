# Review: GitaVani Android 1.2 spec

**Reviewed:** Dec 8, 2026, against `docs/android-1.2-spec.md` at 01d47db.
**Inputs checked:** the parity target (PT), the code review (CR), the platform research (RS), the iOS code (`ChapterPlayer.swift`, `ChapterDetailView.swift`, `PlayerBarView.swift`, `ReadingVerseView.swift`, `AudioService.swift`, `VerseDetailView.swift`, `ChapterListView.swift`, `GitaDataService.swift`, `ReadingLogic.swift`, read in full), the Android code (build files, manifest, CI, `MainActivity`, `NavGraph`, `AudioService`, `GitaDataService`, models, `ChantListener`, `LessonState`, `VerseDetailScreen`, read in full), the data files and the data scripts.

**Local checks run (nothing in the repo changed):**
- Groovy's JSON classes from the Gradle distribution on this Mac, run against `data/gita_data.json` (finding 11).
- Python over the data: core and per-chapter commentary sizes, longest translations (findings 11, 14, 19).
- The 701 MP3 headers: all constant bitrate with a LAME "Info" frame, so Media3 clipping and seeking are exact. No finding there.
- `java -version` on Android Studio's bundled runtime: OpenJDK 25.0.4.1 (finding 15).
- `sdkmanager` listing: API 26 arm64 images exist, so the API 26 emulator is possible on Apple Silicon.

**Count:** 1 high, 21 medium, 19 low. Findings are grouped by area, not by severity.

---

## Audio and lifecycle

### 1. Nothing says how "leaving a screen" is detected, and the obvious Compose ways stop playback on rotation, fold and background
- **Severity:** high
- **Spec:** 6.2.3, 7.5.2, 7.1.5, 7.1.9, 4.4.3
- **Problem:** The spec copies iOS's rules: the chapter player unloads on leaving the chapter "in any direction", and verse audio stops on leaving the verse screen "by any route". iOS does this in `onDisappear`, which does not fire on rotation, Split View or the app going to the background. On Android the two obvious ways to write it are both wrong:
  - `DisposableEffect`/`onDispose` fires when the activity is recreated, which happens on every rotation, fold, unfold and resize. Playback would stop on rotation. That breaks 7.1.9 and Play's April 2027 foldable rule (4.4.3: "keep state, playback included, across rotation, fold and resize").
  - A lifecycle `ON_STOP` observer on the back stack entry fires when the app goes to the background and when the screen locks. The chapter player would unload the moment the phone locks, which kills the release's main feature. It also fires on rotation.
  - The current Learn screen already has this exact bug: `LessonScreen.kt:108` discards a take on `ON_STOP`, which rotation triggers (CR 15).
  - A wrapper around the top bar's back arrow misses system back and predictive back, which pop through NavHost (CR defect a).
- **Evidence:** `ios/.../ChapterDetailView.swift:212` (`.onDisappear { chapterPlayer.unload() }`); `VerseDetailView.swift:168-171`; `android/.../ui/learn/LessonScreen.kt:108`; CR 3a, CR 15. Google's own advice is that the reliable signal for a popped destination is the destination ViewModel's `onCleared()`: https://developer.android.com/guide/navigation/navigation-event/handle-back
- **Fix:** Name the mechanism in the spec. "Leaving" means the current navigation destination changes away from the screen (an observer on `navController.currentBackStackEntryFlow`, or the back stack entry's ViewModel `onCleared()` for pops), never composition disposal and never `ON_STOP`. Then add to the done-when of steps 4 and 6: rotate, fold and resize while playing, and lock the phone while playing; playback continues in all of them. Learn's take discard uses `ON_STOP` only when `isChangingConfigurations` is false (7.6.4).

### 2. The verse player will resume by itself after a call; iOS does not
- **Severity:** medium
- **Spec:** 6.1.1, 6.1.2
- **Problem:** 6.1.1 says the verse player pauses when another app takes focus (a call), as iOS does. 6.1.2 then says to use "ExoPlayer's own handling". On a transient loss (a call is one), ExoPlayer keeps `playWhenReady` true, suppresses playback, and resumes when focus comes back. iOS's verse player pauses with no automatic resume. The two lines contradict each other, and a builder following 6.1.2 ships a parity gap. The chapter player's rule (6.2.8, resume only if it was playing) does match ExoPlayer's default.
- **Evidence:** PT 2.1.1 ("with no automatic resume"); `ios/.../AudioService.swift:45-52`. Media3: "Reason why playback is suppressed even though getPlayWhenReady is true": https://developer.android.com/reference/androidx/media3/common/Player.PlaybackSuppressionReason
- **Fix:** For the verse player only, when the suppression reason becomes `PLAYBACK_SUPPRESSION_REASON_TRANSIENT_AUDIO_FOCUS_LOSS`, call `pause()`. Read finding 3 before choosing, because the two interact.

### 3. Content type "speech" means every notification sound pauses the recitation
- **Severity:** medium
- **Spec:** 6.1.2 (and 6.2.8 by extension)
- **Problem:** Android does not auto-duck apps that play `CONTENT_TYPE_SPEECH`. A notification sound (a chat message, an email) then pauses the chapter player for the length of the sound. With finding 2's fix, the same sound would pause the verse player for good. iOS mixes notification sounds over playback; neither player stops. The recitation is chanted, and iOS uses the plain `.playback` category, not spoken audio.
- **Evidence:** "Automatic ducking is not performed when the user is listening to speech content" and the speech exceptions to Android 12's fade-out: https://developer.android.com/media/optimize/audio-focus ; `ios/.../AudioService.swift:21-29`.
- **Fix:** Use `CONTENT_TYPE_MUSIC` for both players, so the system ducks for notification sounds and only real transient losses (calls) pause. Then finding 2's fix affects only calls. If the owner prefers speech, write down that notification sounds will pause playback and list it in section 13.

### 4. The lock screen's and headset's Previous will not follow the 2-second listening rule
- **Severity:** medium
- **Spec:** 6.2.2, 6.2.7
- **Problem:** On iOS, the lock screen's previous-track command runs the same rule as the in-app button: restart the verse after more than 2 s of listening (media time divided by speed), else go back a verse. Media3's session maps the system's Previous to `Player.seekToPrevious()`, which uses ExoPlayer's fixed media-time cutoff (`getMaxSeekToPreviousPosition()`, a builder default). That cutoff is in media time, not listening time, so it cannot match at 0.25x or 2x even if set to 2000 ms. The spec says nothing, so two builders will build two behaviors.
- **Evidence:** PT 2.1.5 ("previous track (the Previous rule)"); `ios/.../ChapterPlayer.swift:93-106, 380-393`; `ReadingLogic.swift:276-278`. Media3 cutoff API: https://developer.android.com/reference/androidx/media3/exoplayer/ExoPlayer
- **Fix:** In the service, wrap the ExoPlayer in a `ForwardingSimpleBasePlayer` (or `ForwardingPlayer`) whose previous handling calls `ReadingLogic.previousIndex` with the listened time. The player bar's Previous goes through the same path. Add a test: Previous from the notification at 0.5x after 3 s of media time (1.5 s of listening) goes back a verse.

### 5. "Remove the seek commands" will remove Next and Previous, or break the app's own restart
- **Severity:** medium
- **Spec:** 6.2.7
- **Problem:** In Media3, Next and Previous are seek commands (`COMMAND_SEEK_TO_NEXT`, `COMMAND_SEEK_TO_PREVIOUS` and their `_MEDIA_ITEM` forms). Read literally, the line removes the lock screen's Next and Previous. Read as "the session's available commands", it also takes `COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM` away from the app's own `MediaController`, which needs a seek to 0 to restart the current verse (the Previous rule).
- **Evidence:** The Media3 guide restricts commands per controller with `session.isMediaNotificationController(controller)` in `onConnectAsync`: https://developer.android.com/media/media3/session/background-playback
- **Fix:** Say exactly: for the media notification controller (and other external controllers), remove `COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM`, `COMMAND_SEEK_BACK` and `COMMAND_SEEK_FORWARD`, and keep play, pause, next and previous. The app's own controller keeps the default commands. Next turns off on the last verse by itself, because Media3 drops `COMMAND_SEEK_TO_NEXT` when there is no next item.

### 6. Tapping the notification has no defined target, and the activity's launch mode can stack a second app
- **Severity:** medium
- **Spec:** 6.2.7
- **Problem:** The spec doesn't set a session activity. Without one the notification tap may do nothing. With a plain explicit intent to `MainActivity`, which has the default `standard` launch mode, the tap can start a second `MainActivity` on top of the task. That second activity has its own activity-scoped `GitaViewModel`, so it loads the data a second time and opens on Home while the chapter plays underneath.
- **Evidence:** `android/.../AndroidManifest.xml:22-30` (no `launchMode`); `MainActivity.kt:38` (activity-scoped ViewModel). API: https://developer.android.com/reference/androidx/media3/session/MediaSession.Builder
- **Fix:** Call `setSessionActivity` with a PendingIntent built from the launcher intent (`packageManager.getLaunchIntentForPackage`), which brings the existing task to the front. Or make `MainActivity` `singleTop`. Add a check: play a chapter, go Home on the phone, tap the notification, and confirm you land on the same chapter screen with one activity in `adb shell dumpsys activity activities`.

### 7. When the task is swiped away, playback keeps going with no chapter screen to return to
- **Severity:** medium
- **Spec:** 6.2.10, 6.2.3
- **Problem:** The spec adopts Media3's default: if playing, the service keeps running after the task is swiped away. The activity, its controller and the reading view are gone. Reopening from the launcher lands on Home with the chapter still playing, no player bar, and the "unload on leaving the chapter" rule unable to fire. On iOS, swiping the app away kills the process and stops audio.
- **Evidence:** "By default, the service is left running if playback is ongoing", with `pauseAllPlayersAndStopSelf()` offered as the alternative: https://developer.android.com/media/media3/session/background-playback
- **Fix:** Override `onTaskRemoved` to call `pauseAllPlayersAndStopSelf()`. That matches iOS and keeps the rule "the chapter player only plays while its chapter screen exists". If the owner wants Media3's default, the spec must say what Home shows while a chapter plays and how the reader stops it.

### 8. Who owns the controller, the "ended" state, the place and the speed is not specified
- **Severity:** medium
- **Spec:** 6.2 (all), 6.2.6, 6.2.2
- **Problem:** On iOS one app-owned `ChapterPlayer` holds everything. Splitting it into a service and a `MediaController` leaves several questions open, and builders will answer them differently:
  - Where the controller lives (activity, activity ViewModel, chapter screen), and when it is built and released. `buildAsync()` is asynchronous, so a Play tap before it connects is dropped unless handled.
  - Where "this chapter played to its end" is kept. If the UI keeps it and the controller is released while the app is in the background, the UI never hears the end, and the next Play starts at the verse on screen instead of verse 1 (PT 2.1.2).
  - Who saves the reading place while the phone is locked (6.2.6). If the UI does it, nothing is saved during background listening, and Continue Reading goes back to where the reader locked the phone.
  - Who applies the saved `playbackSpeed` when the service and player are created again.
- **Evidence:** `ios/.../ChapterPlayer.swift:17-18, 206-210` (ended chapter); `ChapterDetailView.swift:331-336` (place saving); PT 2.1.2, 2.5.
- **Fix:** Decide and write down: the controller lives in an activity-scoped holder, connected in `onStart` and released in `onStop`, and controls are disabled until it connects. The service owns the ended chapter (exposed as session extras, or a small in-process object both sides read), place saving while loaded (a `Player.Listener` in the service writing `ReadingProgress`), and the speed (read from prefs in `onCreate`).

### 9. "Unload" is not defined in Media3 terms, and stepping before Play posts a notification
- **Severity:** medium
- **Spec:** 6.2.2, 6.2.3
- **Problem:** Media3 shows the notification as soon as the player has media items. `stop()` alone keeps the items, so the notification, with its Play button, stays after the reader leaves the chapter. Pressing it would play the chapter in the background from Home. Separately, "Next before the first Play loads the target paused" would put media items in the player, so a notification and lock-screen controls appear before anything has played. iOS sets up its remote commands on the first Play.
- **Evidence:** "The notification is created as soon as the Player has MediaItem instances... To immediately remove the notification, you must call Player.release() or clear the playlist using Player.clearMediaItems()": https://developer.android.com/media/media3/session/background-playback ; `ios/.../ChapterPlayer.swift:176-184` (remote commands set up in `resume`).
- **Fix:** Define unload as `stop()` then `clearMediaItems()`. Decide whether a "loaded, never played" state lives only in the UI until the first Play (closest to iOS), or accept the early notification and list it in section 13.

### 10. The verse player's states are not specified for end, error and Learn
- **Severity:** medium
- **Spec:** 6.1.1, 6.1.3
- **Problem:** Several Media3 behaviors differ from `AVAudioPlayer`, and the spec covers none of them:
  - **End of verse.** `play()` in `STATE_ENDED` does nothing. iOS resets to "not playing" at the end, so the next tap starts over. The toggle has to treat ended as not loaded.
  - **Reciter pauses.** Learn's reciter shares this player. With noisy handling on, unplugging headphones pauses the reciter mid-line, and a stretch that "returns when it ends or is stopped" never returns. Learn's "Hear the Verse" then stays on "Stop". iOS skips the headphone pause in lesson mode.
  - **Hardening.** In `set-enable-hardening throw` mode, playback writes fail persistently. A verse still playing in the ~700 ms before the `ProcessLifecycleOwner` pause lands can put ExoPlayer into an error state, and the next Play then needs `prepare()` again.
- **Evidence:** `ios/.../AudioService.swift:57` (`!self.lessonMode`), `179-184` (end resets); `android/.../MainActivity.kt:42-44` (pause via `ProcessLifecycleOwner`); hardening page: https://developer.android.com/about/versions/17/changes/bg-audio
- **Fix:**
  - At `STATE_ENDED` or on an error, the verse player resets to not loaded: `stop()` plus `clearMediaItems()`, which also releases focus.
  - A stretch returns on end, on stop, or on any pause.
  - Turn off noisy handling while a lesson is open, as iOS does.
  - Pause on the activity's `ON_STOP` when `isChangingConfigurations` is false, not on the delayed process-level stop.

## Data split

### 11. Groovy's JSON writer escapes every non-ASCII character, nearly doubling the generated assets
- **Severity:** medium
- **Spec:** 5.2
- **Problem:** `groovy.json.JsonOutput.toJson` writes Devanagari as `\uXXXX`. I ran Gradle's own Groovy JSON classes on this Mac:
  - `JsonOutput.toJson([s: "कर्म é"])` gives `{"s":"कर्म é"}`.
  - The core file goes from 5.10 MB to 7.05 MB. The 18 commentary files go from 31.1 MB to 58.0 MB in total, and chapter 18's from 3.77 MB to 7.1 MB.
  - Every parse on the phone has more to read and unescape, which works against the memory and start-up goals in 5.5.
  - Serializing the whole file at once ran out of memory at a 192 MB heap. Gradle's 2 GB is enough, but writing per chapter is safer.
- **Evidence:** the local run above, Groovy 3.0.22 from `~/.gradle/wrapper/dists/gradle-8.11.1`. Gradle 9 ships Groovy 4, which has the same default.
- **Fix:** Write with `JsonGenerator.Options().disableUnicodeEscaping().build()`. Add to the task's output check that the files contain no `\u09` sequences, and print the output sizes.

### 12. The task's wiring into AGP 9, its configuration-cache safety and its path are unspecified
- **Severity:** medium
- **Spec:** 5.2, 4.5.3
- **Problem:** "A Gradle task generates the assets into the build folder" leaves the hard parts open:
  - AGP 9 removed the old variant API (`applicationVariants`, `mergeAssets` hooks) that most online examples use.
  - Adding a build directory to `sourceSets.main.assets` plus `preBuild.dependsOn` tends to fail Gradle's implicit-dependency check, for example in the lint tasks that `assembleRelease` runs.
  - Gradle 9 prompts to turn on the configuration cache. A `doLast` that touches `project` breaks under it.
  - The path to `data/` isn't given. The Gradle root is `android/GitaVani`, so the folder is `../../data` from the root project and `../../../data` from the app module.
- **Evidence:** AGP 9 removed the old variant API in favor of `androidComponents`: https://developer.android.com/build/releases/agp-9-0-0-release-notes and https://developer.android.com/build/releases/gradle-plugin-roadmap . The configuration cache is "the preferred mode" in Gradle 9: https://docs.gradle.org/9.0.0/release-notes.html
- **Fix:** Specify:
  - a typed task class (abstract `DefaultTask` with `@InputFiles` and `@OutputDirectory` properties, no `Project` access at execution);
  - registered with `tasks.register`;
  - wired with `androidComponents { onVariants { it.sources.assets?.addGeneratedSourceDirectory(task, SplitData::outputDir) } }`;
  - inputs from `rootProject.layout.projectDirectory.dir("../../data")`.

  Add to step 2's done-when: `./gradlew assembleRelease lint` passes with `org.gradle.configuration-cache=true`.

### 13. Two data scripts still write and check the Android asset copy that 5.1 deletes
- **Severity:** medium
- **Spec:** 5.1, 5.6
- **Problem:** 5.6 updates only `build_word_timings.py`. But `build_chant_data.py` copies `chant_data.json` into `android/.../assets/` on every run, and `validate_gita_data.py` fails with "app copy missing" when that file is gone. After the split, the next run of the chant script puts a stale copy back next to the generated one. The result is either a duplicate-asset merge error or a silently wrong file, depending on merge order.
- **Evidence:** `scripts/build_chant_data.py:41-44, 495-498`; `scripts/validate_gita_data.py:694-695, 755-757`.
- **Fix:** Add both scripts to 5.6: remove the Android path from `APP_COPIES` and from the validator's `copies`. Update the CLAUDE.md project tree, which still lists `gita_data.json` under the Android assets.

### 14. On-demand commentary loading leaves the model, thread, loading state and cache open
- **Severity:** medium
- **Spec:** 5.3, 5.4
- **Problem:** Four gaps:
  - **Model.** `Verse.commentaries` is a non-optional field (`model/Verse.kt:13`). Decoding a core file without that key fails unless the model changes.
  - **Thread and loading state.** "Loads the first time a verse in that chapter opens" doesn't say on which thread, or what the commentary section shows meanwhile. The pager composes the next page during a swipe, so crossing into chapter 2 (3.4 MB) or chapter 18 (3.8 MB) parses on the main thread unless stated otherwise, which janks the swipe. Showing "no commentaries" while loading makes the section disappear and then pop in.
  - **Failure.** Nothing says what shows when a chapter file fails to load.
  - **Cache size.** The cache is unbounded. A reader who swipes through the book ends up holding every commentary (12.4M characters, about 25 MB of strings), which is most of what the split was meant to save. RS 3 notes Android 18 adds soft memory limits for `mediaPlayback` processes without UI.
- **Evidence:** `android/.../model/Verse.kt:13`; sizes from Python over `data/gita_data.json`; CR 2.1; RS 3.
- **Fix:**
  - Drop `commentaries` from the core model, or give it a default.
  - Load commentary on `Dispatchers.IO`.
  - Show a fixed-height placeholder while loading, and PT 1.4's "No commentary available for this language." on failure.
  - Keep at most the current and one neighboring chapter (an `LruCache` of 2 or 3), and clear it in `onTrimMemory`.

  Search, share, Favorites, word follow and Learn read no commentary. I checked PT 3.1 and grepped the Android code: only `CommentarySection` and `VerseDetailScreen` use it. So the split is safe for them.

## Platform and build

### 15. "Java toolchain 17" will fail on this Mac, and the research's runtime version is out of date
- **Severity:** medium
- **Spec:** 4.2.2, 4.2.7, 4.3
- **Problem:** The only JDK on this Mac is Android Studio's bundled runtime, and it is now OpenJDK 25.0.4.1, not the 21.0.9 RS 6 recorded. A Gradle toolchain block (`kotlin { jvmToolchain(17) }` or `java { toolchain { ... } }`) asks Gradle to find a JDK 17. Without a provisioning plugin it fails at step 1. CI runs Gradle on JDK 17 (`release.yml:21`). Studio may also write `gradle/gradle-daemon-jvm.properties` asking for a JDK that CI doesn't have.
- **Evidence:** `java -version` on `/Applications/Android Studio.app/Contents/jbr` printed `openjdk version "25.0.4.1"`; RS 2 ("JDK 17 minimum"); RS 6.
- **Fix:** Reword 4.2.2: set bytecode target 17 (`compileOptions` source and target 17, and Kotlin `compilerOptions.jvmTarget = JVM_17`), with no toolchain block. Run Gradle locally on the bundled runtime, and in CI on JDK 17 or 21. Don't commit a daemon-JVM criteria file. Confirm in step 1 that AGP 9.4.1, Kotlin 2.5.0 and Gradle 9.8.1 run on JDK 25.

### 16. Grapheme counting gives different answers on the CI JDK, the local JDK and older Androids
- **Severity:** medium
- **Spec:** 7.3.2, 7.5.6, 7.7.1, 8.2, 8.3
- **Problem:** `java.text.BreakIterator` counts extended grapheme clusters only from JDK 20 on. CI runs unit tests on JDK 17 and local runs use JDK 25, so a Devanagari cut test passes in one place and fails in the other. On the phone, `java.text.BreakIterator` is backed by the platform's ICU, which differs by Android version. Unicode 15.1 changed how Devanagari conjuncts cluster. The 1,500-character commentary cut and the 120-character Favorites cut apply to Hindi and Sanskrit text all the time.
- **Evidence:** JDK 20 release note "Grapheme Support in BreakIterator": https://bugs.openjdk.org/browse/JDK-8292992 ; `.github/workflows/release.yml:21` (JDK 17).
- **Fix:** Keep the cut logic in one function. Unit-test it with ASCII and Latin text only, and put any Devanagari cut checks in instrumented tests on API 37. Write down that a Devanagari cut can land a character or two apart from iOS. That is acceptable, since the cuts only decide where "..." goes.

## Screens and state

### 17. "rememberSaveable everywhere" breaks the per-verse resets, and Continue Reading needs a one-time guard
- **Severity:** medium
- **Spec:** 7.1.9, 3.3, 7.4.9
- **Problem:** Two problems:
  - **Per-verse resets.** 7.1.9 says to use `rememberSaveable` "where `remember` is used today". In a keyed `HorizontalPager`, saveable state is kept per page. The verse screen's local English and Hindi switch (`TranslationSection.kt:44`) and the commentary expansion would then come back when the reader swipes back to a verse. 3.3 and PT 1.4 say both reset on every verse.
  - **Repeated push.** Continue Reading to the verse screen pushes the verse on the chapter's first appearance. iOS guards it with `appeared`. A `LaunchedEffect(Unit)` in the chapter destination runs again every time the reader comes back from the verse, so it pushes the verse again in a loop. It also runs again after rotation.
- **Evidence:** `ios/.../ChapterDetailView.swift:251-263` (the `appeared` guard); `VerseDetailView.swift:89` (`.id(currentVerseId)`); `android/.../ui/verses/TranslationSection.kt:44`.
- **Fix:** List the states that must survive rotation: search text and open state, the summary expansion, the Favorites sort, the Learn take, the scroll position. Keep the per-verse states reset when the current page changes, not saved per page. Require a `rememberSaveable` "first appearance done" flag for the Continue Reading scroll and push.

### 18. System back with a search open is undefined, and system back skips any navigate wrapper
- **Severity:** medium
- **Spec:** 7.1.5, 7.1.6, 7.3.2, 7.4.7
- **Problem:** iOS has no system back. On Android, back with the Home search or the chapter search open could close the search or leave the screen. Leaving the chapter also unloads the player. The spec doesn't say which. Also, 7.1.6 (hide the keyboard on every navigation) will usually be written as a wrapper around `navigate` and `popBackStack`, which system back doesn't go through.
- **Evidence:** PT 4.9 and 4.10; CR defect a (system back bypassed `onBack`).
- **Fix:** Specify that the first back closes the search, using `BackHandler(enabled = searchOpen)`. In the chapter it then returns to the saved verse as Cancel does. The next back leaves. Hide the keyboard from the same destination-change observer as finding 1.

### 19. Sharing a commentary-length translation builds a bitmap tens of thousands of pixels tall
- **Severity:** medium
- **Spec:** 7.8
- **Problem:** Share uses the saved author. The verse screen's chips can save Sri Shankaracharya or Sri Ramanuja, whose "translations" run up to 35,403 and 21,005 characters. At the card's 15 pt times 3 on 1,440 px, that is roughly 600 lines and a bitmap around 1,440 by 36,000 px, about 200 MB in ARGB_8888. That is an `OutOfMemoryError` on many phones, slow to PNG-encode everywhere, and refused by some share targets. `OutOfMemoryError` is not an `Exception`, so "the text only if the image fails" won't trigger unless it is caught on purpose.
- **Evidence:** longest translations from Python over the data (Shankaracharya English 35,403, Hindi 24,287; Ramanuja 21,005); `android/.../ui/verses/ShareCardRenderer.kt:101-118` (height from the full text).
- **Fix:** Set a height cap, for example 8,000 px. Above it, share the text format (PT 2.6) instead. Catch `OutOfMemoryError` around render and encode. Add a test that shares BG2.47 with Sri Shankaracharya saved.

### 20. Coming back to an open chapter search, and the place saved when it closes, are missing
- **Severity:** low
- **Spec:** 7.4.7, 7.4.9
- **Problem:** 7.4.9 names "the three return-from-verse cases". PT 1.3 has a fourth: coming back from a verse while the chapter search is still open keeps the search open, and the verse opened becomes the place to return to when it closes. 7.4.7 also omits that closing the search saves that verse as the place with screen "chapter".
- **Evidence:** `ios/.../ChapterDetailView.swift:182-188, 264-271`; PT 1.3, 2.5.
- **Fix:** Add both to 7.4. Also write out the reading view's place rule in 7.4 instead of only in 6.2.6:
  - only the reader's own scrolling saves, not the app's scrolls;
  - nothing saves while the header is at the top or search is open;
  - while playing, only the recited verse saves.

### 21. Predictive back previews run the chapter's "appear" logic on a cancelled gesture
- **Severity:** low
- **Spec:** 7.1.5
- **Problem:** With predictive back, NavHost composes the destination underneath while the gesture is in progress. Effects keyed to the chapter appearing, such as the return-from-verse scroll, the place save and the Continue Reading push, can run during a gesture the reader then cancels. PT 4.26 flags the same edge on iOS.
- **Evidence:** PT 4.26; https://developer.android.com/guide/navigation/navigation-event/handle-back
- **Fix:** Add a manual check on the Pixel: start a back swipe from a verse opened from the reading view, cancel it, then finish one. The place, the scroll and the player state must be the same as after a single clean back.

### 22. "600 dp wide" for the font default is ambiguous on foldables and in landscape
- **Severity:** low
- **Spec:** 7.1.8, 9
- **Problem:** Two problems:
  - **Which width.** If it means the current window width, a phone first opened in landscape gets 22.
  - **When it is computed.** The current code reads the smallest width once, when `AppSettings` is built (`AppSettings.kt:16-19`). On a foldable, the default then depends on whether the phone was folded when the process started, so it can change from one launch to the next until the reader moves the slider. iOS bases it on the device type, which never changes.
- **Evidence:** `android/.../state/AppSettings.kt:16-19`; PT 2.7.
- **Fix:** Say "smallest width 600 dp or more at first launch", and save that default on first launch so it never moves afterwards.

### 23. The large-text thresholds and the "phone landscape" test are left to the builder
- **Severity:** low
- **Spec:** 10.4, 7.1.8
- **Problem:** Three gaps:
  - **Undefined.** "The speed label is capped", "Follow goes icon-only at large font scales" and the Play button's 64 pt cap (PT 1.3) have no Android numbers.
  - **Nonlinear scaling.** Android 14 and later scale large fonts nonlinearly, so iOS's accessibility1 cap doesn't map to a single number.
  - **"Phone landscape".** "In landscape on a phone" doesn't say how to tell. iOS uses compact height, which also covers a foldable's outer screen in landscape.
- **Evidence:** PT 2.9 special cases; PT 4.14, 4.23.
- **Fix:**
  - Follow goes icon-only at a font scale of 1.5 or more.
  - The speed label size stops growing at 1.5.
  - The Play icon is 48 dp scaled, capped at 64 dp.
  - The one-row player bar is used when the window height is under 480 dp.

### 24. Follow's exact 0.35 s ease-in-out is not something `LazyColumn` offers
- **Severity:** low
- **Spec:** 7.4.8
- **Problem:** `animateScrollToItem` has no duration or easing parameter. A tween over `animateScrollBy` needs the distance, which is unknown when the target item isn't laid out.
- **Fix:** Accept `animateScrollToItem` with its default animation, and `scrollToItem` when the system's animator scale is 0 (`ValueAnimator.areAnimatorsEnabled()`). Say so, so the breaker pass doesn't flag it.

### 25. Smaller parity items the spec doesn't call out
- **Severity:** low
- **Spec:** 7.2, 7.5, 10, 7.1.1
- **Problem:** Five items:
  - **Verse screen title.** The Android top bar shows "Chapter X, Verse Y" (`VerseDetailScreen.kt:100-107`). iOS has no title and shows that line as the first line of content (`VerseDetailView.swift:52-54`).
  - **Unknown verse id.** Android opens BG1.1 (`VerseDetailScreen.kt:68`, `coerceAtLeast(0)`); iOS shows "Verse not found".
  - **Onboarding timing.** iOS shows onboarding while the data loads. Android shows it only after loading (`MainActivity.kt:72-77`).
  - **Fonts.** Nothing is said about fonts: the serif "GitaVani", tabular digits for "Verse N of M", how iOS's line spacing maps to Compose `lineHeight`, or a check that italic IAST diacritics render (PT 2.9, 4.21).
  - **Keyboard insets.** Both search result lists need padding for the keyboard, or their last rows sit under it.
- **Fix:** Add one line each to 7.5, 7.2 and 10.

### 26. Learn's Android text and flow are not checked against the parity target
- **Severity:** low
- **Spec:** 7.6, 3.2
- **Problem:** 3.2 says exact strings come from PT. Learn on Android has its own setup messages ("Android is still downloading...", "This device's speech recognition isn't answering...", `LessonState.kt:122-127`), and 7.6 lists fixes only. Nothing says whether the step titles, buttons, tips and messages in PT 1.5 and 2.2 are to be matched, or that the Android text is accepted as it is.
- **Fix:** Add a Learn text sweep against PT 1.5 and 2.2 to step 3. Keep the Android-only setup states, and list them in section 13.

### 27. The lock-screen artwork can't come from the new adaptive icon
- **Severity:** low
- **Spec:** 6.2.7, 4.2.5
- **Problem:** "Artwork the app icon": once 4.2.5 adds an adaptive icon, `R.mipmap.ic_launcher` is XML on API 26 and up. Media3's bitmap loading can't decode it, so the lock screen would show no art. iOS uses a separate `NowPlayingArt` image.
- **Fix:** Bundle a square PNG (for example 512 px, the store icon) and set it as `artworkData` once, or as an `android.resource://` URI to that PNG.

### 28. Window themes don't stop the system splash flash on Android 12 and later
- **Severity:** low
- **Spec:** 7.1.3
- **Problem:** The system draws the starting window from the manifest theme before any app code runs, so a per-theme `setTheme` in `onCreate` can't recolor it. Dusk users will still see a light splash.
- **Evidence:** `SplashScreen.setSplashScreenTheme(int)`: https://developer.android.com/reference/android/window/SplashScreen
- **Fix:** When the theme changes, call `setSplashScreenTheme` (where available) with the matching splash theme, or give the manifest a neutral splash background. State which.

### 29. Manifest: the `MediaBrowserService` action is for library services
- **Severity:** low
- **Spec:** 6.2.9
- **Problem:** The Media3 guide's note says the `android.media.browse.MediaBrowserService` action is for `MediaLibraryService` compatibility. This app has no library. Declaring it advertises GitaVani as a browsable media app to clients that will then find nothing to browse.
- **Evidence:** https://developer.android.com/media/media3/session/background-playback (manifest section and note).
- **Fix:** Declare only `androidx.media3.session.MediaSessionService`. Don't add `MediaButtonReceiver` unless playback resumption is built, because the guide says it then must be implemented.

### 30. Guava futures need an awaiting helper, and the "AndroidX only" docs need a note
- **Severity:** low
- **Spec:** 4.5.1, 6.2
- **Problem:** `MediaController.Builder.buildAsync()` returns a Guava `ListenableFuture`. Awaiting it from coroutines usually pulls in `kotlinx-coroutines-guava`, which is a new non-AndroidX dependency (CLAUDE.md: "Android: Jetpack/AndroidX only"). Guava itself now ships in the app, so the README's "zero third-party dependencies" line becomes more wrong.
- **Fix:** Use `addListener` with the main executor, or AndroidX's `androidx.concurrent:concurrent-futures-ktx` `await()`. Name the choice. Note Guava (Apache-2.0, through Media3) in CLAUDE.md and the Android docs.

### 31. Section 13 misses some Android differences
- **Severity:** low
- **Spec:** 13
- **Problem:** Missing from the list:
  - The verse screen is a pager whose pages slide; iOS uses a 50 pt drag with a 0.2 s change.
  - Android 14 scales large fonts nonlinearly.
  - ExoPlayer asks for full audio focus, so another app's music paused by GitaVani won't resume when GitaVani pauses (iOS's notify-others).
  - The early notification (finding 9).
  - The swipe-away rule (finding 7).
- **Fix:** Add them, each with its reason.

## Testing

### 32. Several section 12 checks can't run as written
- **Severity:** medium
- **Spec:** 12.2, 12.3, 12.4, 4.2.4
- **Problem:** Three checks can't run as written:
  - **Accessibility checks (12.3).** They need the `androidx.compose.ui:ui-test-junit4-accessibility` artifact, which 4.2.4 doesn't list, and they run only on API 34 or later. They can't run on the API 26 emulator.
  - **Gestures and share (12.2).** A Compose UI test can't make a real edge-swipe back gesture, and can't see the system share chooser. That needs UiAutomator (or `adb shell input swipe` from the edge on a gesture-navigation emulator) and Espresso-Intents. Neither library is listed.
  - **Screenshot sweep (12.4).** It covers 4 themes, 3 font scales, 3 devices and 2 navigation modes, so it needs a scripted way to reach each screen and state. PT 0 lists the iOS debug launch arguments "so Android test hooks can mirror them", and the spec doesn't carry them over. The current app has only `openVerse` and `openLesson` (`MainActivity.kt:85-91`).
- **Evidence:** "add the ui-test-junit4-accessibility dependency... The API requires API 34+": https://developer.android.com/develop/ui/compose/accessibility/testing ; PT 0 (debug launch arguments).
- **Fix:**
  - Add `ui-test-junit4-accessibility`, `androidx.test.uiautomator` and `espresso-intents` as test-only libraries.
  - Run the accessibility checks on the API 37 images only.
  - Add debug-only intent extras that mirror the iOS flags the sweep needs: open chapter, open verse, search text, play, theme, Continue Reading.

### 33. The memory and start-up proof has no method and no pass mark
- **Severity:** low
- **Spec:** 5.5, 12.6
- **Problem:** "Measure cold start time and peak memory" names no tool and no target. An Apple Silicon emulator says little about a low-end phone's CPU time, though heap limits can be set. "Peak" memory isn't what `dumpsys meminfo` reports.
- **Fix:** Measure:
  - cold start with `adb shell am start -W`, the median of 5 runs, and the time until the data is ready from the app's own log line;
  - the Java heap after loading with `dumpsys meminfo`;
  - a pass mark: the old build and the new build on an API 26 AVD with `hw.ramSize=1024` and a small `vm.heapSize`. The new build must load and open chapter 18's commentary without an OOM.

  Record the numbers.

### 34. The audio checks need runnable steps on the emulator
- **Severity:** low
- **Spec:** 12.5
- **Problem:** The emulator images have no second media app, so "another app's audio taking focus" has no way to run as written. Headphones-out can't be simulated there; the system "becoming noisy" broadcast is protected. The hardening check has no pass mark.
- **Fix:** Use these steps:
  - **Focus.** `adb emu gsm call 5551234`, then `adb emu gsm cancel 5551234` for a call. A notification sound (finding 3) for a duck.
  - **Headset.** `adb shell input keyevent KEYCODE_MEDIA_PLAY_PAUSE` and `KEYCODE_MEDIA_NEXT`.
  - **Hardening.** With `adb shell cmd audio set-enable-hardening throw`, run:
    - chapter play, lock, pause and play from the lock screen;
    - a pause of more than 10 minutes, then play from the lock screen and from the headset key;
    - verse audio sent to the background.

    The app must not crash, and `adb shell dumpsys audio` must show no `AudioHardening` entry for the package.
  - **Long pause.** After 10 minutes paused, the service leaves the foreground and may be destroyed. Say what the reading view shows afterwards.

### 35. The 16 KB `zipalign` command is missing its alignment argument
- **Severity:** low
- **Spec:** 12.7
- **Problem:** `zipalign -c -P 16` without the alignment argument prints usage and checks nothing. RS 3 ran `zipalign -c -P 16 -v 4`.
- **Fix:** Use `zipalign -c -P 16 -v 4 <apk>`. Datastore goes away in 4.2.3, so the only native library left should be Compose's; confirm that in the same step.

## Build order

### 36. Steps are out of order, one is too big, and several tasks have no step
- **Severity:** medium
- **Spec:** 11
- **Problem:** Five problems:
  - **Order.** Step 3 includes "the share and verse-screen translator rules". Those need `ReadingLogic.verseScreenAuthor`, which step 5 ports. Either the rule is written twice, or step 3 can't be finished.
  - **Size.** Step 6 holds the playback service, the reading view, the player bar, word follow and chapter search. That is too much to verify and review as one step.
  - **Late design.** Rotation and state come in step 8, but the lifecycle design they test (finding 1) is decided in steps 4 and 6. If it is wrong it gets found four steps late.
  - **No step.** CI (4.3), the F-Droid recipe check (4.5.3, 4.5.4) and the iOS fixes (14.1 to 14.6) appear in no step. The iOS fixes include app text and VoiceOver changes that need their own build, review and TestFlight.
  - **Late tests.** "Each step ends with its tests passing" while the UI test list sits in step 9.
- **Fix:**
  - Move the ReadingLogic port before step 3.
  - Split step 6 into: 6a the service, controller and player bar with the lock screen; 6b the reading view, rows, menu and re-anchoring; 6c word follow; 6d chapter search and place saving.
  - Put rotation, lock and background checks in the done-when of 4 and 6.
  - Put CI and a clean keystore-less build in step 1.
  - Put the F-Droid recipe check in step 2.
  - Add an iOS step for section 14 with its own checks.
  - Write each step's UI tests in that step.

## Release and distribution

### 37. Developer verification may need a file in the app before the tag
- **Severity:** medium
- **Spec:** 15.3, 15.4
- **Problem:** 15.4 registers the GitHub key and F-Droid's key after 15.3 tags v1.2.0. For an app re-signed by a store such as F-Droid, Google's guide says proving ownership can require an `adi-registration.properties` snippet in `assets`, published in a version, plus the store-built APK. If that applies, it has to be in 1.2.0 before the tag. Verification for all install sources begins rolling out in January 2027 (RS 5), which is probably during or just after this release.
- **Evidence:** https://developer.android.com/developer-verification/guides/open-source-app-registration ; https://developer.android.com/blog/posts/android-developer-verification-2027
- **Fix:** Move the registration check before the tag. If the snippet is needed, add it as a normal `src/main/assets` file in step 9. Don't close the personal account until the package shows under the OmSpark account in the verification console.

### 38. The data license may be GPL-3.0, which is a decision, not a label fix
- **Severity:** low
- **Spec:** 14.5, 7.7.3
- **Problem:** The upstream repository's GitHub page declares GPL-3.0, matching `gita_data.json`'s metadata. The app says LGPL-3.0, through the Kaggle copy. If GPL-3.0 holds, the F-Droid recipe's license field, the store text and README may need more than one word changed. The About text waits on it (7.7.3), and no step owns it.
- **Evidence:** https://github.com/vedicscriptures/bhagavad-gita ("GPL-3.0 license" in the sidebar); `data/gita_data.json` `metadata.license` = "GPL-3.0".
- **Fix:** Make it an owner decision in section 16 with a deadline before step 7. List every place that has to change: About on both platforms, the store listings, F-Droid metadata, README, CLAUDE.md.

### 39. The release depends on the account transfer with no fallback
- **Severity:** low
- **Spec:** 1, 15.1, 15.3
- **Problem:** Google support's review of the transfer has no date. The spec doesn't say whether F-Droid and GitHub ship 1.2.0 while Play waits. Whether the 12-tester, 14-day closed test applies to the organization account is unconfirmed (RS 5). From April 2027 a listing update needs 3 foldable screenshots (RS 5).
- **Fix:** Say that F-Droid and GitHub ship when the build is done, and Play follows the transfer. Add a check of the organization account's production-access status as soon as the transfer completes. Take foldable screenshots in the step 9 sweep so they're ready.

### 40. F-Droid's build server toolchain is unverified
- **Severity:** low
- **Spec:** 4.5
- **Problem:** The build server has to run Gradle 9.8.1, AGP 9.4.1 and compileSdk 37 with its own Gradle wrapper handling and JDK. A version it doesn't know yet fails the F-Droid build after the tag, when it is slow to fix.
- **Fix:** In step 1, add a CI job that builds `assembleRelease` from a clean clone with no `keystore.properties`, from `android/GitaVani/app`, on the JDK F-Droid uses. Before tagging, confirm the recipe's `subdir`, its tag pattern (4.5.4), and that nothing in it removes `data/`.

### 41. The release workflow fires on any `v*` tag, including future iOS tags
- **Severity:** low
- **Spec:** 4.3, 15.3
- **Problem:** `release.yml` runs on every `v*` tag, and F-Droid's tag check may read any tag too. The repo already has both `v1.0.0` and `v1.0.0-android`. An iOS tag such as `v1.3.0` would publish an Android GitHub Release.
- **Evidence:** `.github/workflows/release.yml:3-6`; `git tag` shows `v1.0.0`, `v1.0.0-android`.
- **Fix:** Pick one Android tag pattern, and use it in the workflow trigger and the F-Droid recipe. State it in 4.5.4.

---

## Checked and found sound

- The MP3s are constant bitrate (all 701 have a LAME "Info" frame), so Media3's clipping for Learn's reciter starts exactly.
- No feature other than the verse screen reads commentaries, so moving them out of the startup file breaks nothing else.
- The API 26 arm64 emulator image exists, so the low-end and minSdk checks can run on this Mac.
- Media3 1.12.0 is still at rc01 on Google Maven, so 4.1's "1.11.1, or 1.12.0 if stable" rule is the right hedge.
- The Compose BOM 2026.12.00 still carries `material-icons-extended` (frozen at 1.7.8), so the icons dependency resolves.

---

## Answers (Dec 8, 2026)

All 41 findings are accepted. Spec version 2 (docs/android-1.2-spec.md) carries each fix. Section numbers below are version 2's.

| # | Answer |
|---|---|
| 1 | Fixed in 6.1: "leaving" is a destination change (back stack flow, plus the destination ViewModel's `onCleared()`); never `onDispose`, never `ON_STOP`. Background is the activity's `ON_STOP` with `isChangingConfigurations` false. Steps 5 and 6 check rotation, fold, resize and lock with playback going. Learn (7.6.4) uses the same rule. |
| 2 | Fixed in 6.2.1: the verse player pauses for good on a transient focus loss, by calling `pause()` on that suppression reason. |
| 3 | Fixed in section 6: content type music for both players, so notification sounds duck instead of pausing, as on iOS. |
| 4 | Fixed in 6.3, Playback 3: a `ForwardingSimpleBasePlayer` runs ReadingLogic's listening-time rule for every Previous. Test in 12.5. |
| 5 | Fixed in 6.3, Lock screen 3: the seek-in-item, seek-back and seek-forward commands are removed for outside controllers only. The app's controller keeps the defaults. |
| 6 | Fixed in 6.3, Lock screen 4: `setSessionActivity` from the launcher intent and a `singleTop` activity. Check in 12.5. |
| 7 | Fixed in 6.3, Lock screen 7: `onTaskRemoved` calls `pauseAllPlayersAndStopSelf()`, as iOS stops on swipe-away. |
| 8 | Fixed in 6.3, "Who owns what": an activity-scoped controller holder connected in `onStart` and released in `onStop`, controls disabled until it connects. The service owns the ended chapter, place saving while loaded, and the speed. |
| 9 | Fixed in 6.3, Playback 1 and 4: nothing is in the player before the first Play, so no early notification; unload is `stop()` then `clearMediaItems()`. |
| 10 | Fixed in 6.2.2 and 6.2.3: end and errors reset to not loaded; a stretch returns on end, stop or any pause; headphone handling is off during a lesson; background pause uses the activity's `ON_STOP` (6.1.3). |
| 11 | Fixed in 5.2 and 5.4: `disableUnicodeEscaping()`, one chapter at a time, and an output check for `\u09` escapes plus printed sizes. |
| 12 | Fixed in 5.2: a typed task with declared inputs and output, `tasks.register`, `androidComponents` wiring, the `../../data` path. Step 2 runs `assembleRelease lint` with the configuration cache on. |
| 13 | Fixed in 5.8: the three data scripts drop the Android copy, and CLAUDE.md's tree changes. |
| 14 | Fixed in 5.5: commentaries leave the core model; per-chapter loading on `Dispatchers.IO` with a placeholder and a failure message; an LRU cache of three chapters, cleared in `onTrimMemory`. |
| 15 | Fixed in 4.2.2: bytecode target 17, no toolchain block, no daemon-JVM file. Confirmed: Android Studio Rabbit 3's runtime is JDK 25.0.4.1, and Gradle 8.11.1 can't run on it. JDK 17 (Homebrew `openjdk@17`) is now installed for CI parity; today's project builds and passes its unit tests on it. |
| 16 | Fixed in 8.3: one cut function, English and Latin unit tests only, Devanagari checks instrumented on API 37, small drift from iOS accepted (13.11). |
| 17 | Fixed in 7.1.9: the list of what survives rotation, per-verse states reset on verse change, and a saved first-appearance flag for Continue Reading. |
| 18 | Fixed in 7.1.5 and 7.1.6: back closes an open search first; the keyboard hides on every destination change from the 6.1 observer. |
| 19 | Fixed in 7.8.4: an 8,000 px cap with the text format above it, and `OutOfMemoryError` caught. |
| 20 | Fixed in 7.4.7, 7.4.9 and 7.4.10: the fourth return case, the place saved when search closes, and the place rules written out. |
| 21 | Added to 12.6: the cancelled predictive back check. |
| 22 | Fixed in 7.1.8: smallest width at first launch, saved then. |
| 23 | Fixed in 7.1.8 and 10.5: the one-row bar under 480 dp tall; caps at font scale 1.5; Play icon 48 dp capped at 64. |
| 24 | Fixed in 7.4.8: the list's default animation, a jump when animations are off; listed in 13.7. |
| 25 | Fixed in 7.1.1, 7.1.4, 7.1.7, 7.2 and 10.4: keyboard padding, "Verse not found", no verse screen title, onboarding during load, fonts. |
| 26 | Fixed in 7.6.8: a Learn text sweep; Android's own setup states listed in 13.5. |
| 27 | Fixed in 6.3, Lock screen 2: a bundled 512 px PNG as artwork. |
| 28 | Fixed in 7.1.3: `setSplashScreenTheme` on Android 12 and later, window themes before that. |
| 29 | Fixed in 6.3, Lock screen 9: only the `MediaSessionService` action, no `MediaButtonReceiver`. |
| 30 | Fixed in 4.2.5: `addListener` on the main executor, no new library; Guava noted in CLAUDE.md and the Android docs. |
| 31 | Fixed in section 13: items 8 to 11 added. The early notification and swipe-away no longer differ from iOS, after findings 7 and 9. |
| 32 | Fixed in 4.2.4, 4.2.7 and 12.2 to 12.4: the accessibility, UiAutomator and Espresso-Intents libraries, accessibility checks on API 37 only, debug test hooks. |
| 33 | Fixed in 5.7: method and pass mark. |
| 34 | Fixed in 12.5 and 6.3, Lock screen 8: runnable emulator steps, the hardening pass mark, the long pause. |
| 35 | Fixed in 12.8: `zipalign -c -P 16 -v 4`, and Compose's library the only native one. |
| 36 | Fixed in section 11: ReadingLogic before the screens, the chapter work split into steps 6 to 9, lifecycle checks in steps 5 and 6, CI and the clean build in step 1, the F-Droid check in step 2, tests written in each step. The iOS fixes were done Dec 8 (section 14). |
| 37 | Fixed in 15.1: the verification check moves before the tag; the personal account closes only once the package shows under OmSpark. |
| 38 | Moved to section 16 as Nikhil's decision, with every place that changes. |
| 39 | Fixed in section 1 and 15.3: F-Droid and GitHub ship when the build is done; production access is checked as soon as the transfer completes; foldable shots come from the sweep. |
| 40 | Fixed in 4.3.1 and 4.5.5: a clean unsigned CI build from F-Droid's subfolder. The recipe was read on Dec 8 (4.5.1). |
| 41 | Fixed in 4.3.2 and 4.5.4: Android tags are `vX.Y.Z`, the workflow fires on that pattern only and checks it matches `versionName`; iOS uses no `v` tags. |
