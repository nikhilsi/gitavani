package com.nikhilsi.gitavani.ui.navigation

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.nikhilsi.gitavani.audio.LocalChapterPlayer
import com.nikhilsi.gitavani.ui.chapters.ChapterDetailScreen
import com.nikhilsi.gitavani.ui.chapters.ChapterListScreen
import com.nikhilsi.gitavani.ui.common.HelpScreen
import com.nikhilsi.gitavani.ui.favorites.FavoritesScreen
import com.nikhilsi.gitavani.ui.learn.LessonScreen
import com.nikhilsi.gitavani.ui.settings.AboutScreen
import com.nikhilsi.gitavani.ui.settings.SettingsScreen
import com.nikhilsi.gitavani.ui.verses.VerseDetailScreen
import com.nikhilsi.gitavani.viewmodel.GitaViewModel

object Routes {
    const val CHAPTER_LIST = "chapter_list"
    /** A chapter, optionally opened at a verse and with that verse's screen on top (Continue Reading, PT 0). */
    const val CHAPTER_DETAIL = "chapter_detail/{chapterNumber}?verse={verse}&open={open}"
    const val VERSE_DETAIL = "verse_detail/{verseId}"
    const val SETTINGS = "settings"
    const val HELP = "help"
    const val ABOUT = "about"
    const val FAVORITES = "favorites"
    const val LEARN = "learn/{verseId}"

    fun chapterDetail(chapterNumber: Int, verse: Int = 0, open: Boolean = false) =
        "chapter_detail/$chapterNumber?verse=$verse&open=$open"
    fun verseDetail(verseId: String) = "verse_detail/$verseId"
    fun learn(verseId: String) = "learn/$verseId"
}

@Composable
fun GitaNavGraph(
    navController: NavHostController,
    viewModel: GitaViewModel
) {
    val theme by viewModel.currentTheme.collectAsState()
    val chapterPlayer = LocalChapterPlayer.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current

    // Leaving a screen means the navigation destination changes away from it (docs/android-1.2-spec.md 6.1).
    // Rotation, folding and locking the phone don't change it, so playback isn't touched by them. The system
    // back gesture, predictive back and the top bar's arrow all come through here.
    LaunchedEffect(navController) {
        var previous: String? = null
        navController.currentBackStackEntryFlow.collect { entry ->
            val route = entry.destination.route
            if (route != previous) {
                // Every screen change puts the keyboard away, as on iOS (7.1.6).
                keyboard?.hide()
                focus.clearFocus(force = true)
                // Leaving the verse screen stops its audio, unless Learn is what covers it (6.2.1).
                if (previous == Routes.VERSE_DETAIL && route != Routes.LEARN) viewModel.versePlayer.stop()
                // Leaving a chapter in any direction unloads its player (PT 2.1.7).
                if (previous == Routes.CHAPTER_DETAIL) chapterPlayer.unload()
            }
            previous = route
        }
    }

    // A second tap while a screen is still opening or closing does nothing: only the screen in front, settled, moves
    // (final breaker, 3). Without it a double tap on Continue Reading stacked the chapter twice.
    fun go(route: String) {
        if (navController.currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) navController.navigate(route)
    }
    fun back() {
        if (navController.currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) navController.popBackStack()
    }

    NavHost(
        navController = navController,
        startDestination = Routes.CHAPTER_LIST
    ) {
        composable(Routes.CHAPTER_LIST) {
            ChapterListScreen(
                dataService = viewModel.dataService,
                settings = viewModel.settings,
                readingProgress = viewModel.readingProgress,
                theme = theme,
                onChapterClick = { go(Routes.chapterDetail(it)) },
                onVerseClick = { go(Routes.verseDetail(it)) },
                onContinueReading = { chapter, verse, open -> go(Routes.chapterDetail(chapter, verse, open)) },
                onSettingsClick = { go(Routes.SETTINGS) },
                onHelpClick = { go(Routes.HELP) },
                onFavoritesClick = { go(Routes.FAVORITES) }
            )
        }

        composable(
            route = Routes.CHAPTER_DETAIL,
            arguments = listOf(
                navArgument("chapterNumber") { type = NavType.IntType },
                navArgument("verse") { type = NavType.IntType; defaultValue = 0 },
                navArgument("open") { type = NavType.BoolType; defaultValue = false },
            )
        ) { backStackEntry ->
            val chapterNumber = backStackEntry.arguments?.getInt("chapterNumber") ?: 1
            ChapterDetailScreen(
                chapterNumber = chapterNumber,
                initialVerse = backStackEntry.arguments?.getInt("verse") ?: 0,
                openVerse = backStackEntry.arguments?.getBoolean("open") ?: false,
                dataService = viewModel.dataService,
                settings = viewModel.settings,
                readingProgress = viewModel.readingProgress,
                theme = theme,
                onVerseClick = { go(Routes.verseDetail(it)) },
                onSettingsClick = { go(Routes.SETTINGS) },
                onFavoritesClick = { go(Routes.FAVORITES) },
                onBack = { back() }
            )
        }

        composable(
            route = Routes.VERSE_DETAIL,
            arguments = listOf(navArgument("verseId") { type = NavType.StringType })
        ) { backStackEntry ->
            val verseId = backStackEntry.arguments?.getString("verseId") ?: "BG1.1"
            VerseDetailScreen(
                initialVerseId = verseId,
                dataService = viewModel.dataService,
                settings = viewModel.settings,
                readingProgress = viewModel.readingProgress,
                versePlayer = viewModel.versePlayer,
                learnProgress = viewModel.learnProgress,
                theme = theme,
                onLearnClick = {
                    // Ignore a second tap while the first one is still navigating.
                    if (backStackEntry.lifecycle.currentState == Lifecycle.State.RESUMED) navController.navigate(Routes.learn(it))
                },
                onSettingsClick = { go(Routes.SETTINGS) },
                // The destination observer above stops the audio: one rule for every way of leaving.
                onBack = { back() }
            )
        }

        composable(
            route = Routes.LEARN,
            arguments = listOf(navArgument("verseId") { type = NavType.StringType })
        ) { backStackEntry ->
            val verseId = backStackEntry.arguments?.getString("verseId") ?: "BG1.1"
            val words = viewModel.dataService.words(verseId)
            val fontSize by viewModel.settings.fontSize.collectAsState()
            if (Build.VERSION.SDK_INT >= 33 && words != null) {
                LessonScreen(
                    verseId = verseId,
                    words = words,
                    versePlayer = viewModel.versePlayer,
                    learnProgress = viewModel.learnProgress,
                    theme = theme,
                    fontSize = fontSize,
                    onClose = {
                        // Close then Done, or a double tap, must not also pop the verse screen.
                        if (backStackEntry.lifecycle.currentState == Lifecycle.State.RESUMED) navController.popBackStack()
                    }
                )
            }
        }

        composable(Routes.FAVORITES) {
            FavoritesScreen(
                dataService = viewModel.dataService,
                settings = viewModel.settings,
                theme = theme,
                onVerseClick = { go(Routes.verseDetail(it)) },
                onBack = { back() }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                settings = viewModel.settings,
                theme = theme,
                onAboutClick = { go(Routes.ABOUT) },
                onBack = { back() }
            )
        }

        composable(Routes.ABOUT) {
            AboutScreen(
                theme = theme,
                onBack = { back() }
            )
        }

        composable(Routes.HELP) {
            HelpScreen(
                theme = theme,
                onBack = { back() }
            )
        }
    }
}
