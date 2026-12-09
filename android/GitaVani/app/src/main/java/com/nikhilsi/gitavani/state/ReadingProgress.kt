package com.nikhilsi.gitavani.state

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The reader's place (PT 2.5). One instance for the process: the chapter player's service saves the place while a
 * verse plays, and Home's Continue Reading must see it at once.
 */
class ReadingProgress private constructor(context: Context) {
    companion object {
        @Volatile private var instance: ReadingProgress? = null
        fun get(context: Context): ReadingProgress =
            instance ?: synchronized(this) { instance ?: ReadingProgress(context.applicationContext).also { instance = it } }
    }

    private val prefs: SharedPreferences =
        context.getSharedPreferences("gitavani_progress", Context.MODE_PRIVATE)

    private val _lastReadChapter = MutableStateFlow(prefs.getInt("lastReadChapter", 0))
    val lastReadChapter: StateFlow<Int> = _lastReadChapter.asStateFlow()

    private val _lastReadVerse = MutableStateFlow(prefs.getInt("lastReadVerse", 0))
    val lastReadVerse: StateFlow<Int> = _lastReadVerse.asStateFlow()

    /** "chapter" or "verse": where the reader was (PT 2.5). "" on installs from before 1.2, which reads as "verse". */
    private val _lastReadScreen = MutableStateFlow(prefs.getString("lastReadScreen", "") ?: "")
    val lastReadScreen: StateFlow<String> = _lastReadScreen.asStateFlow()

    fun update(chapter: Int, verse: Int, screen: String) {
        _lastReadChapter.value = chapter
        _lastReadVerse.value = verse
        _lastReadScreen.value = screen
        prefs.edit()
            .putInt("lastReadChapter", chapter)
            .putInt("lastReadVerse", verse)
            .putString("lastReadScreen", screen)
            .apply()
    }
}
