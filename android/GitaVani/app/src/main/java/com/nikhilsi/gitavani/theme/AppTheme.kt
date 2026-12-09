package com.nikhilsi.gitavani.theme

import androidx.compose.ui.graphics.Color

/**
 * The four themes, with the same values as iOS's Theme/AppTheme.swift (docs/android-1.2-spec.md 10.1).
 * scripts/check_theme_contrast.py reads both files and fails if they differ or a pair drops below its target:
 * gray (secondary) text 7:1 on everything it sits on, other text 4.5:1, the margin bar 3:1 against the highlight.
 */
data class AppTheme(
    val name: String,
    val displayName: String,
    val backgroundColor: Color,
    val primaryTextColor: Color,
    val secondaryTextColor: Color,
    val accentColor: Color,
    val cardBackgroundColor: Color,
    /** Learn's Slipped mark: warm, set apart from the accent, at least 4.5:1 on both backgrounds. */
    val slippedColor: Color,
    /** Behind the verse being recited. Primary and secondary text both reach 4.5:1 on it. */
    val highlightColor: Color,
    /** The recited verse's margin bar, the reading view's verse labels and the player bar. */
    val highlightBarColor: Color,
) {
    val isDark: Boolean get() = name == "dusk"

    /**
     * Text on an accent-filled control: the selected language, translator or sort order. The background reads on
     * the accent in every theme; white did not in Dusk, whose gold accent is light (about 2:1).
     */
    val textOnAccentColor: Color get() = backgroundColor

    companion object {
        val Sattva = AppTheme(
            name = "sattva",
            displayName = "Sattva",
            backgroundColor = Color(1.0f, 1.0f, 1.0f),
            primaryTextColor = Color(0.102f, 0.102f, 0.102f),
            secondaryTextColor = Color(0.288f, 0.288f, 0.288f),
            accentColor = Color(0.0f, 0.434f, 0.434f),
            cardBackgroundColor = Color(0.96f, 0.96f, 0.96f),
            slippedColor = Color(0.75f, 0.2f, 0.13f),
            highlightColor = Color(0.851f, 0.941f, 0.937f),
            highlightBarColor = Color(0.0f, 0.434f, 0.434f),
        )

        val Parchment = AppTheme(
            name = "parchment",
            displayName = "Parchment",
            backgroundColor = Color(0.961f, 0.941f, 0.91f),
            primaryTextColor = Color(0.243f, 0.173f, 0.11f),
            secondaryTextColor = Color(0.325f, 0.269f, 0.219f),
            accentColor = Color(0.539f, 0.335f, 0.064f),
            cardBackgroundColor = Color(0.929f, 0.906f, 0.867f),
            slippedColor = Color(0.69f, 0.13f, 0.13f),
            highlightColor = Color(0.963f, 0.908f, 0.814f),
            highlightBarColor = Color(0.539f, 0.335f, 0.064f),
        )

        val Dusk = AppTheme(
            name = "dusk",
            displayName = "Dusk",
            backgroundColor = Color(0.11f, 0.11f, 0.18f),
            primaryTextColor = Color(0.91f, 0.894f, 0.863f),
            secondaryTextColor = Color(0.804f, 0.767f, 0.713f),
            accentColor = Color(0.831f, 0.659f, 0.263f),
            cardBackgroundColor = Color(0.157f, 0.157f, 0.231f),
            slippedColor = Color(1.0f, 0.54f, 0.48f),
            highlightColor = Color(0.198f, 0.178f, 0.28f),
            highlightBarColor = Color(0.831f, 0.659f, 0.263f),
        )

        val Lotus = AppTheme(
            name = "lotus",
            displayName = "Lotus",
            backgroundColor = Color(1.0f, 0.961f, 0.902f),
            primaryTextColor = Color(0.29f, 0.11f, 0.11f),
            secondaryTextColor = Color(0.32f, 0.252f, 0.184f),
            accentColor = Color(0.632f, 0.243f, 0.0f),
            cardBackgroundColor = Color(0.976f, 0.929f, 0.863f),
            slippedColor = Color(0.62f, 0.1f, 0.2f),
            highlightColor = Color(0.989f, 0.862f, 0.711f),
            highlightBarColor = Color(0.632f, 0.243f, 0.0f),
        )

        val all = listOf(Sattva, Parchment, Dusk, Lotus)

        fun named(name: String): AppTheme =
            all.firstOrNull { it.name == name } ?: Sattva
    }
}
