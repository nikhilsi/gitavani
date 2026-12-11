# Now: Current Priorities

**Last Updated**: December 11, 2026

## Phase: iOS 1.2.1 out, Android 1.2.0 in Google Play review

### Decided

- Learn's take set and its scorer tasks (#495, #496) are closed for now (Nikhil, Dec 8). Learn stays on its starting cutoff (0.6). The Nov 9 trial had real slips at 0.64 and 0.65, so some slips may be marked Right until a take set tunes it.
- The data script moved to the API's current routes (GitHub issue #1, Dec 8). The bundled verse data stays as it is. Four verses differ upstream (CHANGELOG, Unreleased), and two of them end in a broken character. No refresh is planned.
- 1.2 is iOS only. Android lags behind on new features, and that's fine (Nikhil, Dec 1). The Android port is now part of #739 (Dec 8). It shipped as Android 1.2.0 on Dec 9.
- iOS 1.2.1 went straight to App Store review with no tester group (Nikhil, Dec 9). He skipped his Android phone checks the same day.
- Android ships on Google Play only (Nikhil, Dec 11). F-Droid and GitHub Releases are dropped: nobody uses the F-Droid channel and he doesn't want it. This replaces the Dec 9 decision to keep F-Droid.
- A clean start under OmSpark (Nikhil, Dec 11): the package is now com.omspark.gitavani, in a new Play app. The transferred app (com.nikhilsi.gitavani) kept the personal account's 12-tester rule. iOS keeps com.nikhilsi.GitaVani.
- Store pages put the best foot forward: fresh screenshots of the release in every set, and claims that are exactly true (Nikhil, Dec 9).
- The public TestFlight link idea is set aside for now. 1.2 went straight to App Store review with no external TestFlight round (Nikhil, Dec 1).
- Nikhil is not testing Android himself (Nov 10). Android stands on the session's Pixel 8a checks.
- Family Testers in both apps keep two old, never-accepted invites (Nikhil's kids). Leave them.
- GitaVani goes onto Google Play first, ahead of ClearNews (Nikhil, Dec 8). This replaces the Nov 10 and 11 order, where GitaVani waited for ClearNews's Android work. No rush: do it properly and decide along the way. The work is #739.
- The Android store text in `playstore/metadata` is approved (Nikhil, Nov 11).
- The 13 verses without Learn stay without it (Nikhil, Nov 11). Their line timings won't be fixed by hand: 1.20, 1.21, 1.47, 2.1, 2.63, 2.72, 8.16, 10.42, 11.1, 11.55, 13.1, 16.1, 18.78.
- Google Analytics on gitavani.app is fine as it is (Nikhil, Nov 11). It runs on a few site pages only. The privacy page stays as it is.

### In Flight

- **iOS 1.2.1 (build 11) live on the App Store** since Dec 9, 9:21 PM PT (submitted 11:09 AM, in review at 8:54 PM). It ships #728's readability fixes, the keyboard fix, the commentary language fix and Help's icons. Checked: all UI tests on the iPhone 17 and iPad Pro 11 Simulators, and the sweeps plus two walk-throughs on Nikhil's iPhone 15 Pro. New App Store screenshots. Promise check: docs/reviews/2026-12-09-promise-check.md.
- **Android, Google Play only (Dec 11):** the package is now com.omspark.gitavani (applicationId, namespace, Kotlin packages; debug build com.omspark.gitavani.debug). The version stays 1.2.0 (versionCode 3). The GitHub releases v1.0.0, v1.0.0-android and v1.2.0 and their tags are deleted. .github/workflows/release.yml and fastlane/ are removed. The old F-Droid listing (com.nikhilsi.gitavani) stays as it is (Nikhil, Dec 11): no archive request and no new F-Droid app. Its recipe builds 1.2.0 from commit 47c3ba4, which is still on main. After that it gets no updates. Don't push v* tags: F-Droid's bot watches them.
- **Google Play:** the app transfer to OmSpark completed Dec 11 at 6:24 AM PT (Play Console notice and Google support, case 5-7279000041388). The transferred app (com.nikhilsi.gitavani) still carried the personal account's rule: a closed test with 12 testers for 14 days before production. So Nikhil chose a clean start. A new Play app, com.omspark.gitavani, was created Dec 11 in the OmSpark account. Its production track is open. Version 1.2.0 (versionCode 3) went to Google for review on Dec 11: production, full rollout, all 178 countries and regions. Publishing approval is off. It goes live when Google approves it. Google says reviews usually take up to 7 days. The old app was deleted Dec 11. Play keeps it recoverable until Dec 18, 2026, then deletes it for good.

### Next

1. #739: Google's review of com.omspark.gitavani 1.2.0. Once it's live: the Play link on gitavani.app and in the README, a check of developer verification under OmSpark. The personal Play account: Nikhil asked Google support to close it on Dec 11 (case 5-7279000041388, no refund wanted).
2. The next update, both apps:
   - iOS onboarding at the largest text size: the text scrolls behind the page dots (seen on the iPhone 15 Pro, Dec 9; also in 1.2).
   - Not checked on a phone: Android's rotation during a Learn take, the themed icon, a Dusk cold start on Android 8 to 11, headphones out, Learn's reciter, a hardening "muted" entry; iOS's swipe back from a chapter with its search open.

### Where It Stands

| Channel | Status | Notes |
|---------|--------|-------|
| iOS App Store | Live | v1.2.1 (build 11), live Dec 9, 2026. v1.2 (build 10), live Dec 2, 2026. v1.1.0 went live Nov 11, 2026. The first release, v1.0.0, went live Feb 18, 2026 |
| Google Play | In review | The only Android channel since Dec 11, 2026. A new app, com.omspark.gitavani, in the OmSpark LLC organization account. 1.2.0 sent for review Dec 11, 2026. The old app (com.nikhilsi.gitavani) was deleted Dec 11 (recoverable until Dec 18) |
| F-Droid | Dropped | Dec 11, 2026: fastlane/ (the listing) removed. The old listing (com.nikhilsi.gitavani) stays and gets 1.2.0 from its recipe, then no updates. Was live since Apr 27, 2026 |
| GitHub Releases | Dropped | Dec 11, 2026: the releases v1.0.0, v1.0.0-android and v1.2.0 and their tags deleted. release.yml removed. No APK on GitHub going forward |

### Active

- **Version 1.1 (Word by word plus Learn)** went live on iOS Nov 11, 2026. Android never released 1.1 on its own: 1.2.0 carries it (Dec 9). Learn (Abhyāsa) is Phase 2 of [docs/chant-coach-spec.md](docs/chant-coach-spec.md).

### Before the Next Release

- **iOS:** nothing blocking. EU trader status was already set: non-trader, Digital Services Act "Active" since Nov 6, 2026 (checked in App Store Connect by the ClearNews session on Nov 9). An earlier note here said it was unset; that was wrong.
- **iOS submission checklist** (from ClearNews's 2.1 submission, Nov 9):
  - Apple's new age-rating question about social media must be answered first: App Information > Age Ratings > Edit. GitaVani's answer is No (sharing only opens the system share sheet). Left blank, adding the version to a submission fails with a 409.
  - Any new screenshots must finish processing before submitting. The web page can keep showing them as processing after Apple has finished (Nov 10: six looked stuck while Apple's records said done). Try "Add for Review" again before uploading anything twice.
  - Store text to paste is in `appstore/metadata/`.
- **Google Play:** the new app com.omspark.gitavani is in the OmSpark LLC organization account (created and verified Dec 8, 2026). Its production track is open. Nikhil's personal Play account then closes (Nikhil, Dec 8). The README's call for testers is gone (Dec 11). A plan for all the apps on Google Play comes first; this app is one step of it. A release: bump versionCode and versionName, build the signed bundle locally with `./gradlew bundleRelease`, upload it in Play Console (production, or internal testing first) and roll it out. Accounts and steps: the CenterEye cards app-store-accounts and android-build.
