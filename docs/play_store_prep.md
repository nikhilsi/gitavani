# GitaVani: Play Store Submission Prep

> Android app submission checklist and configuration reference
> Created: February 19, 2026
> Updated: December 11, 2026 (a new app, com.omspark.gitavani, in the OmSpark account; section 0)

---

## 0. State on December 11, 2026

- **New app:** package com.omspark.gitavani, created Dec 11, 2026 in the OmSpark LLC organization account (ID 5724558444795565032). Its production track is open: an organization account has no 12-tester rule.
- **Why a new app:** the old app (com.nikhilsi.gitavani), transferred from the personal account on Dec 11, still carried the personal account's rule (a closed test with 12 testers for 14 days before production). Nikhil chose a clean start under OmSpark. The old Play app was deleted Dec 11. Play keeps it recoverable until Dec 18, 2026, then deletes it for good.
- **First release sent for review (Dec 11, 2026):** 1.2.0 (versionCode 3) to production, full rollout, all 178 countries and regions. Release notes from `playstore/metadata/release_notes.txt`. Publishing approval is off. It goes live when Google approves it.
- **Play App Signing:** Google holds the app signing key. Nikhil's keystore is the upload key (SHA-256 BF:AF:58:05:...:16:36:09:BF).
- **Foreground service declaration:** media playback. Play asks for it only after a bundle is uploaded. The video is 30 seconds on the test emulator: a chapter plays, the app goes to the background, and the player shows in the notification shade. It's unlisted on Nikhil's YouTube channel: https://www.youtube.com/watch?v=kp5gohwItlQ.
- **Google Play is the only Android channel.** GitHub Releases and F-Droid were dropped Dec 11, 2026. No APK on GitHub going forward.
- **A release:** bump versionCode and versionName in `android/GitaVani/app/build.gradle.kts`, build the signed bundle locally with `./gradlew bundleRelease`, upload it to the production track (or internal testing first) and roll it out.
- Accounts and steps: the CenterEye cards app-store-accounts and android-build.

### Earlier: state on December 8, 2026 (checked in Play Console)

The bullets below describe the old app (com.nikhilsi.gitavani) on the personal account.

- **Decided (Nikhil, Dec 8, 2026): GitaVani moves to the OmSpark LLC organization account, then this personal account closes.** The OmSpark account (ID 5724558444795565032) was created and fully verified on Dec 8. The move is a Google app transfer, which keeps the package name, users and ratings. Test groups don't move. The 12 testers rule below doesn't apply to an organization account. Steps, Google's rules and both accounts' details: the CenterEye card app-store-accounts.
- **Account:** personal (not an organization), ID 7407386146617056591. No pending identity verification warning; the March "pending" has cleared. Contact email and phone verified.
- **Trader status: non-trader** (Account details, Dec 8, 2026). An earlier read the same day showed the "declare by February 2027" prompt on the home page. The later read of Account details shows non-trader.
- **Policy issue on GitaVani:** "App must target Android 16 (API level 36) or higher", enforced Aug 30, 2026. Google rejects any update until the app targets API 36 (#739).
- **Production:** inactive. A closed testing release is published, with 0 testers opted in. Production needs 12 testers opted in for 14 days in a row, per app, on this personal account.
- **Android developer verification:** com.nikhilsi.gitavani is registered (Mar 5, 2026) with one key, SHA-256 D0:1F:2C:D3:...:2E:FE:FD. That is Google Play's signing key. Not registered yet:
  - Nikhil's own key, which signs the GitHub Releases APK: SHA-256 BF:AF:58:05:...:16:36:09:BF (CN=Nikhil Singhal, O=GitaVani).
  - F-Droid's key: F-Droid builds GitaVani from source and signs it itself (its recipe has no developer signature).
  - Google's timeline: Sept 30, 2026 in Brazil, Indonesia, Singapore and Thailand for participating stores; worldwide in 2027. Unregistered APKs then install only through the "advanced flow" (developer mode, a one-day wait) or ADB. Registering a key is "Add key" on this package's page. For F-Droid's key, Google's open-source guide says to download the store-signed APK and register its fingerprint.


### Developer Account
- Since Dec 11, 2026: the OmSpark LLC organization account, ID 5724558444795565032 (created and verified Dec 8, 2026)
- The lines below are Nikhil's personal account, where the first app lived
- Google Play Developer account: $25 one-time fee
- Account ID: 7407386146617056591
- Device verification: Pixel 8a
- Phone verification: Completed
- Identity verification: no longer pending (checked Dec 8, 2026)

### App Creation
- App name: GitaVani - Bhagavad Gita
- Package: com.omspark.gitavani (a new app in the OmSpark account, Dec 11, 2026). The first app, com.nikhilsi.gitavani (Feb 2026), was deleted Dec 11, 2026
- Default language: English (United States)
- Type: App (not Game)
- Pricing: Free
- All declarations accepted (Developer Program Policies, Play App Signing, US export laws)

---

## 2. App Content Declarations

| Declaration | Answer |
|-------------|--------|
| Privacy policy | https://gitavani.app/privacy |
| App access | All functionality available without special access |
| Ads | No ads |
| Content rating | Everyone (IARC: Reference/Educational, no objectionable content) |
| Target audience | 18+ (avoids COPPA/child safety requirements) |
| Data safety | No data collected (fully offline, SharedPreferences only) |
| Government app | No |
| Financial features | No |
| Health app | No |
| Foreground service | Media playback. Video: https://www.youtube.com/watch?v=kp5gohwItlQ (unlisted) |

---

## 3. Store Listing

### Metadata
- **App name**: GitaVani - Bhagavad Gita (24/30 chars)
- **Short description**: Ad-free Bhagavad Gita reader with Sanskrit audio, translations & commentaries (77/80 chars)
- **Full description**: See `playstore/metadata/description.txt`
- **Category**: Books & Reference
- **Contact email**: thegitavani@gmail.com
- **Website**: https://gitavani.app

### Graphics

| Asset | Size | File |
|-------|------|------|
| App icon | 512x512 px | playstore/app-icon-512.png |
| Feature graphic | 1024x500 px | playstore/feature-graphic-1024x500.png |

### Screenshots

| Device | Resolution | Count | Location |
|--------|-----------|-------|----------|
| Phone (Pixel 7) | 1080x2400 | 6 | playstore/screenshots/phone/ |
| 7-inch tablet (Nexus 7) | 1200x1920 | 4 | playstore/screenshots/tablet-7inch/ |
| 10-inch tablet (Pixel Tablet) | 2560x1600 | 4 | playstore/screenshots/tablet-10inch/ |

Phone screenshots:
1. Home screen, Sattva theme
2. Verse reading (English), Sattva theme
3. Chapter detail, Parchment theme
4. Verse reading (Hindi), Lotus theme
5. Settings, Dusk theme
6. Favorites, Dusk theme

Tablet screenshots (same sequence, 4 screens):
1. Home screen, Sattva
2. Verse reading, Sattva
3. Chapter detail, Parchment
4. Settings, Dusk

---

## 4. Release Signing

- **Keystore**: `android/GitaVani/keystore/gitavani-release.jks` (gitignored)
- **Credentials**: `android/GitaVani/keystore.properties` (gitignored)
- **Key alias**: gitavani-release
- **Algorithm**: RSA 2048-bit, 10,000-day validity (~2053)
- **DN**: CN=Nikhil Singhal, O=GitaVani, C=US
- **Play App Signing**: Enabled (Google manages the app signing key; our keystore is the upload key)
- **Password**: Stored in keystore.properties. Back up in password manager.

---

## 5. Build Configuration

- **AAB size**: 134 MB (under the 150 MB limit, so Play Asset Delivery isn't needed)
- **R8 minification**: Enabled (isMinifyEnabled + isShrinkResources)
- **ProGuard rules**: kotlinx.serialization model classes preserved
- **Build command**: `./gradlew bundleRelease`
- **AAB output**: `app/build/outputs/bundle/release/app-release.aab`
- **Version**: 1.2.0 (versionCode 3)
- **Min SDK**: 26 (Android 8.0)
- **Target SDK**: 37 (Android 17) since 1.2.0

---

## 6. Testing Tracks

### Internal Testing
- Optional: a release can go to internal testing before production
- The first app (com.nikhilsi.gitavani): released Feb 19, 2026 (version 1, 1.0.0)

### Closed Testing
- Not required: an organization account has no 12-tester rule
- The first app, on the personal account, needed 12 opted-in testers for 14 days before production

### Production
- Open for com.omspark.gitavani since Dec 11, 2026
- Upload the signed AAB to the production track and roll it out

---

## 7. Submission Checklist

### Before Submission
| Item | Status |
|------|--------|
| Google Play Developer account ($25) | Done |
| Device verification (Pixel 8a) | Done |
| Phone verification | Done |
| Identity verification | Done (no pending warning, Dec 8, 2026) |
| App icon 512x512 | Done |
| Feature graphic 1024x500 | Done |
| Phone screenshots (6) | Done |
| 7-inch tablet screenshots (4) | Done |
| 10-inch tablet screenshots (4) | Done |
| App description + short description | Done |
| Privacy policy URL | Done |
| Content rating questionnaire | Done |
| Data safety declaration | Done |
| All content declarations | Done |
| Store settings (category, contact) | Done |
| Release signing (keystore) | Done |
| Signed AAB uploaded | Done for the first app (Feb 2026). The new app needs its own |
| Internal testing release | Done for the first app (Feb 19, 2026) |
| GitHub Actions CI (Android Check) | Done. The release workflow was removed Dec 11, 2026 |
| GitHub Releases (APK download) | Dropped Dec 11, 2026: releases and tags deleted |
| F-Droid (MR #34390, live Apr 27, 2026) | Dropped Dec 11, 2026: listing removed. The old listing stays and gets 1.2.0 from its recipe, then no updates |
| Closed testing (12 testers) | Not needed: the new app is on the OmSpark organization account |
| Target API 36 (policy issue since Aug 30, 2026) | Done: 1.2.0 targets 37 (#739) |
| Trader status declaration (by Feb 2027) | Done: non-trader on the personal account. The OmSpark account is a trader |
| App transfer to the OmSpark account | Done Dec 11, 2026. The transferred app kept the 12-tester rule. A new app replaced it |
| New app com.omspark.gitavani in the OmSpark account | Created Dec 11, 2026. Production track open |
| Production release | Next, for com.omspark.gitavani |

---

## 8. iOS vs Android Store Comparison

| Aspect | App Store (iOS) | Play Store (Android) |
|--------|----------------|---------------------|
| Developer fee | $99/year | $25 one-time |
| App name limit | 30 chars | 30 chars |
| Subtitle/Short desc | 30 chars (subtitle) | 80 chars (short description) |
| Description limit | 4,000 chars | 4,000 chars |
| Keywords | 100 chars (separate field) | N/A (extracted from description) |
| Screenshots | iPhone + iPad sizes | Phone + 7" tablet + 10" tablet |
| Icon size | 1024x1024 | 512x512 |
| Feature graphic | N/A | 1024x500 (required) |
| Review process | Manual review (1-3 days) | Automated + manual (hours to days) |
| Testing | TestFlight | Internal/Closed/Open testing tracks |
| Production requirement | None (submit directly) | None on an organization account. A closed test with 12 testers on a personal account |
| Bundle format | .ipa (via Xcode) | .aab (Android App Bundle) |
| Size limit | 4 GB | 150 MB base AAB |
| Signing | Apple-managed | Play App Signing (upload key + signing key) |
