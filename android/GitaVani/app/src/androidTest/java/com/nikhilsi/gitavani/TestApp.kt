package com.nikhilsi.gitavani

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.nikhilsi.gitavani.audio.ChapterPlayback
import com.nikhilsi.gitavani.audio.PlaybackService
import com.nikhilsi.gitavani.state.ReadingProgress
import java.util.concurrent.TimeUnit

/**
 * Helpers for the UI tests (docs/android-1.2-spec.md 12.2). They launch MainActivity with the debug test hooks
 * (spec 4.2.7) after resetting the saved settings, so each test starts from a known state.
 *
 * Run on an emulator only, never a phone someone uses:
 *   ANDROID_SERIAL=emulator-5580 ./gradlew connectedDebugAndroidTest
 */
object TestApp {
    val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext
    val device: UiDevice get() = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    /**
     * A known start: the chapter player stopped and emptied (its service outlives each test's activity), no chapter
     * remembered as ended, settings and progress cleared. Onboarding counts as seen unless [seenOnboarding] is false.
     */
    fun reset(seenOnboarding: Boolean = true, settings: Map<String, String> = emptyMap()) {
        stopChapterPlayer()
        ChapterPlayback.endedChapter.value = null
        for (name in listOf("gitavani_settings", "gitavani_progress")) {
            context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().commit()
        }
        context.getSharedPreferences("gitavani_settings", Context.MODE_PRIVATE).edit().apply {
            putBoolean("hasSeenOnboarding", seenOnboarding)
            settings.forEach { (key, value) -> putString(key, value) }
        }.commit()
        // The shared place keeps its values in memory; set them to "none" too.
        ReadingProgress.get(context).update(0, 0, "")
    }

    private fun stopChapterPlayer() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        var pending: ListenableFuture<MediaController>? = null
        instrumentation.runOnMainSync {
            val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
            pending = MediaController.Builder(context, token).buildAsync()
        }
        val controller = pending!!.get(10, TimeUnit.SECONDS)
        instrumentation.runOnMainSync {
            controller.stop()
            controller.clearMediaItems()
            controller.release()
        }
    }

    /** Launches the app with debug hook extras: String, Int or Boolean values. */
    fun launch(vararg extras: Pair<String, Any>): ActivityScenario<MainActivity> {
        val intent = Intent(context, MainActivity::class.java)
        for ((key, value) in extras) when (value) {
            is String -> intent.putExtra(key, value)
            is Int -> intent.putExtra(key, value)
            is Boolean -> intent.putExtra(key, value)
        }
        return ActivityScenario.launch(intent)
    }

    /** True while any app plays on the music stream: here, GitaVani's verse player. */
    val musicPlaying: Boolean get() = context.getSystemService(AudioManager::class.java).isMusicActive

    /** A verse row in a chapter: it reads as one item, "Verse N. <translation>. ..." (PT 1.3). */
    fun verseRow(n: Int) = hasContentDescription("Verse $n. ", substring = true)

    /** A top bar's button, as opposed to a search field that carries the same label. */
    fun button(label: String) = hasContentDescription(label) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
}

fun ComposeTestRule.waitForText(text: String, substring: Boolean = false, timeoutMs: Long = 15_000) =
    waitUntil(timeoutMs) { onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty() }

fun ComposeTestRule.waitForLabel(label: String, timeoutMs: Long = 15_000) =
    waitUntil(timeoutMs) { onAllNodesWithContentDescription(label).fetchSemanticsNodes().isNotEmpty() }

fun ComposeTestRule.waitUntilGone(text: String, timeoutMs: Long = 5_000) =
    waitUntil(timeoutMs) { onAllNodes(hasText(text)).fetchSemanticsNodes().isEmpty() }
