package com.nikhilsi.gitavani

import android.content.Context
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The chapter's reading view (spec 7.4, PT 1.3). */
@RunWith(AndroidJUnit4::class)
class ReadingViewTest {
    @get:Rule val compose = createEmptyComposeRule()

    private val settings get() = TestApp.context.getSharedPreferences("gitavani_settings", Context.MODE_PRIVATE)
    private val progress get() = TestApp.context.getSharedPreferences("gitavani_progress", Context.MODE_PRIVATE)

    private fun waitForRow(n: Int) =
        compose.waitUntil(15_000) { compose.onAllNodes(TestApp.verseRow(n)).fetchSemanticsNodes().isNotEmpty() }

    /** One tap sets the app's language and that language's translator. */
    @Test fun translationMenuSetsLanguageAndTranslator() {
        TestApp.reset()
        TestApp.launch("openChapter" to 2).use {
            waitForRow(1)
            compose.onNodeWithContentDescription("Translation").performClick()
            compose.onNodeWithText("Swami Tejomayananda").performClick()
            compose.waitUntil(5_000) { settings.getString("defaultLanguage", "") == "hindi" }
            assertEquals("Swami Tejomayananda", settings.getString("preferredHindiAuthor", ""))
        }
    }

    @Test fun longPressPlaysFromThatVerse() {
        TestApp.reset()
        TestApp.launch("openChapter" to 2).use {
            waitForRow(1)
            compose.waitUntil(10_000) { compose.onAllNodesWithEnabledPlay().isNotEmpty() }
            // Bring verse 2 on screen on a small phone: lazy rows exist only once they show.
            compose.onRoot().performTouchInput { swipeUp(startY = centerY + height * 0.2f, endY = centerY - height * 0.2f) }
            waitForRow(2)
            compose.onNode(TestApp.verseRow(2)).performTouchInput { longClick() }
            compose.onNodeWithText("Play from This Verse").performClick()
            compose.waitForText("Verse 2 of 72")
            compose.waitUntil(8_000) { TestApp.musicPlaying }
            TestApp.device.pressBack()
            compose.waitUntil(8_000) { !TestApp.musicPlaying }
        }
    }

    /** Back from a verse the reader swiped on from: the chapter follows to that verse and saves it (PT 1.3). */
    @Test fun backFromASwipedVerseFollowsIt() {
        TestApp.reset()
        TestApp.launch("openChapter" to 2).use {
            waitForRow(1)
            compose.onNode(TestApp.verseRow(1)).performClick()
            compose.waitForText("Chapter 2, Verse 1")
            compose.onRoot().performTouchInput { swipeLeft(startX = centerX + width * 0.3f, endX = centerX - width * 0.3f) }
            compose.waitForText("Chapter 2, Verse 2")
            TestApp.device.pressBack()
            compose.waitForText("Verse 2 of 72")
            compose.waitUntil(5_000) { progress.getString("lastReadScreen", "") == "chapter" }
            assertEquals(2, progress.getInt("lastReadVerse", 0))
        }
    }

    /** Continue Reading to the verse screen: the verse opens on top of its chapter, and Back lands at that verse. */
    @Test fun continueReadingOpensTheVerseOverItsChapter() {
        TestApp.reset()
        TestApp.launch("openChapter" to 2, "verse" to 30, "open" to true).use {
            compose.waitForText("Chapter 2, Verse 30")
            TestApp.device.pressBack()
            compose.waitForText("Verse 30 of 72")
        }
    }

    /** The reader's own scrolling saves the place, with screen "chapter" (spec 7.4.10). */
    @Test fun scrollingSavesThePlace() {
        TestApp.reset()
        TestApp.launch("openChapter" to 2).use {
            waitForRow(1)
            repeat(3) { compose.onRoot().performTouchInput { swipeUp(startY = centerY + height * 0.3f, endY = centerY - height * 0.3f) } }
            compose.waitUntil(5_000) { progress.getString("lastReadScreen", "") == "chapter" }
            assertTrue(progress.getInt("lastReadVerse", 0) > 1)
            assertEquals(2, progress.getInt("lastReadChapter", 0))
        }
    }

    /** Home's Continue Reading opens the screen the reader was on (PT 2.5). */
    @Test fun continueReadingToTheChapter() {
        TestApp.reset()
        com.nikhilsi.gitavani.state.ReadingProgress.get(TestApp.context).update(2, 30, "chapter")
        TestApp.launch().use {
            compose.waitForText("Continue Reading")
            compose.waitForIdle()
            compose.onNodeWithText("Continue Reading").performClick()
            compose.waitForText("Verse 30 of 72")
            assertEquals(0, compose.onAllNodes(androidx.compose.ui.test.hasContentDescription("Play audio")).fetchSemanticsNodes().size)
        }
    }

    @Test fun continueReadingToTheVerse() {
        TestApp.reset()
        com.nikhilsi.gitavani.state.ReadingProgress.get(TestApp.context).update(2, 30, "verse")
        TestApp.launch().use {
            compose.waitForText("Continue Reading")
            compose.waitForIdle()
            compose.onNodeWithText("Continue Reading").performClick()
            compose.waitForText("Chapter 2, Verse 30")
            TestApp.device.pressBack()
            compose.waitForText("Verse 30 of 72")
        }
    }

    /** A double tap on Continue Reading opens the screens once: two Backs reach Home (final breaker, 3). */
    @Test fun doubleTapOnContinueReadingOpensOnce() {
        TestApp.reset()
        com.nikhilsi.gitavani.state.ReadingProgress.get(TestApp.context).update(2, 30, "verse")
        TestApp.launch().use {
            compose.waitForText("Continue Reading")
            compose.waitForIdle()
            // Two real taps about 100 ms apart, through the system's input, as a quick double tap is.
            val banner = TestApp.device.findObject(androidx.test.uiautomator.By.text("Continue Reading")).visibleCenter
            TestApp.device.click(banner.x, banner.y)
            TestApp.device.click(banner.x, banner.y)
            compose.waitForText("Chapter 2, Verse 30")
            TestApp.device.pressBack()
            compose.waitForText("Verse 30 of 72")
            TestApp.device.pressBack()
            compose.waitForText("Continue Reading")
            compose.waitForIdle()
            assertEquals(0, compose.onAllNodes(androidx.compose.ui.test.hasText("Verse 30 of 72")).fetchSemanticsNodes().size)
        }
    }

    private fun androidx.compose.ui.test.junit4.ComposeTestRule.onAllNodesWithEnabledPlay() =
        onAllNodes(androidx.compose.ui.test.hasContentDescription("Play") and androidx.compose.ui.test.isEnabled()).fetchSemanticsNodes()
}
