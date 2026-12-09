# Breaker pass: Android 1.2 steps 1 and 2

**Date:** Dec 8, 2026
**Commits:** 1ffaa93, e468487, 8bb972a, f2f1806 (step 1, toolchain and CI) and d30e155 (step 2, data split)
**Spec:** docs/android-1.2-spec.md sections 4, 5 and 11

Every changed file was read in full, with its callers. Builds ran in a clean export of d30e155 (`git archive`) in the session scratchpad, with no keystore.properties, from android/GitaVani/app (F-Droid's subdir), on Homebrew's JDK 17 and on Android Studio's JDK 25. The split output was checked against data/gita_data.json with Python. No tracked file was edited and no device or emulator was touched. Line numbers are for HEAD (a0567f6), which changes none of the reviewed code except two lines added to app/build.gradle.kts.

**Count:** 2 medium in code, 1 medium in docs, 10 low.

## 1. The commentary count check can never fail (medium)

**Evidence.** `SplitGitaData.kt:56` counts commentaries over `verses`. `:68` counts them again over the same verses grouped by chapter, not over what was serialized (`byVerse`, `:66-69`). The two sums are equal by construction. Two verses with the same id collapse in the `LinkedHashMap`, and the first one's commentaries vanish from the file while the check passes.

Reproduced in the scratch copy: I gave BG1.2 the id BG1.1 and ran `:app:splitGitaData`. Result: BUILD SUCCESSFUL, with the log line "701 verses, 11189 commentaries". But commentary/1.json held 46 verses and 625 commentaries; chapter 1 has 47 verses. Spec 5.4 requires "the same number of commentaries out as in", and d30e155 and spec 5.7 both cite 11,189 as a checked number.

**Fix.** Count what is written: the sum of the `byVerse` values' sizes, or reparse each written file. Check `byVerse.size == chapterVerses.size` (unique ids) and that the chapter keys are exactly 1 to 18.

## 2. Parallel, uncancellable parses of the same chapter (medium)

**Evidence.** `GitaDataService.kt:100-117` checks the cache, then loads on `Dispatchers.IO` with no record of loads already running. `VerseDetailScreen.kt:170` starts a `produceState` for every page it composes. Suppose a page is composed while the chapter's first load is still running: a swipe target, a quick Next tap, or a page the pager prefetches. Each such page starts another full parse of the same file. `decodeFromStream` blocks and never checks for cancellation, so pages that leave composition still parse to the end. Chapter 18's file is 3.77 MB and chapter 2's is 3.41 MB. Each extra copy is several MB of live strings at the peak. That lands on the 48 MB-heap phone this step targets, exactly where it needs headroom. The last `put` wins, so readers still see the right result. The cost is CPU and peak memory.

**Fix.** Load each chapter once. Keep a map of loads in flight (`ConcurrentHashMap<Int, Deferred<Map<String, List<Commentary>>>>`, started with `async` in a service scope and awaited by callers), or a `Mutex` per chapter that re-checks the cache. Drop the entry when the load finishes or fails.

## 3. The memory guard doesn't watch the limit that caused the crash (low)

**Evidence.**
- `LruCache(3)` counts entries, not bytes (`GitaDataService.kt:48`). Chapters 18, 2 and 3 are 9.5 MB of UTF-8 together. Spec 5.7 reports 14 to 20 MB of heap on the Android 8 emulator after opening 18.66, so with one chapter loaded. Nothing was measured with three large chapters cached.
- `onTrimMemory` frees the cache only at `level >= TRIM_MEMORY_BACKGROUND` (`GitaViewModel.kt:42`). On API 26 to 33, a foreground app gets RUNNING_MODERATE, RUNNING_LOW and RUNNING_CRITICAL (5, 10, 15), and the code ignores all three. API 34 and later don't send those levels at all. More basically, trim callbacks report the device's RAM pressure, not the 48 MB per-app Java heap limit that caused the crash. They don't fire as the heap fills.
- The `OutOfMemoryError` catch at `:112` covers only the IO thread. Suppose a parse takes the heap to its limit: the allocation that fails may be on the main thread (composition, text layout), and the app still crashes.

**Fix.** Size the cache from `ActivityManager.memoryClass`: an `LruCache` in bytes, with `sizeOf` returning the file length, or one chapter when `memoryClass` is small. On API below 34, release at any level except UI_HIDDEN. Then measure the 48 MB emulator after opening a verse in chapter 2, then chapter 3, then chapter 18.

## 4. Running out of memory in the optional word data fails the whole load (low)

**Evidence.** `GitaDataService.kt:69-74` catches only `Exception` around chant_data.json, which is meant to be optional (the comment there says so, and so does spec 5.5). An `OutOfMemoryError` there skips that catch, reaches `:81`, and shows the error screen, though the core data loaded. Also, `chapters` and `verses` are set at `:61-62`, before the indexes and `isLoaded`. A failure in between leaves them filled (about 5 MB) behind the error screen. Today the UI reads only `isLoading` and `loadError`, so nothing uses the partial state.

**Fix.** In the optional block, also catch `OutOfMemoryError` and fall back to `emptyMap()`. Build everything into locals and assign the fields only once all of it succeeded.

## 5. Loading and failure states (low)

**Evidence.**
- `produceState` starts at Loading on every composition (`VerseDetailScreen.kt:170`), even when the chapter is cached. So every page change shows one frame of the empty 160 dp box before the commentary.
- Failed (`VerseDetailScreen.kt:318-322`) shows the line with no "Commentary" heading, not italic, at the reader's font size. iOS shows its fallback (`CommentaryView.swift:117-121`, PT 1.4) under the heading, in subheadline, italic. `CommentarySection.kt:186-191` already has the styled version. After a transient failure (out of memory), the line also claims the language has no commentary, which isn't true.
- The Loading box has no semantics, so TalkBack announces nothing.

**Fix.** Seed `initialValue` from a cache lookup that doesn't suspend. For Failed, show the heading plus the iOS-styled line. A separate line for a load failure is Nikhil's call.

## 6. CI doesn't build the way spec 4.3 and 11 require (low)

**Evidence.**
- `android-check.yml:37-42` runs `./gradlew :app:assembleRelease` from android/GitaVani. Spec 4.3.1 (SR 40) asks for the build to run "from the same subfolder F-Droid uses", android/GitaVani/app. I ran it from app/ and it passes, so the guard is missing but nothing is broken.
- No build turns the configuration cache on. gradle.properties doesn't set it, the workflows don't ask for it, and every local run prints "Consider enabling configuration cache". Spec 11 step 2 (SR 12) requires `assembleRelease lint` to pass with it on. It passes today: my run stored the entry, and the next run reused it. Nothing keeps it that way.

**Fix.** In android-check.yml, set `working-directory: android/GitaVani/app` and run `../gradlew assembleRelease`. Add `org.gradle.configuration-cache=true` to gradle.properties, or turn it on in CI only.

## 7. CI leftovers (low)

**Evidence.**
- Every Android Check run carries the annotation "Node.js 20 is deprecated. The following actions target Node.js 20 ...: gradle/actions/setup-gradle@v4" (run 48204758192, for d30e155). 8bb972a moved checkout and setup-java to v5 for that reason but left setup-gradle at v4 in both workflows (`android-check.yml:31`, `release.yml:34`).
- release.yml builds and publishes with no unit tests or lint, and Android Check doesn't run on tags. A tag on a commit whose check failed still publishes.

**Fix.** Move to `gradle/actions/setup-gradle@v5`, and watch `softprops/action-gh-release@v2` on the first tag run. Add `testDebugUnitTest lintDebug` before the release build in release.yml.

## 8. F-Droid must know Gradle 9.9.3 (low, not verified)

**Evidence.** F-Droid builds with fdroidserver's gradlew-fdroid. It can only download the Gradle version named in gradle-wrapper.properties if it has that version's checksum. 9.9.3 is the newest stable (f2f1806). I couldn't fetch fdroidserver's current list to confirm it's there. Spec 4.5.5 accepts that such a failure would show up only after the tag.

**Fix.** Before tagging v1.2.0, check that gradlew-fdroid lists 9.9.3, and that their build server can install platform android-37.2. If not, wait or pin a version it lists.

## 9. CLAUDE.md and CURRENT_STATE.md contradict the new build (medium)

**Evidence.**
- CLAUDE.md:255 says "push a `v*` tag to build + publish", and :182 says "release.yml # Android release on v* tag push". release.yml:8 now fires only on vX.Y.Z, and the job fails unless the tag equals versionName. The last Android release used `v1.0.0-android`. A session that follows CLAUDE.md with a tag like that now skips the release workflow without a word.
- CLAUDE.md:258 says "Bump versionCode/versionName in `build.gradle.kts`, tag, push". It should say the tag is `v` plus versionName.
- CLAUDE.md's project tree (:179-182) has no buildSrc/ and no android-check.yml.
- CURRENT_STATE.md:161 says "Gradle 8.11.1" and :162 says "35.6 MB JSON parsed on Dispatchers.IO", under What's Done (Android). That's just below the line saying steps 1 and 2 are done.

**Fix.** Update those lines.

## 10. The spec contradicts itself and the build (low)

**Evidence.**
- 4.2.2 (line 76) says "Step 1 confirms AGP 9.4.1, Kotlin 2.5.0 and Gradle 9.8.1 run on both". 4.1 and the code are on 9.5.3 and 9.9.3.
- 4.3 (line 86) puts the on-push job in release.yml. It lives in android-check.yml.
- 5.5 says startup loads word_times.json. GitaDataService doesn't read it, so the asset ships unused until word follow.
- 5.7 asked for `adb shell am start -W` cold starts, the median of 5. The results table has none. Its rows also mix two measures. The Pixel 8a row is "process start to data loaded" (about 1.6 s). The emulator's "data ready in about 160 ms" is the log line at `GitaDataService.kt:77`, timed from inside `loadData`. The rows read as comparable and aren't.

**Fix.** Correct 4.2.2 and 4.3, and note when word_times.json starts loading (step 8). Add the `am start -W` medians and the Pixel's own "data ready" figure, or label each row's measure.

## 11. Other docs still describe the old build (low)

**Evidence.**
- android/GitaVani/README.md has: JDK 21 (:8), SDK 35 (:9, :49), Kotlin 2.1.10 (:46), kotlinx.serialization 1.7.3 (:50), Gradle 8.11.1 + AGP 8.9.1 (:54), "Wait ~60 seconds for the 35.6 MB JSON" (:24), assets/gita_data.json (:127, :169), LocalAppTheme (:91), and the deleted ic_launcher_foreground.xml and ic_launcher_background.xml (:138-139).
- docs/android-architecture.md has: Gradle 8.11.1 + AGP 8.9.1 (:21), LocalAppTheme (:49, :153), gita_data.json and chant_data.json in assets (:75-76, :106, :182-183), and the `v*` tag (:199).
- README.md:74 says build_chant_data.py "copies it into both apps". It copies to iOS only now.

**Fix.** Update them, or mark them superseded by the spec until step 12's docs sweep.

## 12. scripts/emulator.sh can hang and can talk to the wrong emulator (low)

**Evidence.**
- `:34` runs `$ADB wait-for-device` with no timeout. If the emulator exits at once (a wrong AVD name, a missing image), `start` blocks forever and never reaches the 6 minute loop below.
- `ADB` is `adb -e` (`:12`), which means "the only running emulator", not the one this script started. With a second emulator up (Android Studio's), every call fails with "more than one emulator". With only someone else's emulator up, `stop` and `status` talk to that one.

**Fix.** Start on a fixed port (`-port 5580`, say) and address it as `adb -s emulator-5580`. Replace `wait-for-device` with the bounded loop, and check `kill -0` on the PID on each pass.

## 13. Nits (low)

- app/build.gradle.kts:118-119: two blank lines where `debugImplementation` was removed.
- model/Verse.kt:14: a comment after the class body, then a trailing blank line. It belongs in the KDoc.
- Each buildSrc compile prints ":jar: No valid plugin descriptors were found in META-INF/gradle-plugins", because `kotlin-dsl` applies java-gradle-plugin. The warning is harmless.
- Lint flags EmptySuperCall at GitaViewModel.kt:63.

## Verified, no finding

- release.yml's sed prints `1.2.0` from app/build.gradle.kts, and with `GITHUB_REF=refs/tags/v1.2.0` the test passes. No match, or two matches, fails the step. `versionNameSuffix` doesn't match the pattern.
- `'v[0-9]+.[0-9]+.[0-9]+'` is valid filter syntax; GitHub's docs give `v[12].[0-9]+.[0-9]+` as their semver example.
- android-check.yml's paths: scripts/ only changes data/, which is covered, and buildSrc is under android/.
- Split output against data/gita_data.json, checked with Python:
  - Metadata, chapters and all 701 core verses match in value, type and key order. Chapter and verse numbers stay ints, and the source has no nulls or floats.
  - Every verse id appears once across the 18 files, each in its own chapter's file. Core plus commentaries rebuild all 701 verses exactly, with 11,189 commentaries in and out.
  - No `\u` escapes anywhere. chant_data.json and word_times.json are byte-identical copies.
  - Sizes are 5.10 MB and 31.07 MB, as documented.
- The second run is up to date. Outputs are byte-identical under JDK 17 and 25. With data/ missing, the build fails with Gradle's "Input file does not exist", naming all three files.
- From android/GitaVani/app, with no keystore.properties, on JDK 17 with the configuration cache on: assembleRelease, lint (0 errors, 39 warnings) and testDebugUnitTest pass. The 141 MB app-release-unsigned.apk carries gita_core.json, commentary/1.json to 18.json, chant_data.json and word_times.json.
- The same build passes on Android Studio's JDK (25.0.4.1). The Kotlin Gradle plugin resolves to 2.5.0 (AGP asks for 2.2.10). R8 keeps Commentary's serializer.
- CI's wrapper check reports "All Gradle Wrapper jars are valid". gradlew.bat is still CRLF, and gradlew is still executable (100755).
- The deleted Android copies of gita_data.json and chant_data.json were byte-identical to data/ and to the iOS copies.
- No code reads `Verse.commentaries`. The removed members, LocalAppTheme, the two drawables, DataStore and the preview tooling have no users left in code; the docs that still mention them are in finding 11.

---

## Answers (Dec 8, 2026)

| # | Answer |
|---|---|
| 1 | Fixed: the task counts the verses and commentaries it writes, and checks every verse id is unique. Proven by giving BG1.2 the id BG1.1 in a backed-up copy of the data: the build stopped with "verse ids repeat: [BG1.1]". The data was restored and its hash matched. |
| 2 | Fixed: one chapter file parses at a time behind a lock; a page that asks while it loads waits and then reads the cache. |
| 3 | Fixed: CLAUDE.md now says release tags are `vX.Y.Z` matching versionName, and lists both workflows. CURRENT_STATE's Gradle and data-loading lines are current. |
| 4 | Fixed: the cache is sized in bytes against the app's own heap limit (a sixth of it, at most 16 MB), so a 48 MB phone holds about one chapter. Trimming now starts at RUNNING_LOW, which Android 8 to 13 send to an app on screen. Running out of memory in a commentary load is caught there and empties the cache. |
| 5 | Fixed: chant_data.json running out of memory is treated like any other failure of that optional file, and the loaded state is set only after everything has loaded. |
| 6 | Fixed: a chapter already cached shows its commentary at once (no placeholder frame). The failure state shows the section's "Commentary" heading and the same italic, secondary no-commentary line the section uses, as iOS's fallback reads (PT 1.4); spec 5.5 chose that line. |
| 7 | Fixed: android-check.yml builds the release from android/GitaVani/app, F-Droid's subfolder, and gradle.properties turns the configuration cache on for every build. |
| 8 | Fixed: setup-gradle moved to v6 in both workflows, and release.yml runs the unit tests and lint before it builds or publishes anything. |
| 9 | Answered: F-Droid's list of known Gradle checksums couldn't be read (its file moved), so whether it knows 9.9.3 stays a check before the v1.2.0 tag (spec 15). The wrapper now pins Gradle 9.9.3's SHA-256 from gradle.org, which F-Droid's tooling and Gradle's guidance both favor. |
| 10 | Fixed: spec 4.2.2 names 9.5.3 and 9.9.3; 4.3 names the two workflows; 5.5 says word_times.json loads in step 8; 5.7 explains its two timings and adds the first-frame times. |
| 11 | Fixed for what is wrong today: the toolchain, the data files and loading, the sizes and the tag rules in android/GitaVani/README.md, docs/android-architecture.md and README.md. Both Android docs say their full rewrite is step 12, which also removes their older em dashes. |
| 12 | Fixed: scripts/emulator.sh runs the emulator on port 5580 and talks only to emulator-5580, and gives up after 6 minutes or as soon as the emulator process dies, instead of waiting at wait-for-device. |
| 13 | Fixed: the double blank line, the stray comment in Verse.kt (now a doc comment), the buildSrc warning (buildSrc uses embedded-kotlin and the Gradle API instead of kotlin-dsl, which expects plugins) and the EmptySuperCall lint warning. |

After the fixes: a clean build, the 31 unit tests and lint pass on JDK 17; verse 18.66 and 18.67 show their commentaries on the Android 8 emulator with no crashes.
