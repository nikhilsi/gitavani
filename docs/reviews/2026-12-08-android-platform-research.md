# Android rebuild research: platform, toolchain, Play rules

Read date for every web fact below: December 8, 2026, unless a line says otherwise.
Each fact ends with its source URL in brackets.
"Local check" means it was verified on this Mac on December 8, 2026, not on a web page.
Items marked UNCONFIRMED could not be confirmed from an official page.


## 1. Android versions and Play target API

**Latest stable Android**

- Android 17 (API level 37) is the latest major release. Google released it on June 16, 2026: "Today we're releasing Android 17 and making it available on most supported Pixel devices." [https://android-developers.googleblog.com/2026/06/Android-17.html]
- The newest quarterly release is Android 17 QPR2 (SDK 37.2), posted December 3, 2026: "available today on supported Google Pixel devices" and in emulator images. It "introduces no target-SDK behavior changes". To compile against it you set `compileSdk { version = release(37) { minorApiLevel = 2 } }` and keep `targetSdk = 37`. [https://developer.android.com/blog/posts/android-17-qpr-2-is-live-in-aosp]
- The AOSP codename table lists "Android17 QPR2 | 17 | API level 37.2 | 26Q4", "Android17 | 17 | API level 37 | 26Q2" and "Android16 QPR2 | 16 | API level 36.1 | 25Q4". The newest tag is android-17.0.0_r2 (build CP4A.261205.010, security patch 2026-12-05). [https://source.android.com/docs/setup/reference/build-numbers]
- Android 18 (API level 38) Beta 1 came out December 4, 2026, with Platform Stability "targeted for February". It is a beta, not stable. [https://developer.android.com/blog/posts/the-first-beta-of-android-18]

**Google Play target API requirement today**

- "Starting August 31 2026: New apps and app updates must target Android 16 (API level 36) or higher to be submitted to Google Play." [https://developer.android.com/google/play/requirements/target-sdk] [https://support.google.com/googleplay/android-developer/answer/11926878]
- "Existing apps must target Android 15 (API level 35) or higher to remain available to new users on devices running Android OS higher than your app's target API level." [same two URLs]
- Extensions could run to November 1, 2026. That date has passed. [https://developer.android.com/google/play/requirements/target-sdk]
- Consequence for this app: its targetSdk is 35, so Play will not accept a new app or an update from it until it targets 36 or higher (derived from the rule above).
- The July 15, 2026 policy announcement repeats that apps must "meet the latest target API level requirements by August 31, 2026". [https://support.google.com/googleplay/android-developer/answer/17134731]

**Next announced deadline**

- August 2027: "New and updated apps are required to target API level 37 (Android 17)." Source is the Play blog post of November 18, 2026. The exact day in August 2027 is UNCONFIRMED; the post gives only the month. [https://developer.android.com/blog/posts/google-play-adaptive-quality-standards]


## 2. Toolchain and library versions

**Android Gradle Plugin (AGP)**

- Latest stable: 9.5.3. The release notes list 9.5.3, 9.5.2, 9.5.1 and 9.5.0. [https://developer.android.com/build/releases/gradle-plugin]
- Google Maven confirms 9.5.3 as the newest stable (POM published November 25, 2026). The newest preview is 9.6.0-alpha08. [https://dl.google.com/android/maven2/com/android/tools/build/group-index.xml]
- AGP 9.5 compatibility: "The maximum API level that Android Gradle plugin 9.5 supports is API level 37." It needs Gradle 9.6.0 minimum and default, SDK Build Tools 36.0.0, and JDK 17 minimum and default. [https://developer.android.com/build/releases/gradle-plugin]
- Minimum AGP and Android Studio per API level [https://developer.android.com/build/releases/about-agp]:
  - API 36: AGP 8.9.1, Studio Meerkat 2024.3.1 Patch 1
  - API 36.1: AGP 8.13.0, Studio Narwhal 3 Feature Drop 2025.1.3
  - API 37.0: AGP 9.1.1, Studio Panda 3 2025.3.3 Patch 1
  - API 37.1: AGP 9.3.1, Studio Quail 4 2026.1.4
  - API 37.2: AGP 9.4.0, Studio Quail 4 2026.1.4
- The app's current AGP 8.9.1 is the minimum for compileSdk 36. It cannot compile against 37.

**Android Studio**

- Studio to AGP support: "Panda 2 | 2025.3.2 | 7.0-9.1" and "Rabbit 2 | 2026.2.2 | 7.1-9.5". The table also lists "Rabbit 3 | 2026.2.3 | 7.1-9.5". [https://developer.android.com/build/releases/about-agp]
- The releases page names "Android Studio Rabbit 2 | 2026.2.2 Patch 3" as "the latest version in the stable channel". Whether Rabbit 3 is stable is UNCONFIRMED; it may be a preview. [https://developer.android.com/studio/releases]
- Local check: this Mac has Android Studio Panda 2, 2025.3.2 (build AI-253.30387.90.2532.14935130, application info `full="Panda 2"`). Panda 2 supports AGP up to 9.1 and is older than the Panda 3 Patch 1 that API 37 needs. Using AGP 9.5 or compileSdk 37 therefore needs a Studio update to Rabbit 2 or newer.

**Gradle**

- Latest release: 9.9.3, built November 27, 2026. [https://services.gradle.org/versions/current] [https://services.gradle.org/versions/all]
- Running Gradle: "A JVM version between 17 and 27 is required to execute Gradle." [https://docs.gradle.org/current/userguide/compatibility.html]

**Kotlin**

- Latest stable: 2.5.0, "Released: December 2, 2026". The previous line ends at 2.4.21 (October 8, 2026). Next planned releases: "2.5.20: Planned for March 2027". [https://kotlinlang.org/docs/releases.html]
- Maven Central shows the Kotlin Gradle plugin `<release>2.5.0</release>` (updated 2026-12-02). [https://repo1.maven.org/maven2/org/jetbrains/kotlin/kotlin-gradle-plugin/maven-metadata.xml]
- Kotlin Gradle plugin (KGP) compatibility table [https://kotlinlang.org/docs/gradle-configure-project.html]:
  - KGP 2.5.0: Gradle 8.14 to 9.8.1, AGP 8.8.2 to 9.4.1
  - KGP 2.4.20 to 2.4.21: Gradle 7.6.3 to 9.7.0, AGP 8.5.2 to 9.3.1
- No published KGP row yet lists AGP 9.5 or Gradle 9.9 as fully supported. Whether KGP 2.5.0 works cleanly with AGP 9.5.x or Gradle 9.9.x is UNCONFIRMED.

**Built-in Kotlin in AGP 9**

- "Android Gradle plugin 9.0 introduces built-in Kotlin support and enables it by default. That means you no longer have to apply the `org.jetbrains.kotlin.android` (or `kotlin-android`) plugin." [https://developer.android.com/build/migrate-to-built-in-kotlin]
- "AGP 9.0 through 9.5: AGP has a runtime dependency on KGP 2.2.10, which acts as both the default and minimum version for built-in Kotlin." AGP 9.6 will default to 2.4.20. [same URL]
- "If your top-level `plugins` block already declares another Kotlin Gradle plugin, such as `org.jetbrains.kotlin.plugin.compose`, `org.jetbrains.kotlin.plugin.serialization` ... with a version of 2.2.10 or higher, Gradle aligns KGP to that version automatically." [same URL]
- The opt-out `android.builtInKotlin=false` is temporary: "you won't be able to disable built-in Kotlin in AGP 10.0." [same URL]

**Compose BOM**

- Latest: 2026.12.00 (the page's own snippet uses `androidx.compose:compose-bom:2026.12.00`). [https://developer.android.com/develop/ui/compose/bom]
- The BOM POM (published December 2, 2026) maps compose ui, runtime, foundation and animation to 1.13.1 and material3 to 1.5.0. [https://dl.google.com/android/maven2/androidx/compose/compose-bom/2026.12.00/compose-bom-2026.12.00.pom]

**AndroidX and other libraries**

- Navigation Compose: 2.10.2, released September 23, 2026. [https://developer.android.com/jetpack/androidx/releases/navigation]
  - Navigation 3 (`androidx.navigation3`) latest stable is 1.2.2. [https://dl.google.com/android/maven2/androidx/navigation3/group-index.xml]
- Media3: 1.11.1, released September 10, 2026. 1.12.0-rc01 came out November 25, 2026. The 1.12.0-alpha01 notes say "Increase Gradle `minSdk` to 24." [https://developer.android.com/jetpack/androidx/releases/media3]
- Lifecycle: 2.11.1, released November 18, 2026. The minSdk moved from 21 to 23 in 2.10.0. [https://developer.android.com/jetpack/androidx/releases/lifecycle]
- core-ktx: 1.19.1, released September 23, 2026. "core-ktx APIs have been merged into the core library ... core-ktx is now an empty artifact for compatibility." [https://developer.android.com/jetpack/androidx/releases/core]
- activity-compose: 1.13.0, released March 11, 2026 (newer builds are alphas only). [https://developer.android.com/jetpack/androidx/releases/activity]
- kotlinx-serialization: 1.13.0, released November 11, 2026. "This release is based on Kotlin 2.4.10." [https://github.com/Kotlin/kotlinx.serialization/releases] [https://repo1.maven.org/maven2/org/jetbrains/kotlinx/kotlinx-serialization-json/maven-metadata.xml]
- DataStore (not asked, but the app uses it): 1.3.0 stable (POM published October 21, 2026). [https://dl.google.com/android/maven2/androidx/datastore/group-index.xml]
- All AndroidX versions above match the maven.google.com group indexes as of December 8, 2026. [https://dl.google.com/android/maven2/androidx/<group>/group-index.xml]

**JDK**

- AGP 9.5 needs JDK 17 (minimum and default). [https://developer.android.com/build/releases/gradle-plugin]
- Android Studio ships the JetBrains Runtime (JBR) and recommends using it. [https://developer.android.com/build/jdks]
- Local check: the bundled JBR on this Mac is OpenJDK 21.0.9.


## 3. Behavior changes that matter when targeting 36 and 37

**Edge-to-edge**

- Android 15 enforced edge-to-edge for apps targeting 35. "For apps targeting Android 16 (API level 36), `R.attr#windowOptOutEdgeToEdgeEnforcement` is deprecated and disabled, and your app can't opt-out of going edge-to-edge." [https://developer.android.com/about/versions/16/behavior-changes-16]
- So yes, the opt-out is gone at targetSdk 36. It still works only when a 36-targeting app runs on an Android 15 device. [same URL]

**Predictive back**

- For apps targeting 36 on Android 16+, the predictive back animations are on by default, "`onBackPressed` is not called and `KeyEvent.KEYCODE_BACK` is not dispatched anymore."
- The temporary opt-out is `android:enableOnBackInvokedCallback="false"`. [https://developer.android.com/about/versions/16/behavior-changes-16]

**Large screens (orientation and resizability)**

- Targeting 36: "orientation, resizability, and aspect ratio restrictions no longer apply on displays with smallest width >= 600dp." `screenOrientation`, `resizableActivity`, `minAspectRatio` and `maxAspectRatio` are ignored there.
- A temporary opt-out exists at 36 (`android.window.PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY`). Games and screens under sw600dp are excepted. [https://developer.android.com/about/versions/16/behavior-changes-16]
- Targeting 37: "this opt-out will no longer be available for apps that target Android 17 (API level 37) or higher." [https://developer.android.com/about/versions/17/behavior-changes-17]
- Play adds a quality rule. From April 2027, apps must meet Tier 3 of the adaptive quality guidelines for foldables: fill the display without letterboxing, and keep state (including media playback) across rotation, fold and resize. Apps that miss it "will no longer be able to publish or update on Google Play". [https://developer.android.com/blog/posts/google-play-adaptive-quality-standards]

**Foreground services for media playback**

- Since Android 14 every foreground service needs a declared type. For media the type is `mediaPlayback`, with the `FOREGROUND_SERVICE_MEDIA_PLAYBACK` permission and the `FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK` constant. "Runtime prerequisites: None." [https://developer.android.com/develop/background-work/services/fgs/service-types]
- "Apps that target Android 15 or higher are not allowed to launch a media playback foreground service from a `BOOT_COMPLETED` broadcast receiver." [same URL]
- The same page lists no time limit for `mediaPlayback`. It does list 6 hours per 24 for `mediaProcessing` and about 3 minutes for `shortService`. [same URL]

**Audio focus**

- "If an app targets Android 15 (API level 35) or higher, it cannot request audio focus unless it's the top app or running a foreground service." Otherwise the request returns `AUDIOFOCUS_REQUEST_FAILED`. [https://developer.android.com/media/optimize/audio-focus]
- From Android 12, the system manages focus and fades out the losing app. With ExoPlayer, call `setAudioAttributes(..., handleAudioFocus = true)` and "your app shouldn't include any code for requesting or responding to audio focus changes." [same URL]
- The guide says apps that play speech should use `CONTENT_TYPE_SPEECH`. Speech is not auto-ducked; "the app should pause instead". [same URL]

**Background audio hardening (Android 17)**

For all apps on Android 17, whatever their target:

- Background audio interactions "must have a visible activity or must be running a foreground service that is not of type `SHORT_SERVICE`."
- Violations fail silently. Playback and volume calls do nothing, and audio focus returns `AUDIOFOCUS_REQUEST_FAILED`.
- Source: [https://developer.android.com/about/versions/17/changes/bg-audio]

For apps targeting 37:

- In the background, the app needs a foreground service "that has while-in-use (WIU) capabilities", meaning one started while the app is visible or from a user action. [same URL]

Google's mitigation advice:

- "Use the media3 jetpack library's `MediaSessionService` ... your app is not likely to be impacted ... due to the library assisting in managing the playback lifecycle."
- "If you're not leveraging the media3 library, you will need to manually start a `mediaPlayback` FGS. Always start a foreground service while the app is in the foreground if background audio may occur." [same URL]
- To test: `adb shell cmd audio set-enable-hardening <enable|disable|throw>`. [same URL]

**Notification permission (Android 13+)**

- Media session notifications are exempt: "Notifications related to media sessions are exempt from this behavior change." [https://developer.android.com/develop/ui/views/notifications/notification-permission]
- "Apps don't need to request the `POST_NOTIFICATIONS` permission in order to launch a foreground service." [same URL]
- If the permission is denied, foreground service notices still appear in the Task Manager but not in the notification drawer. [same URL]

**16 KB page size**

- "all apps targeting Android 15 (API level 35) and higher must support 16 KB memory page sizes on 64-bit devices on Google Play. Starting February 1, 2027, if your app updates don't support 16 KB memory page sizes, you won't be able to release these updates." [https://developer.android.com/guide/practices/page-sizes]
- "If your app only uses code written in the Java programming language or in Kotlin, including all libraries or SDKs, then your app already supports 16 KB devices." [same URL]
- With AGP 8.5.1+ and 16 KB-ready prebuilts, the app is "16 KB compatible by default". [same URL]
- Local check: this app is not pure Kotlin at the binary level. Its existing release APK (built February 19, 2026) contains `libandroidx.graphics.path.so` (from Compose) and `libdatastore_shared_counter.so` (from DataStore).
  - `zipalign -c -P 16 -v 4` reported "Verification successful".
  - The arm64-v8a and x86_64 ELF LOAD segments are aligned at 16384.
  - So that build passes. The RELRO check was not run, and a rebuild with new library versions should be checked again.

**App size and Play Asset Delivery**

Play size limits [https://support.google.com/googleplay/android-developer/answer/9859372]:

- "Base module | 500MB"
- "Individual asset packs | 1.5GB"
- "Cumulative total for all modules and install-time asset packs | 4GB"
- "Cumulative total for asset packs delivered on-demand or fast-follow | 30GB"
- "All Google Play size limits are based on the compressed download size."

Older text on the app bundle page still says "New apps larger than 200 MB are now supported by either Play Feature Delivery or Play Asset Delivery". The Help Center table above is the current limit. [https://developer.android.com/guide/app-bundle]

Asset packs and F-Droid:

- Install-time asset packs are read with the plain `AssetManager`, with no Play library. [https://developer.android.com/guide/playcore/asset-delivery/integrate-java]
- Fast-follow and on-demand packs need `com.google.android.play:asset-delivery`, which falls under the Play Core SDK terms. [same URL] [https://developer.android.com/guide/playcore/asset-delivery]
- That library would conflict with F-Droid. The app does not need it at its size.

Local check: the existing release APK is 140,836,622 bytes (about 141 MB), well under the 500 MB base limit.

**Speech recognition**

- Since Android 11: "If you use Text-to-speech or Speech Recognition services, you will need to add queries elements for services to the manifest file." [https://developer.android.com/google/play/requirements/target-sdk]
- The Android 16 and 17 behavior change pages read for this report list no change to `SpeechRecognizer`.
- The Android 17 audio hardening list covers playback, focus and volume APIs, not recording. [https://developer.android.com/about/versions/17/changes/bg-audio]
- A full check of SpeechRecognizer changes across 16 and 17 is UNCONFIRMED (not every release note was read).

**Other Android 17 items that apply to all apps**

- App memory limits based on device RAM. Kills show as `REASON_MEMORY_LIMITER` from 37.2. [https://developer.android.com/about/versions/17/behavior-changes-all]
- Android 18 Beta adds soft memory limits for processes running a `mediaPlayback` service with no visible UI. [https://developer.android.com/blog/posts/the-first-beta-of-android-18]
- Google Play Android Vitals memory thresholds start February 2027. [https://developer.android.com/blog/posts/the-first-beta-of-android-18]


## 4. Background audio with lock screen and notification controls

**What Google recommends**

- The Android 17 hardening page recommends Media3 `MediaSessionService` as the first mitigation. A platform `MediaPlayer` app must start a `mediaPlayback` foreground service itself, while the app is in the foreground. [https://developer.android.com/about/versions/17/changes/bg-audio]
- "Jetpack Media3 is the new home for media libraries". `ExoPlayer` is "the default implementation of the `Player` interface in Media3". [https://developer.android.com/media/media3]
- No official page read for this report says platform `MediaPlayer` is deprecated. UNCONFIRMED either way.

**What the Media3 setup needs** [https://developer.android.com/media/media3/session/background-playback]

- Permissions `FOREGROUND_SERVICE` and `FOREGROUND_SERVICE_MEDIA_PLAYBACK`.
- A `<service>` with `android:foregroundServiceType="mediaPlayback"`, `android:exported="true"`, and an intent filter for `androidx.media3.session.MediaSessionService` (plus `android.media.browse.MediaBrowserService` for older clients).
- The Player and MediaSession are built in `onCreate()`, released in `onDestroy()`, and returned from `onGetSession()`.

**The notification**

- "A `MediaSessionService` automatically creates a `MediaNotification` for you". It is a MediaStyle notification kept in sync with the session, and it shows title, artist and artwork from `MediaMetadata`.
- "Starting with API 33, the System UI media notification is populated from the data in the media session." Custom notification providers only take effect before API 33.
- "If the player is paused, stopped or failed for more than 10 minutes without further user interactions, the service is automatically transitioned out of the foreground service state."
- Playback resumption after reboot is opt-in, through `MediaButtonReceiver` plus `onPlaybackResumption()`.
- Source for all four: [same URL]

**Playback speed**

- Media3 `Player.setPlaybackSpeed(float speed)`: "Changes the rate at which playback occurs". It is gated by `COMMAND_SET_SPEED_AND_PITCH`. [https://developer.android.com/reference/androidx/media3/common/Player]
- The platform `MediaPlayer` equivalent (`setPlaybackParams`) was not checked in this session. UNCONFIRMED.

**Play Console declaration for the mediaPlayback foreground service**

- "If your app targets Android 14 or higher, you'll need to declare your app's foreground service types in the Play Console's app content page (Policy > App content)." [https://developer.android.com/develop/background-work/services/fgs/service-types]
- Required for each type [https://support.google.com/googleplay/android-developer/answer/13392821]:
  - a description of the feature
  - the user impact if it is deferred or interrupted
  - a link to a video demonstrating the feature
  - a use case
- For Media Playback, the video must show the user starting playback; "any automatic soundtracks that play when you open an app do not qualify". [same URL]
- Whether Media3 apps are exempt from the declaration is not stated (no exemption found). Plan on declaring it.

**Is Media3 open source (F-Droid)?**

- Media3 is Apache-2.0. [https://github.com/androidx/media]
- Its LICENSE file begins "Apache License Version 2.0, January 2004". [https://raw.githubusercontent.com/androidx/media/release/LICENSE]
- The Google Maven POMs for 1.11.1 declare "The Apache Software License, Version 2.0". [https://dl.google.com/android/maven2/androidx/media3/media3-exoplayer/1.11.1/media3-exoplayer-1.11.1.pom] [https://dl.google.com/android/maven2/androidx/media3/media3-session/1.11.1/media3-session-1.11.1.pom]
  - `media3-exoplayer` depends only on other media3 modules and AndroidX.
  - `media3-session` depends on media3, AndroidX and kotlin-stdlib.
  - `media3-common` pulls in Guava (`com.google.guava:guava:33.3.1-android`).
- Avoid `media3-cast`: it depends on `com.google.android.gms:play-services-cast-framework:22.3.1`, which is proprietary. [https://dl.google.com/android/maven2/androidx/media3/media3-cast/1.11.1/media3-cast-1.11.1.pom]
- F-Droid's own policy (not a Google source):
  - "Applications can download prebuilt FLOSS binaries with specific conditions from trusted Maven repositories".
  - Google Play Services and Firebase are "strictly forbidden".
  - Source: [https://f-droid.org/docs/Inclusion_Policy/]
- Whether F-Droid accepts the specific Media3 plus Guava set in practice is UNCONFIRMED until an F-Droid build runs.


## 5. Google Play requirements for a free app with no ads and no data collection

**App content declarations**

- Privacy policy: required for every app, "even if your app doesn't access personal or sensitive user data or target children". [https://support.google.com/googleplay/android-developer/answer/9859455]
- Ads: "You must declare whether your app contains ads." [same URL]
- Target audience: "You must declare your app's target age group." Choosing under-13 brings in the Families policy. [https://support.google.com/googleplay/android-developer/answer/9867159]
- Content rating: "You must complete the content rating questionnaire for each new app". "Apps without a content rating will be removed from the Play Store." Redo it only if changes affect the answers. [https://support.google.com/googleplay/android-developer/answer/9898843]
  - The July 2026 policy update clarifies that Play does not allow unrated apps. [https://support.google.com/googleplay/android-developer/answer/17134731]

**Data safety**

- "All developers that have an app published on Google Play must complete the Data safety form", even with no data collected. Answer "No" to collection. A privacy policy is "required to complete the Data safety form". [https://support.google.com/googleplay/android-developer/answer/10787469]
- "Collect" means "transmitting data from your app off a user's device". Data "only processed locally on the user's device" need not be disclosed. [same URL]
- So on-device speech recognition audio is not "collected", if it never leaves the device. Whether the platform recognizer the app binds to keeps audio fully on device depends on that recognizer. UNCONFIRMED for this report.

**Foreground service declaration**

- See section 4. [https://support.google.com/googleplay/android-developer/answer/13392821]

**New organization account**

- "You can't create an organization developer account without a valid D-U-N-S number." A new D-U-N-S "can take up to 30 days".
- Requirements: organization name, address, phone and website, a contact name, a one-time registration fee, and verified contact email, contact phone, developer email and developer phone.
- Source: [https://support.google.com/googleplay/android-developer/answer/13628312]
- The 12 testers for 14 days closed-test rule is stated for "personal accounts created after November 13, 2023". [https://support.google.com/googleplay/android-developer/answer/14151465]
  - The official page does not mention organization accounts. That organization accounts are exempt is UNCONFIRMED from Google; only third-party sites say so.

**Android developer verification (apps also distributed outside Play)**

Enforcement so far [https://developer.android.com/developer-verification] [https://developer.android.com/developer-verification/guides]:

- Since September 30, 2026, enforced for installs from seven participating stores (Google Play, Honor, OPlus, Samsung, Transsion, vivo, Xiaomi) on certified devices in Brazil, Indonesia, Singapore and Thailand.

Global rollout [https://developer.android.com/blog/posts/android-developer-verification-2027]:

- "Our global rollout will begin in January 2027" with the same seven distributors.
- It then expands gradually "to cover all installation sources on certified Android devices over several months". That includes F-Droid and GitHub downloads.

Play apps [https://developer.android.com/developer-verification/guides/google-play-console]:

- "For most Play developers, no new action is required for identity verification."
- "when you create an app in the Google Play Console, Google Play automatically registers the package name and links it to your account."
- Play Console is also where you register builds distributed outside Play.

Open-source repositories that re-sign the app, as F-Droid does [https://developer.android.com/developer-verification/guides/open-source-app-registration]:

- Register the package, then add the repository's SHA-256 signing certificate as an extra key.
- For an existing app, ownership proof can require putting an `adi-registration.properties` snippet in `assets`, publishing that version, and uploading the store-built APK.

Signing keys, ADB and advanced flow [https://developer.android.com/developer-verification/guides/faq]:

- "The Android Developer Console lets you add and verify multiple signing keys for a single package." This covers a GitHub build signed with the developer's own key.
- "Apps installed using ADB won't require verification."
- Users can install unregistered apps through a one-time "advanced flow". It involves developer mode, a restart and a 24-hour wait.
- "If you use Play App Signing ... Your eligible apps will be part of the automatic registration process."
- "If you lose your signing key you won't be able to register your packages."

Open question: how package registration follows an app transferred between two Play developer accounts is UNCONFIRMED (not researched).

**Other 2026 changes**

- July 15, 2026 policy update: register Play apps in Play Console for developer verification; content ratings clarification; target API by August 31, 2026; User Data policy now covers third-party AI integrations. [https://support.google.com/googleplay/android-developer/answer/17134731]
- From April 2027 (Play blog of November 18, 2026) [https://developer.android.com/blog/posts/google-play-adaptive-quality-standards]:
  - Tier 3 adaptive quality on foldables.
  - "3 foldable screenshots in addition to the standard 2 phone screenshots" for new apps and listing updates.
- February 1, 2027: 16 KB page size support required for updates. [https://developer.android.com/guide/practices/page-sizes]
- August 2027: target API 37. [https://developer.android.com/blog/posts/google-play-adaptive-quality-standards]


## 6. Tooling on a Mac with no command-line JDK

**Using Android Studio's bundled JDK for Gradle**

- "If you run Gradle in a terminal ... the `JAVA_HOME` environment variable (if set) determines which JDK runs the Gradle scripts. If `JAVA_HOME` is not set, it uses the `java` command on your `PATH`." [https://developer.android.com/build/jdks]
- The AGP error text on that page names three fixes: "changing the IDE settings", "changing the JAVA_HOME environment variable", and "changing `org.gradle.java.home` in `gradle.properties`". [same URL]
- In Studio, the `GRADLE_LOCAL_JAVA_HOME` macro "uses the `java.home` property in the `.gradle/config.properties` file which defaults to the JetBrains Runtime". Studio Panda 1+ uses Gradle Daemon JVM criteria for new projects. [same URL]
- The official page does not give the macOS path. Local check: the JBR is at `/Applications/Android Studio.app/Contents/jbr/Contents/Home` (OpenJDK 21.0.9). `/usr/libexec/java_home` finds no system Java.
- So for terminal builds: `export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"`. JDK 21 meets AGP 9.5's JDK 17 minimum and Gradle's 17 to 27 range.

**Installing an emulator system image**

- Google now marks `sdkmanager` and `avdmanager` as deprecated in favor of the Android CLI (`android sdk [install|list|update|remove]`, `android emulator [create|remove]`). [https://developer.android.com/tools/sdkmanager] [https://developer.android.com/tools/avdmanager] [https://developer.android.com/tools/agents/android-cli/commands/sdk]
- Both old tools still work. sdkmanager syntax: `sdkmanager "platform-tools" "platforms;android-36"`. [https://developer.android.com/tools/sdkmanager]
- avdmanager syntax: `avdmanager create avd -n name -k "sdk_id"`. [https://developer.android.com/tools/avdmanager]
- Local check: this Mac has `~/Library/Android/sdk/cmdline-tools/latest` (version 12.0, with 24.0 available) and is arm64 (Apple Silicon). A live `sdkmanager` listing run with the JBR as `JAVA_HOME` showed these package IDs:
  - `platforms;android-37.0`, `platforms;android-37.2`, `build-tools;37.0.0`, `emulator` 37.3.10 (36.4.10 installed), `platform-tools` 37.0.3
  - `system-images;android-37.0;google_apis_playstore;arm64-v8a` and `system-images;android-37.0;google_apis;arm64-v8a`
  - for 37.1 and 37.2, only 16 KB page-size images: `system-images;android-37.2;google_apis_playstore_ps16k;arm64-v8a`
- Commands built from those IDs (not run, and not copied from a Google page):
  - `export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"`
  - `~/Library/Android/sdk/cmdline-tools/latest/bin/sdkmanager "platform-tools" "emulator" "platforms;android-37.0" "build-tools;37.0.0" "system-images;android-37.0;google_apis_playstore;arm64-v8a"`
  - `~/Library/Android/sdk/cmdline-tools/latest/bin/avdmanager create avd -n api37 -k "system-images;android-37.0;google_apis_playstore;arm64-v8a"`
- Exact `android emulator create` arguments for the newer Android CLI: UNCONFIRMED (page not read).


## UNCONFIRMED items in one place

1. The exact day in August 2027 for the target API 37 requirement (only the month is published).
2. Whether Android Studio Rabbit 3 (2026.2.3) is stable; the releases page names Rabbit 2 Patch 3 as stable.
3. Whether KGP 2.5.0 is fully supported with AGP 9.5.x or Gradle 9.9.x (the KGP table stops at AGP 9.4.1 and Gradle 9.8.1).
4. Whether organization accounts are exempt from the 12 tester, 14 day closed-test rule.
5. Whether any official page deprecates platform `MediaPlayer`, and the platform `MediaPlayer` speed API.
6. Whether Media3 apps are exempt from the Play Console foreground service declaration (no exemption found).
7. Whether the platform speech recognizer the app uses keeps audio fully on device (this matters for the Data safety answers).
8. Whether F-Droid's build server accepts the Media3 plus Guava dependency set without anti-features.
9. How developer verification package registration follows an app moved between Play developer accounts.
10. The syntax of `android emulator create` in the Android CLI.
11. Any SpeechRecognizer behavior change in 16 or 17 outside the pages read.
