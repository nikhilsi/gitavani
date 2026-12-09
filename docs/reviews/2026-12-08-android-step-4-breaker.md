# Breaker pass: Android 1.2 step 4

**Date:** Dec 8, 2026
**Commits:** 5099abb and 30e750a (theme colors), d162818 (shell), 4367901 (leaving rule, search, verse layout), e4a8a1d (verse screen and share), c1953b4 (Learn), aa4e224 (adaptive icon)
**Spec:** docs/android-1.2-spec.md sections 4.2.6, 6.1, 7.1 to 7.8 and 13

The reviewer was an independent agent that hadn't seen the author's reasoning. It read every changed file in full, with callers and the iOS counterparts. It checked the library behavior it relied on in the Gradle cache's bytecode (foundation 1.13.1, activity 1.13.0, navigation-compose 2.10.2, material3 1.5.0) and ran the unit tests and lint, which passed. It touched no device. The answers were checked on the Android 8 and Android 17 emulators.

**Count:** 3 medium, 10 low. 11 fixed (one on iOS), 1 not reproduced, 1 recorded as a difference from iOS.

## Findings and answers

**1. Per-verse translation and commentary state came back with the verse (medium). Fixed.**
Step 4 made the translation switch, the translator, the commentary's language and author, and Read more `rememberSaveable` inside the pager's pages. The pager keeps each page's saved state by key, so a verse left and revisited came back as it was. Spec 7.1.9 and iOS say these reset on every verse. They use plain `remember` now. Checked on the Android 17 emulator: Hindi chosen on 2.47, a swipe to 2.48 and back, and 2.47 shows English.

**2. Search results may not have cleared the keyboard on Android 8 to 10 (medium). Fixed.**
Without `adjustResize`, Android 8 to 10 pan the window instead of passing the keyboard's size to Compose, so `imePadding()` gets 0. MainActivity now has `android:windowSoftInputMode="adjustResize"`. On the Android 8 emulator, with the on-screen keyboard turned on, Home's results list for "arjuna" ends at y=1053, where the keyboard starts. The 4367901 check on Android 8 didn't test this: that emulator's hardware keyboard kept the on-screen one hidden. Whether results sat under the keyboard before the fix wasn't reproduced.

**3. The window behind the screens kept the launch theme (medium-low). Fixed.**
Screen transitions and predictive back show the window background, which was set once at launch. A switch from Sattva to Dusk would show white behind every transition until the app restarted. The theme effect now also sets the window background.

**4. A white starting window on Android 8 to 11 for Dusk (low-medium). Not reproduced.**
The concern: before Android 12 the system draws a starting window from the manifest theme (white) before app code runs. On the Android 8 emulator, a cold start from the launcher was screen-recorded and sampled at 20 frames a second. In Dusk the launcher fades straight into the dark screen (the blended frame is 28% dark, not white). In Sattva, the control, it fades into white, so the recording would have shown a white frame. Real Android 8 to 11 phones may draw it differently, so this goes into Nikhil's phone checks at the end. Separately, on Android 12 and later, the first launch after updating from 1.0 shows the default splash once, because `setSplashScreenTheme` hasn't run yet; every launch after that has the theme's splash.

**5. The words-or-icons test measured a different style from the one drawn (low). Fixed.**
`Text` merges MaterialTheme's style, which adds 0.5 sp letter spacing. The measurement used a bare `TextStyle`, so 8-letter words such as "Romanize" and "Sanskrit" were drawn about 4 sp wider than measured. The action bar and the language switch now measure with `LocalTextStyle.current` merged with their size and weight.

**6. Debug hooks ran again on every recreation (low). Fixed.**
The theme hook rewrote the theme in every `onCreate`, and the navigation hooks pushed their screens again after a rotation. Both now act on a fresh launch only (`savedInstanceState == null`). Checked on the Android 17 emulator: a launch into 4.7, two rotations, and one Back reaches Home.

**7. A drag past halfway counted as a verse change (low). Fixed.**
`currentPage` flips at half a drag, so a drag past halfway and back stopped the audio and saved the neighboring verse. The screen now follows `settledPage`, as iOS changes verse on release.

**8. Each share deleted every earlier card (low). Fixed.**
An upload or a nearby share could still be reading an earlier card. Only cards older than an hour are deleted now.

**9. The first frame's bar icons followed the system's dark mode (low). Fixed.**
`enableEdgeToEdge()` with automatic styles ran before the theme was known. `onCreate` now sets the saved theme's bar style directly, and the theme effect reuses the same function.

**10. Learn's outlined buttons used the accent for text (low, parity). Fixed.**
"Hear the Verse" and the small buttons use the main text color, as iOS does (LessonView.swift 309, 378). Disabled, they still fade.

**11. Onboarding uses the app's theme, not the system's (low, parity). Recorded.**
iOS uses the system colors, so its onboarding is dark in dark mode. Following the system on Android would also mean the window, the bars and the first-launch splash, for one screen seen once. Recorded in spec 13.12.

**12. iOS saves a commentary language it picked itself (low, parity). Fixed on iOS (Nikhil agreed, Dec 8).**
iOS's `onChange(of: selectedLanguage)` also fires when the screen sets the starting language, so with the app in Hindi, opening a verse saves Hindi, and commentary stays Hindi after the app switches to English. Android saves only on a tap. Nikhil agreed to fix iOS: it now saves the language only on a tap, as Android does (spec 16.3). It ships in iOS's next build.

**13. The contrast script didn't check the window colors (low, maintenance). Fixed.**
scripts/check_theme_contrast.py now also reads every `windowBackground` and `windowSplashScreenBackground` in res/values*/themes.xml and fails if one isn't its theme's background. It finds all 12. With a wrong Parchment splash color planted it failed, then passed once the file was restored.

## Commit-message claims

- d162818, "A Dusk launch now fades in dark; it started white": the Android 8 recording supports it (finding 4). On Android 12 and later it holds from the second launch after an update.
- 4367901, "Search lists stop above the keyboard": not true on Android 8 to 10 until finding 2's fix, and the Android 8 check didn't test it.
- c1953b4, "Buttons, notices and icons match iOS": the outlined buttons' text color didn't until finding 10's fix.
- e4a8a1d, "words when every word fits": the measurement was off by the letter spacing until finding 5's fix.
- aa4e224 cites "docs/android-1.2-spec.md 4.6". The adaptive icon is 4.2.6.

## Checked and found sound by the reviewer

The leaving rule for the arrow, system back and predictive back; rotation and a cancelled predictive back don't stop audio. Back with search open stays ahead of NavHost. Search state, focus and the chapter icon. The translator rule, the share translator, raw text and text format. The share card's sizes and spacing, height cap, memory catch, background rendering, cancellation, recycle and ClipData grant. The commentary cut's boundaries. The commentary's language order and starting choices. The action bar's TalkBack labels and states. Touch targets. Learn's cancellation handling, single setup, Listen played once, rotation check, thread catches, Android 13 bar and button colors. The theme colors. The adaptive icon's safe zone and the deleted PNGs.
