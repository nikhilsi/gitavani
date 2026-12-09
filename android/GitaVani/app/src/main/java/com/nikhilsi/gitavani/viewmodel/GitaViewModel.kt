package com.nikhilsi.gitavani.viewmodel

import android.app.Application
import android.content.ComponentCallbacks2
import android.content.res.Configuration
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nikhilsi.gitavani.audio.VersePlayer
import com.nikhilsi.gitavani.data.GitaDataService
import com.nikhilsi.gitavani.state.AppSettings
import com.nikhilsi.gitavani.state.LearnProgress
import com.nikhilsi.gitavani.state.ReadingProgress
import com.nikhilsi.gitavani.theme.AppTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GitaViewModel(application: Application) : AndroidViewModel(application) {
    val dataService = GitaDataService()
    val settings = AppSettings(application)
    val readingProgress = ReadingProgress.get(application)
    val versePlayer = VersePlayer(application)
    val learnProgress = LearnProgress(application)

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _loadError = MutableStateFlow<String?>(null)
    val loadError: StateFlow<String?> = _loadError.asStateFlow()

    val currentTheme: StateFlow<AppTheme> = settings.selectedTheme
        .map { AppTheme.named(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppTheme.Sattva)

    /** Gives the cached commentaries back when the system runs short of memory (spec 5.5). */
    private val memoryCallbacks = object : ComponentCallbacks2 {
        // RUNNING_LOW and RUNNING_CRITICAL (Android 8 to 13, app on screen), and BACKGROUND and up. Not UI_HIDDEN:
        // that comes on every trip to the background, and the next verse would reparse its chapter (final breaker, 8).
        @Suppress("DEPRECATION")
        override fun onTrimMemory(level: Int) {
            val release = level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
                level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
                level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND
            if (release) dataService.releaseCommentaries()
        }
        override fun onConfigurationChanged(newConfig: Configuration) {}
        @Deprecated("Deprecated in Java")
        override fun onLowMemory() = dataService.releaseCommentaries()
    }

    init {
        application.registerComponentCallbacks(memoryCallbacks)
        viewModelScope.launch {
            dataService.loadData(application)
            if (dataService.isLoaded) {
                _isLoading.value = false
            } else {
                _loadError.value = dataService.loadError
                _isLoading.value = false
            }
        }
    }

    override fun onCleared() {
        getApplication<Application>().unregisterComponentCallbacks(memoryCallbacks)
        versePlayer.release()
    }
}
