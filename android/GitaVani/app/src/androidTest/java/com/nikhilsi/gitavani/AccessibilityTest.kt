package com.nikhilsi.gitavani

import android.os.Build
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Google's accessibility checks (touch targets, contrast, labels) on every main screen, in a light and the dark theme
 * (docs/android-1.2-spec.md 12.3). They need Android 14 or later, so they skip on older emulators.
 */
@RunWith(AndroidJUnit4::class)
class AccessibilityTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Before fun needsApi34() = assumeTrue("accessibility checks need API 34+", Build.VERSION.SDK_INT >= 34)

    private fun check(theme: String, vararg extras: Pair<String, Any>, ready: () -> Unit) {
        TestApp.reset()
        TestApp.launch("theme" to theme, *extras).use {
            ready()
            compose.waitForIdle()
            compose.enableAccessibilityChecks()
            compose.onRoot().tryPerformAccessibilityChecks()
        }
    }

    private fun home(theme: String) = check(theme) { compose.waitForText("GitaVani") }
    private fun chapter(theme: String) = check(theme, "openChapter" to 2) { compose.waitForText("Verse 1 of 72") }
    private fun verse(theme: String) = check(theme, "openVerse" to "BG2.47") { compose.waitForText("Chapter 2, Verse 47") }
    private fun favorites(theme: String) =
        check(theme, "favorites" to "BG2.47,BG4.7", "openRoute" to "favorites") { compose.waitForText("Chapter 2, Verse 47") }
    private fun settings(theme: String) = check(theme, "openRoute" to "settings") { compose.waitForText("Font Size") }
    private fun about(theme: String) = check(theme, "openRoute" to "about") { compose.waitForText("Privacy") }
    private fun help(theme: String) = check(theme, "openRoute" to "help") {
        compose.waitUntil(15_000) { compose.onAllNodes(hasContentDescription("Back")).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun homeSattva() = home("sattva")
    @Test fun homeDusk() = home("dusk")
    @Test fun chapterSattva() = chapter("sattva")
    @Test fun chapterDusk() = chapter("dusk")
    @Test fun verseSattva() = verse("sattva")
    @Test fun verseDusk() = verse("dusk")
    @Test fun favoritesSattva() = favorites("sattva")
    @Test fun favoritesDusk() = favorites("dusk")
    @Test fun settingsSattva() = settings("sattva")
    @Test fun settingsDusk() = settings("dusk")
    @Test fun aboutSattva() = about("sattva")
    @Test fun helpSattva() = help("sattva")
}
