package com.nikhilsi.gitavani

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
import com.nikhilsi.gitavani.theme.AppTheme
import com.nikhilsi.gitavani.theme.GitaVaniTheme
import com.nikhilsi.gitavani.ui.navigation.GitaNavGraph
import com.nikhilsi.gitavani.ui.navigation.Routes
import com.nikhilsi.gitavani.ui.onboarding.OnboardingScreen
import com.nikhilsi.gitavani.viewmodel.GitaViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Debug test hook: --es theme dusk picks the theme before the window draws (spec 4.2.7).
        if (BuildConfig.DEBUG) intent.getStringExtra("theme")?.let {
            getSharedPreferences("gitavani_settings", MODE_PRIVATE).edit().putString("selectedTheme", it).commit()
        }
        // The saved theme's window, before anything draws, so the first frame has the reader's background.
        setTheme(windowTheme(getSharedPreferences("gitavani_settings", MODE_PRIVATE).getString("selectedTheme", "sattva")))
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: GitaViewModel = viewModel()
            val theme by viewModel.currentTheme.collectAsState()

            // Register audio lifecycle observer (pauses audio when app backgrounds)
            LaunchedEffect(Unit) {
                ProcessLifecycleOwner.get().lifecycle.addObserver(viewModel.audioService)
            }

            // Update system bar styles when theme changes. On Android 12 and later, also the splash the system
            // draws on the next launch, which comes before any app code runs.
            LaunchedEffect(theme) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) splashScreen.setSplashScreenTheme(windowTheme(theme.name))
                if (theme.isDark) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        ),
                        navigationBarStyle = SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    )
                }
            }

            GitaVaniTheme(appTheme = theme) {
                val isLoading by viewModel.isLoading.collectAsState()
                val loadError by viewModel.loadError.collectAsState()
                val hasSeenOnboarding by viewModel.settings.hasSeenOnboarding.collectAsState()

                // The welcome screens show while the data loads, as on iOS.
                when {
                    !hasSeenOnboarding -> OnboardingScreen(
                        theme = theme,
                        onComplete = { viewModel.settings.setHasSeenOnboarding(true) }
                    )
                    isLoading -> LoadingScreen(theme)
                    loadError != null -> ErrorScreen(theme, loadError!!)
                    else -> {
                        val navController = rememberNavController()
                        GitaNavGraph(
                            navController = navController,
                            viewModel = viewModel
                        )
                        // Debug test hooks, mirroring iOS's launch arguments (spec 4.2.7). Release builds ignore them.
                        //   adb shell am start -n <app>/com.nikhilsi.gitavani.MainActivity
                        //     --es theme dusk                 the theme (read in onCreate, before the window)
                        //     --es favorites BG2.47,BG4.7     fills Favorites for this launch's tests
                        //     --ei openChapter 2              opens a chapter
                        //     --es openVerse BG4.7            opens a verse [--ez openLesson true for Learn]
                        //     --es openRoute settings         settings, help, about or favorites
                        if (BuildConfig.DEBUG) {
                            LaunchedEffect(Unit) {
                                intent.getStringExtra("favorites")?.split(",")?.map { it.trim() }?.forEach { id ->
                                    if (id.isNotEmpty() && id !in viewModel.settings.favoriteVerseIds.value) viewModel.settings.toggleFavorite(id)
                                }
                                if (intent.hasExtra("openChapter")) navController.navigate(Routes.chapterDetail(intent.getIntExtra("openChapter", 1)))
                                intent.getStringExtra("openVerse")?.let { verse ->
                                    navController.navigate(Routes.verseDetail(verse))
                                    if (intent.getBooleanExtra("openLesson", false)) navController.navigate(Routes.learn(verse))
                                }
                                intent.getStringExtra("openRoute")?.let { route ->
                                    if (route in setOf(Routes.SETTINGS, Routes.HELP, Routes.ABOUT, Routes.FAVORITES)) navController.navigate(route)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The window theme that matches an app theme (res/values/themes.xml). */
private fun windowTheme(name: String?): Int = when (name) {
    "parchment" -> R.style.Theme_GitaVani_Parchment
    "dusk" -> R.style.Theme_GitaVani_Dusk
    "lotus" -> R.style.Theme_GitaVani_Lotus
    else -> R.style.Theme_GitaVani_Sattva
}

/** As on iOS (ContentView.swift): a spinner and "Loading..." in the secondary color, on the theme's background. */
@Composable
private fun LoadingScreen(theme: AppTheme) {
    Box(
        modifier = Modifier.fillMaxSize().background(theme.backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator(color = theme.accentColor)
            Text(text = "Loading...", color = theme.secondaryTextColor, fontSize = 16.sp)
        }
    }
}

/** As on iOS: a warning icon, "Unable to Load", and what went wrong. */
@Composable
private fun ErrorScreen(theme: AppTheme, error: String) {
    Box(
        modifier = Modifier.fillMaxSize().background(theme.backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(32.dp)
        ) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = theme.secondaryTextColor, modifier = Modifier.size(48.dp))
            Text("Unable to Load", color = theme.primaryTextColor, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            Text(error, color = theme.secondaryTextColor, textAlign = TextAlign.Center)
        }
    }
}
