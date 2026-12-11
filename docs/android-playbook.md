# Android Distribution Playbook

> How GitaVani's Android app (com.omspark.gitavani) ships: Google Play only, from the OmSpark LLC organization account.
>
> Created: March 7, 2026. Rewritten Dec 11, 2026, when Android moved to Google Play only.

Accounts, Play Console steps and the build machine setup live in the CenterEye cards app-store-accounts and android-build. This page is the short version. Build and test commands: [android/GitaVani/README.md](../android/GitaVani/README.md). Store listing details: [play_store_prep.md](play_store_prep.md).

---

## 1. The Channel

- **Google Play, only.** The app is com.omspark.gitavani in the OmSpark LLC organization account (ID 5724558444795565032), created Dec 11, 2026. Its production track is open: an organization account has no 12-tester rule.
- **The old Play app** (com.nikhilsi.gitavani) was transferred from Nikhil's personal account on Dec 11, 2026. It still carried the personal account's rule (a closed test with 12 testers for 14 days before production). Nikhil chose a clean start under OmSpark. The old app was deleted Dec 11, 2026 (Play keeps it recoverable until Dec 18).
- **Dropped Dec 11, 2026:**
  - GitHub Releases. The releases v1.0.0, v1.0.0-android and v1.2.0 and their tags were deleted. `.github/workflows/release.yml` was removed. No APK on GitHub going forward.
  - F-Droid. `fastlane/` (F-Droid's listing) was removed. The old F-Droid listing (com.nikhilsi.gitavani) stays as it is (Nikhil, Dec 11). It gets 1.2.0 from its recipe and no updates after that. Don't push `v*` tags: F-Droid's bot watches them.

---

## 2. Signing

- `android/GitaVani/keystore/` and `android/GitaVani/keystore.properties` hold the release key. Both are gitignored. Keep the passwords in a password manager.
- The keystore is the Play upload key. Play App Signing holds the app signing key.
- `app/build.gradle.kts` creates the release signing config only when `keystore.properties` exists. Without it the release build is unsigned.

---

## 3. CI

Android Check (`.github/workflows/android-check.yml`) runs on every push to `main` that touches the app or the data. It runs the unit tests, lint and the UI test build. Then it builds the release with no keystore. That proves the build works without the keystore. CI doesn't build or upload what goes to Play.

---

## 4. Releasing an Update

1. Bump `versionCode` (it must go up) and `versionName` in `android/GitaVani/app/build.gradle.kts`.
2. Run the tests:
   - Unit tests: `./gradlew testDebugUnitTest`.
   - UI tests, on the test emulator only (never a phone someone uses): `scripts/emulator.sh start gv-api37-pixel8a`, then `scripts/android-ui-tests.sh`.
   - The contrast check, if colors changed: `python3 scripts/check_theme_contrast.py`.
3. Commit and push to `main`. Wait for Android Check to pass.
4. Build the signed bundle locally:
   ```bash
   cd android/GitaVani && ./gradlew bundleRelease
   # app/build/outputs/bundle/release/app-release.aab
   ```
5. In Play Console (the OmSpark account), upload the bundle to the production track, or to internal testing first.
6. Send the changes for review from Publishing overview. Publishing approval is off. The release goes live when Google approves it.

The first release (Dec 11, 2026) needed two more steps. The production track needs its countries and regions. The foreground service declaration needs a video. Play asks for that declaration only after a bundle is uploaded.

---

## 5. Store Assets

- `playstore/metadata/`: the description, store settings and signing notes.
- `playstore/screenshots/`: phone, 7-inch tablet and 10-inch tablet screenshots.
- `playstore/app-icon-512.png` and `playstore/feature-graphic-1024x500.png`.
