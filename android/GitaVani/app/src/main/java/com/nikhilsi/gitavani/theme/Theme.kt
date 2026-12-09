package com.nikhilsi.gitavani.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

@Composable
fun GitaVaniTheme(
    appTheme: AppTheme = AppTheme.Sattva,
    content: @Composable () -> Unit
) {
    val colorScheme = if (appTheme.isDark) {
        darkColorScheme(
            background = appTheme.backgroundColor,
            surface = appTheme.backgroundColor,
            surfaceContainer = appTheme.cardBackgroundColor,
            onBackground = appTheme.primaryTextColor,
            onSurface = appTheme.primaryTextColor,
            primary = appTheme.accentColor,
            onPrimary = appTheme.primaryTextColor
        )
    } else {
        lightColorScheme(
            background = appTheme.backgroundColor,
            surface = appTheme.backgroundColor,
            surfaceContainer = appTheme.cardBackgroundColor,
            onBackground = appTheme.primaryTextColor,
            onSurface = appTheme.primaryTextColor,
            primary = appTheme.accentColor,
            onPrimary = appTheme.backgroundColor
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
