package com.nikhilsi.gitavani

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import org.junit.Assert.assertEquals
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Home's and a chapter's search: open, focus, Back, leaving and coming back (spec 7.1.5, 7.1.9, 7.3). */
@RunWith(AndroidJUnit4::class)
class SearchTest {
    @get:Rule val compose = createEmptyComposeRule()

    private fun field() = compose.onNode(hasSetTextAction())
    private fun noField() = compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)

    private fun openSearch(text: String) {
        compose.onNode(TestApp.button("Search")).performClick()
        field().assertIsFocused()
        field().performTextInput(text)
    }

    @Test fun homeSearchFocusesAndBackClosesItFirst() {
        TestApp.reset()
        TestApp.launch().use {
            compose.waitForText("GitaVani")
            openSearch("karma")
            compose.waitForText(" results", substring = true)
            Espresso.closeSoftKeyboard()
            TestApp.device.pressBack()
            compose.waitUntil(5_000) { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isEmpty() }
            compose.waitForText("GitaVani")
        }
    }

    @Test fun homeClosesAOneLetterSearchOnLeaving() {
        TestApp.reset()
        TestApp.launch().use {
            compose.waitForText("GitaVani")
            openSearch("k")
            Espresso.closeSoftKeyboard()
            compose.onNode(TestApp.button("Settings")).performClick()
            compose.waitForText("Settings")
            TestApp.device.pressBack()
            compose.waitForText("GitaVani")
            noField()
        }
    }

    @Test fun homeKeepsASearchForTheWayBackFromAResult() {
        TestApp.reset()
        TestApp.launch().use {
            compose.waitForText("GitaVani")
            openSearch("karma")
            compose.waitForText(" results", substring = true)
            Espresso.closeSoftKeyboard()
            compose.onAllNodes(hasText(", Verse ", substring = true))[0].performClick()
            compose.waitForLabel("Play audio")
            TestApp.device.pressBack()
            compose.waitForText(" results", substring = true)
            field().assertTextContains("karma")
        }
    }

    /** The chapter's search icon clears the search when it hides it; it used to leave the list filtered. */
    @Test fun chapterSearchIconClearsTheFilter() {
        TestApp.reset()
        TestApp.launch("openChapter" to 2).use {
            compose.waitUntil(15_000) { compose.onAllNodes(TestApp.verseRow(1)).fetchSemanticsNodes().isNotEmpty() }
            openSearch("dhritarashtra")
            compose.waitUntil(5_000) { compose.onAllNodes(TestApp.verseRow(1)).fetchSemanticsNodes().isEmpty() }
            compose.onNode(TestApp.button("Search")).performClick()
            compose.waitUntil(15_000) { compose.onAllNodes(TestApp.verseRow(1)).fetchSemanticsNodes().isNotEmpty() }
            noField()
        }
    }

    @Test fun chapterBackClosesSearchFirst() {
        TestApp.reset()
        TestApp.launch("openChapter" to 2).use {
            compose.waitUntil(15_000) { compose.onAllNodes(TestApp.verseRow(1)).fetchSemanticsNodes().isNotEmpty() }
            openSearch("arjuna")
            Espresso.closeSoftKeyboard()
            TestApp.device.pressBack()
            compose.waitUntil(5_000) { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isEmpty() }
            compose.onNodeWithContentDescription("Back").performClick()
            compose.waitForText("GitaVani")
        }
    }

    /** Back from a result keeps Home's results where they were, with no "No results" on the way (final breaker, 1). */
    @Test fun homeKeepsTheResultsScrollOnReturn() {
        TestApp.reset()
        TestApp.launch().use {
            compose.waitForText("GitaVani")
            openSearch("krishna")
            compose.waitForText(" results", substring = true)
            Espresso.closeSoftKeyboard()
            val first = compose.onAllNodes(hasText(", Verse ", substring = true)).fetchSemanticsNodes()
                .first().config[androidx.compose.ui.semantics.SemanticsProperties.Text].first().text
            repeat(4) { compose.onRoot().performTouchInput { swipeUp(startY = centerY + height * 0.3f, endY = centerY - height * 0.3f) } }
            compose.waitUntil(5_000) { compose.onAllNodes(hasText(first)).fetchSemanticsNodes().isEmpty() }
            compose.onAllNodes(hasText(", Verse ", substring = true))[0].performClick()
            compose.waitForLabel("Play audio")
            TestApp.device.pressBack()
            // Any result row: the "N results" line is the first item, scrolled out of view when the place is kept.
            compose.waitUntil(15_000) { compose.onAllNodes(hasText(", Verse ", substring = true)).fetchSemanticsNodes().isNotEmpty() }
            compose.waitForIdle()
            Thread.sleep(500)
            assertEquals("the results scrolled back to the top", 0, compose.onAllNodes(hasText(first)).fetchSemanticsNodes().size)
            assertEquals(0, compose.onAllNodes(hasText("No results", substring = true)).fetchSemanticsNodes().size)
        }
    }
}
