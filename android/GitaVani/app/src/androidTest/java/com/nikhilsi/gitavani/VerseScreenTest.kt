package com.nikhilsi.gitavani

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.core.content.IntentCompat
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The verse screen: the verse player, the leaving rule, per-verse state and share (spec 6.1, 6.2, 7.5, 7.8). */
@RunWith(AndroidJUnit4::class)
class VerseScreenTest {
    @get:Rule val compose = createEmptyComposeRule()

    @After fun restore() {
        TestApp.device.setOrientationNatural()
        TestApp.device.unfreezeRotation()
    }

    private fun waitForMusic(playing: Boolean) = compose.waitUntil(5_000) { TestApp.musicPlaying == playing }

    @Test fun backStopsTheVerse() {
        TestApp.reset()
        TestApp.launch("openVerse" to "BG2.47").use {
            compose.waitForLabel("Play audio")
            compose.onNodeWithContentDescription("Play audio").performClick()
            waitForMusic(true)
            compose.waitForLabel("Pause audio")
            TestApp.device.pressBack()
            compose.waitForText("GitaVani")
            waitForMusic(false)
        }
    }

    @Test fun settingsStopsTheVerse() {
        TestApp.reset()
        TestApp.launch("openVerse" to "BG2.47").use {
            compose.waitForLabel("Play audio")
            compose.onNodeWithContentDescription("Play audio").performClick()
            waitForMusic(true)
            compose.onNode(TestApp.button("Settings")).performClick()
            compose.waitForText("Settings")
            waitForMusic(false)
        }
    }

    @Test fun rotationKeepsTheVersePlaying() {
        TestApp.reset()
        TestApp.launch("openVerse" to "BG18.78").use {
            compose.waitForLabel("Play audio")
            compose.onNodeWithContentDescription("Play audio").performClick()
            waitForMusic(true)
            TestApp.device.setOrientationLeft()
            compose.waitForLabel("Pause audio")
            assertTrue("the verse stopped on rotation", TestApp.musicPlaying)
            TestApp.device.pressBack()
            waitForMusic(false)
        }
    }

    /** Per-verse state resets when the verse is left and revisited, as on iOS (spec 7.1.9; breaker step 4, finding 1). */
    @Test fun translationSwitchResetsOnRevisit() {
        TestApp.reset()
        TestApp.launch("openVerse" to "BG2.47").use {
            compose.waitForText("Chapter 2, Verse 47")
            compose.onAllNodesWithText("Hindi")[0].performClick()
            compose.onAllNodesWithText("Hindi")[0].assertIsSelected()
            // Away from the edges, where a swipe would be the system's back gesture.
            compose.onRoot().performTouchInput { swipeLeft(startX = centerX + width * 0.3f, endX = centerX - width * 0.3f) }
            compose.waitForText("Chapter 2, Verse 48")
            compose.onRoot().performTouchInput { swipeRight(startX = centerX - width * 0.3f, endX = centerX + width * 0.3f) }
            compose.waitForText("Chapter 2, Verse 47")
            compose.onAllNodesWithText("English")[0].assertIsSelected()
        }
    }

    /** The image card alone (PT 2.6). */
    @Test fun shareSendsTheImage() {
        val sent = share(verse = "BG2.47")
        assertEquals("image/png", sent.type)
    }

    /** A translation too tall for an image goes out as text (spec 7.8.4): Sri Shankaracharya's 18.66 runs 35,000 characters. */
    @Test fun shareSendsTextWhenTheCardWouldBeTooTall() {
        val sent = share(verse = "BG18.66", settings = mapOf("preferredEnglishAuthor" to "Sri Shankaracharya"))
        assertEquals("text/plain", sent.type)
        val text = sent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        assertTrue(text.startsWith("Bhagavad Gita, Chapter 18, Verse 66"))
        assertTrue(text.endsWith("Shared via GitaVani"))
    }

    /** Taps Share and returns the intent inside the system chooser, which is stubbed. */
    private fun share(verse: String, settings: Map<String, String> = emptyMap()): Intent {
        TestApp.reset(settings = settings)
        Intents.init()
        try {
            intending(hasAction(Intent.ACTION_CHOOSER)).respondWith(Instrumentation.ActivityResult(Activity.RESULT_OK, null))
            TestApp.launch("openVerse" to verse).use {
                compose.waitForLabel("Share verse")
                compose.onNodeWithContentDescription("Share verse").performClick()
                compose.waitUntil(15_000) { Intents.getIntents().any { it.action == Intent.ACTION_CHOOSER } }
                val chooser = Intents.getIntents().first { it.action == Intent.ACTION_CHOOSER }
                return IntentCompat.getParcelableExtra(chooser, Intent.EXTRA_INTENT, Intent::class.java)!!
            }
        } finally {
            Intents.release()
        }
    }
}
