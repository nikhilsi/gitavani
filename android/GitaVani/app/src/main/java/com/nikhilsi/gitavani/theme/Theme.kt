package com.nikhilsi.gitavani.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

/**
 * The Material color scheme, filled from the app theme, so Material's own buttons, switches and menus get the
 * theme's readable pairs (docs/android-1.2-spec.md 10.1). Text on the accent is the background color in every
 * theme: Dusk's light text on its gold accent read at 1.75:1.
 */
@Composable
fun GitaVaniTheme(
    appTheme: AppTheme = AppTheme.Sattva,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = colorScheme(appTheme),
        content = content
    )
}

fun colorScheme(t: AppTheme): ColorScheme {
    val base = if (t.isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = t.accentColor,
        onPrimary = t.textOnAccentColor,
        primaryContainer = t.highlightColor,
        onPrimaryContainer = t.primaryTextColor,
        secondary = t.accentColor,
        onSecondary = t.textOnAccentColor,
        secondaryContainer = t.cardBackgroundColor,
        onSecondaryContainer = t.primaryTextColor,
        tertiary = t.accentColor,
        onTertiary = t.textOnAccentColor,
        background = t.backgroundColor,
        onBackground = t.primaryTextColor,
        surface = t.backgroundColor,
        onSurface = t.primaryTextColor,
        surfaceVariant = t.cardBackgroundColor,
        onSurfaceVariant = t.secondaryTextColor,
        surfaceContainerLowest = t.backgroundColor,
        surfaceContainerLow = t.cardBackgroundColor,
        surfaceContainer = t.cardBackgroundColor,
        surfaceContainerHigh = t.cardBackgroundColor,
        surfaceContainerHighest = t.cardBackgroundColor,
        inverseSurface = t.primaryTextColor,
        inverseOnSurface = t.backgroundColor,
        outline = t.secondaryTextColor,
        outlineVariant = t.secondaryTextColor.copy(alpha = 0.3f),
        error = t.slippedColor,
        onError = t.backgroundColor,
    )
}
