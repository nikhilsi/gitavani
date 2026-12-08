# Now: Current Priorities

**Last Updated**: December 8, 2026

## Phase: AmritBani's testing setup for GitaVani (#728), with iOS 1.2 live on the App Store

### Decided

- Learn's take set and its scorer tasks (#495, #496) are closed for now (Nikhil, Dec 8). Learn stays on its starting cutoff (0.6). The Nov 9 trial had real slips at 0.64 and 0.65, so some slips may be marked Right until a take set tunes it.
- The data script moved to the API's current routes (GitHub issue #1, Dec 8). The bundled verse data stays as it is. Four verses differ upstream (CHANGELOG, Unreleased), and two of them end in a broken character. No refresh is planned.
- 1.2 is iOS only. Android lags behind on new features, and that's fine (Nikhil, Dec 1). The Android port is now part of #739 (Dec 8).
- The public TestFlight link idea is set aside for now. 1.2 went straight to App Store review with no external TestFlight round (Nikhil, Dec 1).
- Nikhil is not testing Android himself (Nov 10). Android stands on the session's Pixel 8a checks.
- Family Testers in both apps keep two old, never-accepted invites (Nikhil's kids). Leave them.
- GitaVani goes onto Google Play first, ahead of ClearNews (Nikhil, Dec 8). This replaces the Nov 10 and 11 order, where GitaVani waited for ClearNews's Android work. No rush: do it properly and decide along the way. The work is #739.
- The Android store text in `playstore/metadata` and `fastlane/metadata` is approved (Nikhil, Nov 11).
- F-Droid: no anti-feature note for Learn (Nov 10).
- The 13 verses without Learn stay without it (Nikhil, Nov 11). Their line timings won't be fixed by hand: 1.20, 1.21, 1.47, 2.1, 2.63, 2.72, 8.16, 10.42, 11.1, 11.55, 13.1, 16.1, 18.78.
- Google Analytics on gitavani.app is fine as it is (Nikhil, Nov 11). It runs on a few site pages only. The privacy page stays as it is.

### In Flight

- **#728, AmritBani's testing setup and the fixes it found.** Method: the CenterEye card ios-testing.
  - Done Dec 8: the UI test target, the search bug (8e9b85f), and all the readability fixes with sweeps on iPhone and iPad (beed097).
  - Left, before the next iOS release: a run on Nikhil's iPhone (ask first), including the swipe back from a chapter with its search open and Learn's buttons; a promise check of the store text, Help and the privacy page against the build.
- The fixes ship in the next iOS release. When that is, is Nikhil's call.

### Next

1. #739: Android catches up with iOS 1.2 and goes live on Google Play from the OmSpark account. That covers the app transfer, the small bug fixes, darker text, the reading view and listen along, and Android 16. The first step is asking Google for the transfer.

### Where It Stands

| Channel | Status | Notes |
|---------|--------|-------|
| iOS App Store | Live | v1.2 (build 10), live Dec 2, 2026. v1.1.0 went live Nov 11, 2026. The first release, v1.0.0, went live Feb 18, 2026 |
| F-Droid | Live | v1.0.0. [MR #34390](https://gitlab.com/fdroid/fdroiddata/-/merge_requests/34390) merged Apr 27, 2026. Picks up new `v*` tags on its own |
| GitHub Releases | Live | v1.0.0 APK + AAB, built by GitHub Actions on tag push |
| Google Play | Not public | Closed testing on Nikhil's personal account since Feb 2026. Moving to the OmSpark LLC organization account, which has no 12 testers rule (Dec 8, 2026; see Before the Next Release) |

### Active

- **Version 1.1 is Word by word plus Learn, released together** (Nikhil, Nov 9).
  - iOS: live on the App Store since Nov 11, 2026.
  - Android: built and checked on the Pixel 8a. Play and F-Droid wait for Nikhil's go.
  - Learn (Abhyāsa) is Phase 2 of [docs/chant-coach-spec.md](docs/chant-coach-spec.md). CenterEye tasks #494 to #500. What's left is under Next.

### Before the Next Release

- **iOS:** nothing blocking. EU trader status was already set: non-trader, Digital Services Act "Active" since Nov 6, 2026 (checked in App Store Connect by the ClearNews session on Nov 9). An earlier note here said it was unset; that was wrong.
- **iOS submission checklist** (from ClearNews's 2.1 submission, Nov 9):
  - Apple's new age-rating question about social media must be answered first: App Information > Age Ratings > Edit. GitaVani's answer is No (sharing only opens the system share sheet). Left blank, adding the version to a submission fails with a 409.
  - Any new screenshots must finish processing before submitting. The web page can keep showing them as processing after Apple has finished (Nov 10: six looked stuck while Apple's records said done). Try "Add for Review" again before uploading anything twice.
  - Store text to paste is in `appstore/metadata/`.
- **F-Droid:** Learn uses Android's on-device speech recognizer. On most phones that's Google's Android System Intelligence. It isn't free software. Decided Nov 10: no anti-feature note. On phones without an on-device recognizer, the Learn button doesn't show.
- **Google Play:** GitaVani moves by app transfer to the OmSpark LLC organization account (created and verified Dec 8, 2026). Then Nikhil's personal Play account closes (Nikhil, Dec 8). No 12 testers needed there. The README's call for testers goes once the move is done. A plan for all the apps on Google Play comes first; this move is one step of it. Accounts and steps: the CenterEye card app-store-accounts.
