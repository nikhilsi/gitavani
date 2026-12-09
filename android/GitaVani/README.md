# GitaVani Android

The Android app of GitaVani: a clean, ad-free Bhagavad Gita reader in Kotlin and Jetpack Compose. Version 1.2.0 (versionCode 3). It matches the iOS app feature for feature.

- How the code works: [docs/android-architecture.md](../../docs/android-architecture.md)
- The 1.2 spec, cited below as "spec N": [docs/android-1.2-spec.md](../../docs/android-1.2-spec.md)
- Repo rules: [CLAUDE.md](../../CLAUDE.md)

## Features

- **Reading:** all 701 verses of the 18 chapters in Sanskrit. Roman letters (transliteration) on or off.
- **Reading view:** a chapter shows every verse top to bottom with one translation. A menu picks one of 6 English or 2 Hindi translators.
- **Listen to a chapter:** a player bar with speed from 0.25x to 2x, Previous, Play, Next and Follow. The recited verse is highlighted. Its words light up as they're chanted. It keeps playing when the phone locks. Android's media controls show on the lock screen.
- **Verse screen:** swipe through all 701 verses across chapters. Play, Romanize, Save, Share and Learn. Word by word meanings for 693 verses. Translations from 11 translators (9 English, 3 Hindi). 11,189 commentaries from 17 authors in Hindi, English and Sanskrit.
- **Learn (Abhyāsa):** chant a verse line by line. GitaVani marks each word Right or Slipped. Needs Android 13 or later and Google's on-device Hindi speech model. Audio stays on the phone.
- **Search:** Home searches every verse. A chapter's search looks only at what's shown.
- **Favorites:** sorted Recent or Chapter Order.
- **Continue Reading:** returns to the screen the reader was on, the chapter or the verse.
- **Share:** an image card in the current theme.
- **Themes and type:** Sattva, Parchment, Dusk and Lotus. Font size 14 to 28 sp.
- **Offline:** no internet permission. Everything ships in the app.

## Tech stack

| Piece | Version |
|---|---|
| Language | Kotlin 2.5.0 |
| UI | Jetpack Compose, Material 3 (BOM 2026.12.00) |
| SDK | min 26 (Android 8.0), target 37, compile 37.2 |
| JSON | kotlinx.serialization 1.13.0 |
| Navigation | Navigation Compose 2.10.2 |
| State | StateFlow and SharedPreferences |
| Audio | Media3 1.11.1 (ExoPlayer, MediaSession) |
| Build | Gradle 9.9.3, AGP 9.5.3 (built-in Kotlin), Java 17 bytecode |

The app declares AndroidX libraries and kotlinx.serialization only. Media3 brings in Guava (Apache-2.0). Every library is open source, as F-Droid requires. The full table: [docs/android-architecture.md](../../docs/android-architecture.md#toolchain).

## Requirements

- **JDK 17.** Homebrew's `openjdk@17` is what CI and the test scripts use. Android Studio's bundled JDK 25 builds the project too (spec 4.2.2).
- **Android SDK platform 37.2** (Android 17 QPR2), the compileSdk. Install it with Android Studio's SDK Manager.
- **Android Studio,** a version that supports AGP 9.5.3, to open and run the project from the IDE.
- **The whole repo.** The build reads `data/` two folders above `android/GitaVani`.
- **An emulator or a device** on Android 8.0 (API 26) or later. Learn needs Android 13.
- **Python 3,** for `scripts/check_theme_contrast.py`.

## Getting started

### Android Studio

1. File > Open, then select `android/GitaVani/`.
2. Wait for the Gradle sync.
3. Pick an emulator or a device, then Run.

The debug build installs as "GitaVani (test)" (`com.nikhilsi.gitavani.debug`), next to a store copy. The build splits the verse data from `data/` (task `splitGitaData`) and logs the sizes.

### Terminal

```bash
cd android/GitaVani
export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home
# Or Android Studio's JDK 25:
# export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"

./gradlew assembleDebug          # debug APK
~/Library/Android/sdk/platform-tools/adb install -r app/build/outputs/apk/debug/app-debug.apk

./gradlew testDebugUnitTest      # unit tests
./gradlew lintDebug              # lint
./gradlew :app:splitGitaData     # only the data split, into app/build/generated/assets/splitGitaData/

./gradlew assembleRelease        # release APK: signed with keystore.properties, unsigned without
./gradlew bundleRelease          # release AAB for Google Play: needs keystore.properties to be signed
```

With a phone and an emulator both connected, give adb a device: `adb -s emulator-5580 install ...`.

## Project layout

```
android/GitaVani/
├── app/
│   ├── build.gradle.kts            # version, signing, debug suffix, the data split wiring
│   └── src/
│       ├── main/                   # the app: java/com/nikhilsi/gitavani, assets/audio, res
│       ├── debug/                  # Learn's listener self test, debug builds only
│       ├── test/                   # JVM unit tests
│       └── androidTest/            # UI tests
├── buildSrc/                       # SplitGitaData, the data split task
├── gradle/libs.versions.toml       # version catalog
└── keystore/, keystore.properties  # release signing: gitignored, optional
```

Every source file and what it does: [docs/android-architecture.md](../../docs/android-architecture.md#project-structure).

## Testing

### Unit tests

```bash
./gradlew testDebugUnitTest
```

- `ReadingLogicTest` (28 tests): the reading rules. The same cases as iOS's `ios/ReadingLogicTests`, run against the repo's `data/` files.
- `ChantScorerFixtureTest` (4 tests): Learn's scorer against `scripts/data/scorer_fixtures.json`, the cases the Python, Swift and Kotlin scorers share.

CI runs both on pushes to `main` that touch the app or the data. The release workflow runs them too.

### UI tests: on the test emulator only

The UI tests clear the debug app's saved settings and drive it. The sweep also changes the system font scale. Run them on the test emulator, never on a phone someone uses. The scripts talk only to `emulator-5580`, the port `scripts/emulator.sh` starts.

```bash
scripts/emulator.sh start gv-api37-pixel8a    # boots it with no window, waits until Android is up
scripts/android-ui-tests.sh                   # every UI test
scripts/android-ui-tests.sh SearchTest        # one class
scripts/emulator.sh stop
```

- `emulator.sh start <avd> [--window]` keeps a PID file and a log under `$TMPDIR/gitavani-emulator`. `emulator.sh status` reports. The AVDs the script names (Dec 2026): `gv-api37-pixel8a` (Android 17), `gv-api26-pixel2` (Android 8), `gv-api37-tablet` (Pixel Tablet), `gv-api37-fold` (Pixel 10 Pro Fold).
- `android-ui-tests.sh` uninstalls the debug app first. It runs `connectedDebugAndroidTest` and judges the run by the result files, because AGP 9.5.3 once reported success after running nothing. It exits 1 unless at least one test ran and none failed. Gradle's log goes to `$TMPDIR/gitavani-ui-tests.log`.

| Class | Tests | What it checks |
|---|---|---|
| ShellTest | 3 | Onboarding, "Verse not found", the hooks not running again after rotation |
| SearchTest | 6 | Home's and a chapter's search: focus, Back, leaving and coming back, the results' place on return |
| ReadingViewTest | 8 | The translation menu, Play from This Verse, saving the place, Continue Reading to both screens, a double tap on it |
| ChapterSearchTest | 5 | A chapter's search and its return rules |
| ChapterPlayerTest | 10 | Play, Pause, Next, Previous, speed, Follow, leaving, search, rotation |
| ReadingLogicDeviceTest | 1 | The Devanagari cut under Android's ICU (`logic` package) |
| VerseScreenTest | 6 | The verse player and the leaving rule, rotation, per-verse state, share |
| FavoritesSettingsTest | 3 | Favorites' sort and remove, Settings |
| AccessibilityTest | 12 | Google's accessibility checks on every main screen in Sattva and Dusk. Skipped below Android 14 |
| SweepTest | 1 | The screenshot sweep. Skipped unless `android-sweep.sh` runs it |

`TestApp.reset()` stops the chapter player and clears both preference files and the reading place. The tests call it before they launch the app with debug hook extras. Each test starts from a known state.

### Screenshot sweep

```bash
scripts/android-sweep.sh <folder> [scales]    # scales default to 1.0,1.3,2.0
```

It photographs the 9 main screens in the 4 themes at each font scale, as `<scale>-<theme>-<screen>.png` in the folder. With ImageMagick (`magick`) installed it adds a contact sheet per scale. Look through every image for clipped text and overlap. It sets the font scale back to 1.0 at the end.

### Theme contrast

```bash
python3 scripts/check_theme_contrast.py
```

It fails if the iOS and Android theme colors differ, if a window or splash background isn't its theme's background, or if a color pair drops below its contrast target. Run it after any color change. CI doesn't run it.

### Debug test hooks

Debug builds take intent extras that open a screen, pick a theme, fill Favorites or start playback. For example:

```bash
adb -s emulator-5580 shell am start -n com.nikhilsi.gitavani.debug/com.nikhilsi.gitavani.MainActivity \
  --es theme dusk --ei openChapter 2 --ez play true
```

The full list: [docs/android-architecture.md](../../docs/android-architecture.md#debug-test-hooks). Release builds ignore them.

## CI

| Workflow | When | What |
|---|---|---|
| Android Check (`.github/workflows/android-check.yml`) | Every push to `main` that touches `android/`, `data/` or the workflow. Also by hand | Unit tests and lint. Then `assembleRelease` with no keystore, from `android/GitaVani/app`, the folder F-Droid builds in |
| Android Release (`.github/workflows/release.yml`) | A tag `vX.Y.Z` | Checks the tag matches `versionName`. Decodes the keystore, runs unit tests and lint, builds the signed APK and AAB, publishes a GitHub Release |

Both run on Ubuntu with JDK 17 (Temurin) and Gradle's cache. The UI tests don't run in CI.

## Signing

- `keystore/gitavani-release.jks` and `keystore.properties` hold the release key. Both are gitignored. Keep the passwords in a password manager.
- `keystore.properties` has `storeFile`, `storePassword`, `keyAlias` and `keyPassword`. `storeFile` is relative to `app/`.
- `app/build.gradle.kts` creates the release signing config only when `keystore.properties` exists. Without it the release build is unsigned. That's how F-Droid and the CI check build.
- The release workflow writes both files from the GitHub secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`.
- On Google Play this key is the upload key. Play App Signing holds the app signing key ([docs/play_store_prep.md](../../docs/play_store_prep.md)).

## Releasing

1. Bump `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Add `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` at the repo root. F-Droid shows it as the release notes. F-Droid's listing comes from the tagged commit, so refresh `full_description.txt` and the screenshots when features change.
3. Check that F-Droid's build server can run this Gradle version and install the compile platform (spec 15).
4. Run the unit tests and the UI tests on the test emulator. Run the contrast check if colors changed.
5. Commit and push to `main`. Wait for Android Check to pass.
6. Tag the exact versionName and push the tag:
   ```bash
   git tag v1.2.0 && git push origin v1.2.0
   ```
   The release workflow runs only on `vX.Y.Z` tags. It stops if the tag doesn't match versionName. iOS releases don't use `v` tags.
7. The workflow publishes `GitaVani-<version>.apk` and `GitaVani-<version>.aab` to GitHub Releases. GitHub generates the notes.
8. F-Droid picks up the tag. It builds from source and signs with its own key.
9. Google Play: upload the AAB in Play Console. GitaVani moves to the OmSpark LLC organization account by app transfer (decided Dec 8, 2026). Accounts: the CenterEye card app-store-accounts. Store details: [docs/play_store_prep.md](../../docs/play_store_prep.md).

## Distribution

| Channel | How | Updates |
|---|---|---|
| GitHub Releases | The release workflow, on a `vX.Y.Z` tag | Each tag |
| F-Droid | Live since Apr 27, 2026. Its recipe builds `android/GitaVani/app` from source and reads tags (spec 4.5.1) | Each new tag, on F-Droid's build schedule |
| Google Play | The AAB, uploaded by hand in Play Console | By hand |

F-Droid's listing comes from `fastlane/metadata/android/en-US/`: title, short and full descriptions, a changelog per versionCode, the icon, the feature graphic and the phone, 7-inch and 10-inch screenshots.

## Size

| Part | Size |
|---|---|
| Audio: 701 MP3s in `assets/audio` | 131 MB |
| `gita_core.json` | 5.1 MB |
| `commentary/1.json` to `18.json` | 31.1 MB |
| `chant_data.json` and `word_times.json` | 1.2 MB |
| Release APK (the Dec 8, 2026 build) | 142 MB |

MB here means 1,000,000 bytes. Play's base limit is 500 MB (spec 4.4.7). No Play Asset Delivery is needed. F-Droid couldn't take its library.

## License

- **App code:** MIT.
- **Verse data:** LGPL-3.0, from the Vedic Scriptures Bhagavad Gita API (via [Kaggle](https://www.kaggle.com/datasets/ptprashanttripathi/bhagavad-gita-api-database)).
- **Sanskrit shlokas:** public domain.
- **Audio:** verse recordings from shlokam.org.
