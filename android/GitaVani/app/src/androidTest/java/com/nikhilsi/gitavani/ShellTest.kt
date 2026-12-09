package com.nikhilsi.gitavani

import android.content.Context
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Onboarding, the unknown-verse screen and the debug hooks (spec 7.1, 7.2, 4.2.7). */
@RunWith(AndroidJUnit4::class)
class ShellTest {
    @get:Rule val compose = createEmptyComposeRule()

    @After fun restoreRotation() {
        TestApp.device.setOrientationNatural()
        TestApp.device.unfreezeRotation()
    }

    @Test fun onboardingPagesThenSkipReachesHome() {
        TestApp.reset(seenOnboarding = false)
        TestApp.launch().use {
            compose.waitForText("Welcome to GitaVani")
            compose.onNodeWithText("Next").performClick()
            compose.waitForText("Multiple Translations")
            compose.onNodeWithText("Skip").performClick()
            compose.waitForText("GitaVani")
            val prefs = TestApp.context.getSharedPreferences("gitavani_settings", Context.MODE_PRIVATE)
            assertTrue(prefs.getBoolean("hasSeenOnboarding", false))
        }
    }

    @Test fun unknownVerseShowsVerseNotFound() {
        TestApp.reset()
        TestApp.launch("openVerse" to "BG99.1").use {
            compose.waitForText("Verse not found")
        }
    }

    /** The hooks act once: after two rotations a single Back still reaches Home (breaker step 4, finding 6). */
    @Test fun hooksDontRunAgainAfterRotation() {
        TestApp.reset()
        TestApp.launch("openVerse" to "BG4.7").use {
            compose.waitForText("Chapter 4, Verse 7")
            TestApp.device.setOrientationLeft()
            compose.waitForText("Chapter 4, Verse 7")
            TestApp.device.setOrientationNatural()
            compose.waitForText("Chapter 4, Verse 7")
            TestApp.device.pressBack()
            compose.waitForText("GitaVani")
        }
    }
}
