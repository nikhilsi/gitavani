# Now: Current Priorities

**Last Updated**: December 1, 2026

## Phase: iOS 1.2 (the reading view and listen along) is in App Store review

### Decided

- 1.2 is iOS only. Android lags behind on new features, and that's fine (Nikhil, Dec 1). The Android port is idea #670.
- 1.2 went straight to App Store review, released automatically after approval (Nikhil, Dec 1). No external TestFlight round. The public TestFlight link idea is set aside for now.
- The chapter keeps playing with the phone locked, and the word being recited is highlighted, both in 1.2 (Nikhil, Dec 1).
- Nikhil is not testing Android himself (Nov 10). Android stands on the session's Pixel 8a checks.
- Family Testers in both apps keep two old, never-accepted invites (Nikhil's kids). Leave them.
- Android 1.1 (the v1.1.0 tag, GitHub Releases, F-Droid, Play) waits until ClearNews's Android work is done (Nov 10). ClearNews is paused until about Nov 12. Its first Android step is the move to Android 16. GitaVani makes the same move after it (Nov 11).
- The Android store text in `playstore/metadata` and `fastlane/metadata` is approved (Nikhil, Nov 11).
- F-Droid: no anti-feature note for Learn (Nov 10).
- The 13 verses without Learn stay without it (Nikhil, Nov 11). Their line timings won't be fixed by hand: 1.20, 1.21, 1.47, 2.1, 2.63, 2.72, 8.16, 10.42, 11.1, 11.55, 13.1, 16.1, 18.78.
- Google Analytics on gitavani.app is fine as it is (Nikhil, Nov 11). It runs on a few site pages only. The privacy page stays as it is.

### In Flight

- iOS 1.2 (10) submitted for App Review on Dec 1, 2026 at 12:34 PM PT, released automatically after approval: the reading view (#666), listen and read along with background playback (#669), word follow (#688). Nikhil checked it on his iPhone ("yes. works"). New screenshots (10 per device) and listing text went with it.
- The second breaker pass is done (docs/reviews/reading-view-breaker-2.md). Its fixes are in 4f91f5b.

### Next

1. When Apple approves 1.2: check it's live. #666, #669, #688 and #512 are closed (Nikhil, Dec 1). Anything Apple flags gets a new task.
2. Labelled take set (#495, spec section 11): recordings from Nikhil (and Urmila if willing) to check the scoring thresholds.
3. Android 1.1 release after ClearNews's Android work (#506, see Decided). First move GitaVani to Android 16: Google Play takes only updates that target it since Aug 31, 2026. Then tag v1.1.0 on Nikhil's go.

### Where It Stands

| Channel | Status | Notes |
|---------|--------|-------|
| iOS App Store | Live, 1.2 in review | v1.1.0, released Nov 11, 2026. v1.2 (build 10) submitted Dec 1, 2026. The first release, v1.0.0, went live Feb 18, 2026 |
| F-Droid | Live | v1.0.0. [MR #34390](https://gitlab.com/fdroid/fdroiddata/-/merge_requests/34390) merged Apr 27, 2026. Picks up new `v*` tags on its own |
| GitHub Releases | Live | v1.0.0 APK + AAB, built by GitHub Actions on tag push |
| Google Play | Not public | Internal testing since Feb 19, 2026. Production needs identity verification and 12 closed-test testers. Play Console not rechecked since March |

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
- **Google Play:** check identity verification in Play Console. Then recruit 12 testers for the closed test (the README has the callout).
