# Promise check: Android 1.2.0 and iOS 1.2.1

**Date:** Dec 9, 2026  
**Why:** the ios-testing card's layer 7. Everything said about the app is checked against the build before it ships.

## Android 1.2.0 (F-Droid and GitHub listing, Help, About)

| Claim | Where | Checked against |
|:-|:-|:-|
| A chapter opens with every verse top to bottom, each with one translation | changelogs/3.txt, description | ReadingVerseRow, ReadingViewTest |
| The word being chanted is highlighted | changelogs/3.txt, description | Word follow (step 8), ReadingLogic tests |
| Playback continues with the phone locked; the lock screen has controls | changelogs/3.txt, description | PlaybackService (Media3 session), ChapterPlayerTest |
| Speed from 0.25x to 2x | description | ReadingLogic.speeds |
| Learn on Android 13 and later, with Google's Hindi speech model | changelogs/3.txt, description, Help | The Android 13 checks in NavGraph and ChantListener |
| Word by word for 693 of the 701 verses | description | data/chant_data.json |
| Share a verse as an image card | changelogs/3.txt, description, Help | ShareCardRenderer, VerseScreenTest |
| No longer closes at launch on phones with little memory | changelogs/3.txt | The Android 8 emulator (48 MB heap): data ready in 165 to 200 ms |
| 11 translators, 17 commentators | description, About, onboarding | data/gita_data.json |
| No network calls, no data collected | About, description | The release APK asks for no network permission (ACCESS_NETWORK_STATE removed) |
| LGPL-3.0 through the author's Kaggle listing | About, description | Kaggle's API, Dec 8 |
| Help's 15 items | Help | iOS HelpView.swift, item for item with three Android swaps |
| Screenshots | fastlane phoneScreenshots | Taken from 1.2.0 on the Android 17 emulator, Dec 9 |

## iOS 1.2.1 (What's New, review notes)

| Claim | Checked against |
|:-|:-|
| Text has more contrast in every theme | #728 readability (beed097), scripts/check_theme_contrast.py |
| Buttons are bigger and easier to tap | 44-point targets (beed097), the sweep's audit |
| Large text sizes fit on the screen | SweepTests at XXXL and AX-XL on iPhone and iPad |
| The search keyboard no longer pops back up when you come back to a screen | WalkThroughTests (8e9b85f): Home's search left by a chapter row or Continue Reading, and a chapter's search after a verse. The chapter test guards the fix but can pass without it |
| The commentary language you choose is kept | 517f38e |
| No new features, permissions or data use | The diff since 1.2: the About link opens Safari like the others |

The App Store screenshots were retaken from 1.2.1 on Dec 9, on the iPhone 17 Pro Max and iPad Pro 13 Simulators, with Nikhil's OK. The Learn shot is 1.1's, taken on a phone during a chant: the Simulator can't run Learn.

## Corrections from the review (Dec 9)

- "Darker text in every theme" is wrong for Dusk: Dusk's gray text got lighter, which raises its contrast on the dark background. Primary text didn't change in any theme. The accurate claim is more contrast in every theme. Nikhil approved the new wording Dec 9. The iOS text says more contrast. The F-Droid changelog says it on main; the v1.2.0 tag keeps "darker".
- F-Droid's tablet screenshots (sevenInchScreenshots, tenInchScreenshots) were from 1.0. Retaken on main Dec 9 from 1.2.0 on the Pixel Tablet emulator (the 7-inch set at 1200x1920).
- The F-Droid phone screenshots in the tag show a shield, a phone icon and Wi-Fi without internet in the status bar. Retaken on main Dec 9 with a clean bar.
- The keyboard fix: the bug was leaving Home's search by a chapter row or Continue Reading and coming back, and a chapter's search after a verse. "After you open a verse" covered only the second. The approved wording covers both.

The F-Droid fixes on main ship with the next Android version: F-Droid reads the listing from the tagged commit.
