package com.nikhilsi.gitavani

import android.content.Context
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nikhilsi.gitavani.state.ReadingProgress
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** A chapter's search and its return rules (spec 7.4.7, PT 1.3 and 2.3). */
@RunWith(AndroidJUnit4::class)
class ChapterSearchTest {
    @get:Rule val compose = createEmptyComposeRule()

    private val progress get() = TestApp.context.getSharedPreferences("gitavani_progress", Context.MODE_PRIVATE)

    private fun waitForRow(n: Int) =
        compose.waitUntil(15_000) { compose.onAllNodes(TestApp.verseRow(n)).fetchSemanticsNodes().isNotEmpty() }

    /** The player bar's "Verse N of 72", as N. */
    private fun barVerse(): Int? = compose.onAllNodes(hasText(" of 72", substring = true)).fetchSemanticsNodes()
        .firstOrNull()?.config?.getOrNull(SemanticsProperties.Text)?.firstOrNull()?.text
        ?.let { Regex("""Verse (\d+) of 72""").find(it)?.groupValues?.get(1)?.toInt() }

    private fun search(text: String) {
        compose.onNode(TestApp.button("Search")).performClick()
        compose.onNode(hasSetTextAction()).performTextInput(text)
        Espresso.closeSoftKeyboard()
    }

    @Test fun searchHidesTheHeaderAndThePlayerBar() {
        TestApp.reset()
        TestApp.launch("openChapter" to 2).use {
            compose.waitUntil(15_000) { compose.onAllNodes(hasTestTag("chapter.summary")).fetchSemanticsNodes().isNotEmpty() }
            search("arjuna")
            compose.waitUntil(5_000) {
                compose.onAllNodes(hasTestTag("chapter.summary")).fetchSemanticsNodes().isEmpty() &&
                    compose.onAllNodes(hasTestTag("player.bar")).fetchSemanticsNodes().isEmpty()
            }
        }
    }

    /** "uvāca" is in the Roman letters only: found with them on, not with them off. */
    @Test fun searchLooksOnlyAtWhatIsShown() {
        TestApp.reset()
        TestApp.launch("openChapter" to 2).use {
            waitForRow(1)
            search("uvāca")
            // Filtered: 2.3 has no "uvāca", 2.1 has it in its Roman letters.
            compose.waitUntil(5_000) { compose.onAllNodes(TestApp.verseRow(3)).fetchSemanticsNodes().isEmpty() }
            waitForRow(1)
            compose.onNode(TestApp.button("Search")).performClick()      // closes it
        }
        TestApp.reset(settings = emptyMap())
        TestApp.context.getSharedPreferences("gitavani_settings", Context.MODE_PRIVATE).edit()
            .putBoolean("showTransliteration", false).commit()
        TestApp.launch("openChapter" to 2).use {
            waitForRow(1)
            search("uvāca")
            compose.waitForText("No results in this chapter")
        }
    }

    /** Closing search returns to the verse that was at the top before, and saves it as the place (SR 20). */
    @Test fun closingReturnsToTheVerseFromBefore() {
        TestApp.reset()
        TestApp.launch("openChapter" to 2).use {
            waitForRow(1)
            repeat(3) { compose.onRoot().performTouchInput { swipeUp(startY = centerY + height * 0.3f, endY = centerY - height * 0.3f) } }
            compose.waitUntil(5_000) { (barVerse() ?: 1) > 1 }
            val before = barVerse()!!
            search("arjuna")
            compose.waitUntil(5_000) { barVerse() == null }       // the bar hides while searching
            // Some other place, so only closing the search can put this verse back.
            ReadingProgress.get(TestApp.context).update(1, 1, "verse")
            compose.onNodeWithContentDescription("Close search").performClick()
            compose.waitUntil(5_000) { barVerse() == before }
            compose.waitUntil(5_000) { progress.getInt("lastReadVerse", 0) == before }
            assertEquals("chapter", progress.getString("lastReadScreen", ""))
        }
    }

    /** Back from a verse opened in search: search stays open, and closing it lands on that verse. */
    @Test fun backFromAResultKeepsSearchAndReturnsToTheResult() {
        TestApp.reset()
        TestApp.launch("openChapter" to 2).use {
            waitForRow(1)
            search("dhṛtarāṣṭra")
            waitForRow(6)                                             // 2.6 is the only match
            compose.onNode(TestApp.verseRow(6)).performClick()
            compose.waitForText("Chapter 2, Verse 6")
            TestApp.device.pressBack()
            compose.waitUntil(5_000) { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
            compose.onNode(hasSetTextAction()).assertTextContains("dhṛtarāṣṭra")
            compose.onNodeWithContentDescription("Close search").performClick()
            compose.waitUntil(5_000) { barVerse() == 6 }
        }
    }

    /** Back from a result keeps the results where they were, not back at the first match (breaker steps 7-9, 1). */
    @Test fun backFromAResultKeepsTheResultsScroll() {
        TestApp.reset()
        TestApp.launch("openChapter" to 2).use {
            waitForRow(1)
            search("arjuna")                                          // 10 matches; 2.1 is the first
            waitForRow(1)
            repeat(4) { compose.onRoot().performTouchInput { swipeUp(startY = centerY + height * 0.3f, endY = centerY - height * 0.3f) } }
            compose.waitUntil(5_000) { compose.onAllNodes(TestApp.verseRow(1)).fetchSemanticsNodes().isEmpty() }
            compose.onAllNodes(hasContentDescription("Verse ", substring = true))[0].performClick()
            compose.waitForLabel("Play audio")
            TestApp.device.pressBack()
            compose.waitUntil(5_000) { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
            Thread.sleep(1_000)
            compose.waitForIdle()
            assertEquals(0, compose.onAllNodes(TestApp.verseRow(1)).fetchSemanticsNodes().size)
        }
    }
}
