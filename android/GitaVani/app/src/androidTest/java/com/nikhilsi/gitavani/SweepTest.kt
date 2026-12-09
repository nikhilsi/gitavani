package com.nikhilsi.gitavani

import android.graphics.Bitmap
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.io.FileOutputStream
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The screenshot sweep (docs/android-1.2-spec.md 12.4): every main screen in the 4 themes at each font scale, saved to
 * the app's files for a person to look through for clipped text and overlap. It runs only when asked:
 *   scripts/android-sweep.sh <folder> [scales]
 */
@RunWith(AndroidJUnit4::class)
class SweepTest {
    @get:Rule val compose = createEmptyComposeRule()

    private val args get() = InstrumentationRegistry.getArguments()

    @Before fun onlyWhenAsked() = assumeTrue("run with scripts/android-sweep.sh", args.getString("sweep") == "true")

    private class Screen(val name: String, val extras: Array<Pair<String, Any>>, val onboarding: Boolean = false, val ready: SweepTest.() -> Unit)

    private val screens = listOf(
        Screen("onboarding", emptyArray(), onboarding = true) { compose.waitForText("Welcome to GitaVani") },
        Screen("home", emptyArray()) { compose.waitForText("GitaVani") },
        Screen("chapter", arrayOf("openChapter" to 2)) { compose.waitForText("Verse 1 of 72") },
        Screen("chapter-chosen", arrayOf("openChapter" to 2, "verse" to 47)) { compose.waitForText("Verse 47 of 72") },
        Screen("verse", arrayOf("openVerse" to "BG2.47")) { compose.waitForText("Chapter 2, Verse 47") },
        Screen("favorites", arrayOf("favorites" to "BG2.47,BG4.7", "openRoute" to "favorites")) { compose.waitForText("Chapter 2, Verse 47") },
        Screen("settings", arrayOf("openRoute" to "settings")) { compose.waitForText("Font Size") },
        Screen("about", arrayOf("openRoute" to "about")) { compose.waitForText("Privacy") },
        Screen("help", arrayOf("openRoute" to "help")) {
            compose.waitUntil(15_000) { compose.onAllNodes(hasContentDescription("Back")).fetchSemanticsNodes().isNotEmpty() }
        },
    )

    @Test fun sweep() {
        val out = File(TestApp.context.getExternalFilesDir(null), "sweep").apply { deleteRecursively(); mkdirs() }
        val scales = (args.getString("scales") ?: "1.0,1.3,2.0").split(",")
        val themes = listOf("sattva", "parchment", "dusk", "lotus")
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        try {
            for (scale in scales) {
                automation.executeShellCommand("settings put system font_scale $scale").close()
                for (theme in themes) for (screen in screens) {
                    TestApp.reset(seenOnboarding = !screen.onboarding)
                    TestApp.launch("theme" to theme, *screen.extras).use {
                        screen.ready(this)
                        compose.waitForIdle()
                        Thread.sleep(1_000)        // let the launch animation, fades and the lit word settle
                        val shot: Bitmap = automation.takeScreenshot()
                        FileOutputStream(File(out, "$scale-$theme-${screen.name}.png")).use { shot.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    }
                }
            }
        } finally {
            automation.executeShellCommand("settings put system font_scale 1.0").close()
        }
    }
}
