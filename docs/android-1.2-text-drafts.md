# Android 1.2: text for Nikhil's OK

**Date:** Dec 8, 2026
**Why:** spec 7.7 and 4.2.8. App and store text is drafted here and built only after Nikhil's OK (writing rule 28).

## 1. Help (both apps' items, Android wording)

Android's Help is older than iOS's and says share sends text. The proposal: iOS's 15 items word for word. Three items change where iOS names its own pieces.

| Item | iOS says | Android would say |
|:-|:-|:-|
| 1. Read a Chapter | "...commentary and Learn (iOS 27)." | "...commentary and Learn (Android 13 and later)." |
| 7. Learn to Chant | "Learn needs iOS 27 and a one-time download from Apple." | "Learn needs Android 13 or later and a one-time download from Google." |
| 13. Adjust Font Size | "The app also responds to your system Dynamic Type setting." | "Text also grows with your phone's font size setting." |

Every other item stays as iOS has it. That includes Share ("...share a verse as a themed image card..."). Android now shares that card too.

## 2. About: the license line (both apps)

Now: "Verse data is used under the LGPL-3.0 license. The original Sanskrit shlokas of the Bhagavad Gita are ancient public domain text."

Proposed: "Verse data is used under the LGPL-3.0 license. Its author Pt. Prashant Tripathi publishes it under that license on Kaggle. The original Sanskrit shlokas of the Bhagavad Gita are ancient public domain text." Then a link named "Kaggle listing" to https://www.kaggle.com/datasets/ptprashanttripathi/bhagavad-gita-api-database. It sits next to the existing "Vedic Scriptures Project" link.

## 3. Onboarding

Android now shows iOS's welcome screens word for word, as live on iOS. Each page has a title, a subtitle and a paragraph. Writing rule 28 (Nov 28) asks to avoid that stack. The proposal: keep them for 1.2 so both apps match. Rewrite both together in a later version.

## 4. F-Droid changelog for 1.2.0 (fastlane/metadata/android/en-US/changelogs/3.txt)

Under 500 characters, as F-Droid asks:

"New: listen to a whole chapter. A chapter now opens with every verse top to bottom. Each verse shows one translation. Tap Play to hear the chapter. The word being chanted lights up. Playback continues with the phone locked. The lock screen has controls. Also new: share a verse as an image card. Text is darker in every theme. The app no longer closes at launch on phones with little memory."

The Play Store's "What's new" would use the same text when the release goes to Play.
