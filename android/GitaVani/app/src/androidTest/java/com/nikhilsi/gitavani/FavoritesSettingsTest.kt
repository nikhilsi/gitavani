package com.nikhilsi.gitavani

import android.content.Context
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Favorites and Settings (spec 7.7; PT 1.6, 1.7). */
@RunWith(AndroidJUnit4::class)
class FavoritesSettingsTest {
    @get:Rule val compose = createEmptyComposeRule()

    private val settings get() = TestApp.context.getSharedPreferences("gitavani_settings", Context.MODE_PRIVATE)

    /** The rows' "Chapter X, Verse Y" labels, top to bottom. */
    private fun rowOrder(): List<String> = compose.onAllNodes(hasText("Chapter ", substring = true) and hasText(", Verse ", substring = true))
        .fetchSemanticsNodes().mapNotNull { it.config.getOrNull(SemanticsProperties.Text)?.firstOrNull()?.text }

    @Test fun emptyFavorites() {
        TestApp.reset()
        TestApp.launch("openRoute" to "favorites").use {
            compose.waitForText("No Favorites Yet")
        }
    }

    /** Recent is newest first; Chapter Order sorts by chapter and verse. Neither choice is saved. */
    @Test fun sortAndRemove() {
        TestApp.reset()
        // Added in this order: 1.1, then 2.47, so Recent shows 2.47 first.
        TestApp.launch("favorites" to "BG1.1,BG2.47", "openRoute" to "favorites").use {
            compose.waitForText("Chapter 2, Verse 47")
            assertEquals(listOf("Chapter 2, Verse 47", "Chapter 1, Verse 1"), rowOrder())
            compose.onNodeWithText("Chapter Order").performClick()
            compose.waitUntil(5_000) { rowOrder() == listOf("Chapter 1, Verse 1", "Chapter 2, Verse 47") }
            compose.onNodeWithText("Chapter Order").assertIsSelected()
            compose.waitUntil(5_000) { compose.onAllNodes(hasTestTag("favorite.preview"), useUnmergedTree = true).fetchSemanticsNodes().size == 4 }
            compose.onAllNodesWithContentDescription("Remove from favorites")[0].performClick()
            compose.waitUntil(5_000) { rowOrder() == listOf("Chapter 2, Verse 47") }
        }
    }

    @Test fun settingsChangeThemeLanguageAndLetters() {
        TestApp.reset()
        TestApp.launch("openRoute" to "settings").use {
            compose.waitForText("Theme")
            compose.onNodeWithContentDescription("Dusk theme").performClick()
            compose.onNodeWithContentDescription("Dusk theme").assertIsSelected()
            compose.waitUntil(5_000) { settings.getString("selectedTheme", "") == "dusk" }
            compose.onNodeWithText("Hindi").performScrollTo().performClick()
            compose.waitUntil(5_000) { settings.getString("defaultLanguage", "") == "hindi" }
            compose.onNodeWithText("Transliteration").performScrollTo().performClick()      // below the fold on a small phone
            compose.waitUntil(5_000) { !settings.getBoolean("showTransliteration", true) }
            assertFalse(settings.getBoolean("showTransliteration", true))
        }
    }
}
