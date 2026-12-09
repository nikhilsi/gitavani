package com.nikhilsi.gitavani

import android.content.Context
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nikhilsi.gitavani.audio.ChapterPlayback
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The chapter player and its bar (spec 6.3, PT 1.3 and 2.1.2). */
@RunWith(AndroidJUnit4::class)
class ChapterPlayerTest {
    @get:Rule val compose = createEmptyComposeRule()

    @After fun restore() {
        TestApp.device.setOrientationNatural()
        TestApp.device.unfreezeRotation()
    }

    private val prefs get() = TestApp.context.getSharedPreferences("gitavani_settings", Context.MODE_PRIVATE)
    private fun waitForMusic(playing: Boolean) = compose.waitUntil(8_000) { TestApp.musicPlaying == playing }

    /** Waits for chapter 2 and its player: until the player connects, the bar's controls are off. */
    private fun openChapter2() {
        compose.waitForText("Verse 1 of 72")
        compose.waitUntil(10_000) {
            compose.onAllNodes(hasContentDescription("Play") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun tap(label: String) = compose.onNodeWithContentDescription(label).performClick()

    @Test fun playNextPreviousPause() {
        TestApp.reset()
        TestApp.launch("openChapter" to 2).use {
            openChapter2()
            tap("Play")
            waitForMusic(true)
            compose.waitForLabel("Pause")
            tap("Next verse")
            compose.waitForText("Verse 2 of 72")
            // Within 2 seconds of listening, Previous goes back a verse.
            tap("Previous verse")
            compose.waitForText("Verse 1 of 72")
            tap("Pause")
            waitForMusic(false)
            compose.waitForLabel("Play")
        }
    }

    /** Before the first Play, Next and Previous move the verse Play starts from; nothing plays. */
    @Test fun nextBeforePlayMovesTheStart() {
        TestApp.reset()
        TestApp.launch("openChapter" to 2).use {
            openChapter2()
            tap("Next verse")
            tap("Next verse")
            compose.waitForText("Verse 3 of 72")
            tap("Previous verse")
            compose.waitForText("Verse 2 of 72")
            assertFalse("nothing should play before Play", TestApp.musicPlaying)
            tap("Play")
            waitForMusic(true)
            compose.waitForText("Verse 2 of 72")
            TestApp.device.pressBack()
            waitForMusic(false)
        }
    }

    @Test fun speedIsSavedAndShown() {
        TestApp.reset()
        TestApp.launch("openChapter" to 2).use {
            openChapter2()
            tap("Speed")
            tap("1.5 times")
            compose.onNodeWithContentDescription("Speed")
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "1.5 times"))
            assertEquals(1.5f, prefs.getFloat("playbackSpeed", 1f))
        }
    }

    @Test fun followTurnsOffAndIsSaved() {
        TestApp.reset()
        TestApp.launch("openChapter" to 2).use {
            openChapter2()
            tap("Follow along")
            compose.onNodeWithContentDescription("Follow along")
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Off"))
            assertFalse(prefs.getBoolean("followAlong", true))
        }
    }

    @Test fun leavingTheChapterStopsIt() {
        TestApp.reset()
        TestApp.launch("openChapter" to 2).use {
            openChapter2()
            tap("Play")
            waitForMusic(true)
            TestApp.device.pressBack()
            compose.waitForText("GitaVani")
            waitForMusic(false)
        }
    }

    @Test fun openingSearchStopsItAndHidesTheBar() {
        TestApp.reset()
        TestApp.launch("openChapter" to 2).use {
            openChapter2()
            tap("Play")
            waitForMusic(true)
            compose.onNode(TestApp.button("Search")).performClick()
            waitForMusic(false)
            compose.waitUntilGone("Verse 1 of 72")
        }
    }

    @Test fun rotationKeepsItPlaying() {
        TestApp.reset()
        TestApp.launch("openChapter" to 2).use {
            openChapter2()
            tap("Play")
            waitForMusic(true)
            TestApp.device.setOrientationLeft()
            compose.waitForLabel("Pause")
            assertTrue("the chapter stopped on rotation", TestApp.musicPlaying)
            TestApp.device.pressBack()
            waitForMusic(false)
        }
    }

    /** Leaving for a verse forgets where Previous and Next put the start (breaker steps 5-6, finding 5). */
    @Test fun leavingForAVerseForgetsTheChosenStart() {
        TestApp.reset()
        prefs.edit().putBoolean("followAlong", false).commit()     // so verse 1 stays on screen to tap
        TestApp.launch("openChapter" to 2).use {
            openChapter2()
            tap("Next verse")
            tap("Next verse")
            compose.waitForText("Verse 3 of 72")
            compose.onNode(TestApp.verseRow(1)).performClick()     // on screen; the chosen start is verse 3
            compose.waitForLabel("Play audio")
            TestApp.device.pressBack()
            compose.waitForText("Verse 1 of 72")
        }
    }

    /** Leaving a chapter forgets that it played to its end, as on iOS (breaker steps 5-6, finding 1). */
    @Test fun leavingForgetsTheEndedChapter() {
        TestApp.reset()
        TestApp.launch("openChapter" to 2).use {
            openChapter2()
            ChapterPlayback.endedChapter.value = 2
            TestApp.device.pressBack()
            compose.waitForText("GitaVani")
            compose.waitUntil(5_000) { ChapterPlayback.endedChapter.value == null }
        }
    }

    /** Next before Play is iOS's paused load: the start is the place, and Follow brings it up (breaker steps 7-9, 4). */
    @Test fun nextBeforePlaySavesThePlace() {
        TestApp.reset()
        TestApp.launch("openChapter" to 2).use {
            openChapter2()
            tap("Next verse")
            tap("Next verse")
            compose.waitForText("Verse 3 of 72")
            val progress = TestApp.context.getSharedPreferences("gitavani_progress", Context.MODE_PRIVATE)
            compose.waitUntil(5_000) { progress.getInt("lastReadVerse", 0) == 3 }
            assertEquals("chapter", progress.getString("lastReadScreen", ""))
            assertFalse("nothing should play before Play", TestApp.musicPlaying)
        }
    }
}
