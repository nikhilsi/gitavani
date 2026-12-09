package com.nikhilsi.gitavani.state

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import com.nikhilsi.gitavani.logic.ReadingLogic

class AppSettings(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("gitavani_settings", Context.MODE_PRIVATE)

    // Detect tablet: smallest screen width >= 600dp
    private val isTablet = context.resources.configuration.smallestScreenWidthDp >= 600

    /**
     * 22 when the smallest screen width is 600 dp or more at first launch, else 18. Saved at first launch, so folding
     * or rotating never changes it (spec 7.1.8).
     */
    private val _fontSize = MutableStateFlow(
        prefs.getFloat("fontSize", 0f).takeIf { it > 0f } ?: (if (isTablet) 22f else 18f).also {
            prefs.edit().putFloat("fontSize", it).apply()
        }
    )
    val fontSize: StateFlow<Float> = _fontSize.asStateFlow()

    private val _defaultLanguage = MutableStateFlow(
        prefs.getString("defaultLanguage", "english") ?: "english"
    )
    val defaultLanguage: StateFlow<String> = _defaultLanguage.asStateFlow()

    private val _showTransliteration = MutableStateFlow(
        prefs.getBoolean("showTransliteration", true)
    )
    val showTransliteration: StateFlow<Boolean> = _showTransliteration.asStateFlow()

    /** Whether the Word by word section on the reading screen is open. */
    private val _showWordByWord = MutableStateFlow(
        prefs.getBoolean("showWordByWord", false)
    )
    val showWordByWord: StateFlow<Boolean> = _showWordByWord.asStateFlow()

    /** The chapter player's speed (PT 2.1.2): one of ReadingLogic.speeds; anything else reads as 1. */
    private val _playbackSpeed = MutableStateFlow(ReadingLogic.savedSpeed(prefs.getFloat("playbackSpeed", 1f)))
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    /** Whether the reading view follows the recited verse (PT 2.1.3). */
    private val _followAlong = MutableStateFlow(prefs.getBoolean("followAlong", true))
    val followAlong: StateFlow<Boolean> = _followAlong.asStateFlow()

    private val _selectedTheme = MutableStateFlow(
        prefs.getString("selectedTheme", "sattva") ?: "sattva"
    )
    val selectedTheme: StateFlow<String> = _selectedTheme.asStateFlow()

    private val _preferredHindiAuthor = MutableStateFlow(
        prefs.getString("preferredHindiAuthor", "") ?: ""
    )
    val preferredHindiAuthor: StateFlow<String> = _preferredHindiAuthor.asStateFlow()

    private val _preferredEnglishAuthor = MutableStateFlow(
        prefs.getString("preferredEnglishAuthor", "") ?: ""
    )
    val preferredEnglishAuthor: StateFlow<String> = _preferredEnglishAuthor.asStateFlow()

    private val _preferredCommentaryLanguage = MutableStateFlow(
        prefs.getString("preferredCommentaryLanguage", "") ?: ""
    )
    val preferredCommentaryLanguage: StateFlow<String> = _preferredCommentaryLanguage.asStateFlow()

    private val _preferredHindiCommentaryAuthor = MutableStateFlow(
        prefs.getString("preferredHindiCommentaryAuthor", "") ?: ""
    )
    val preferredHindiCommentaryAuthor: StateFlow<String> = _preferredHindiCommentaryAuthor.asStateFlow()

    private val _preferredEnglishCommentaryAuthor = MutableStateFlow(
        prefs.getString("preferredEnglishCommentaryAuthor", "") ?: ""
    )
    val preferredEnglishCommentaryAuthor: StateFlow<String> = _preferredEnglishCommentaryAuthor.asStateFlow()

    private val _preferredSanskritCommentaryAuthor = MutableStateFlow(
        prefs.getString("preferredSanskritCommentaryAuthor", "") ?: ""
    )
    val preferredSanskritCommentaryAuthor: StateFlow<String> = _preferredSanskritCommentaryAuthor.asStateFlow()

    private val _hasSeenOnboarding = MutableStateFlow(
        prefs.getBoolean("hasSeenOnboarding", false)
    )
    val hasSeenOnboarding: StateFlow<Boolean> = _hasSeenOnboarding.asStateFlow()

    private val _favoriteVerseIds = MutableStateFlow(
        loadFavorites()
    )
    val favoriteVerseIds: StateFlow<List<String>> = _favoriteVerseIds.asStateFlow()

    private fun loadFavorites(): List<String> {
        val json = prefs.getString("favoriteVerseIds", null) ?: return emptyList()
        return try {
            Json.decodeFromString<List<String>>(json)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun setFontSize(size: Float) {
        _fontSize.value = size
        prefs.edit().putFloat("fontSize", size).apply()
    }

    fun setDefaultLanguage(language: String) {
        _defaultLanguage.value = language
        prefs.edit().putString("defaultLanguage", language).apply()
    }

    fun setShowTransliteration(show: Boolean) {
        _showTransliteration.value = show
        prefs.edit().putBoolean("showTransliteration", show).apply()
    }

    fun setShowWordByWord(show: Boolean) {
        _showWordByWord.value = show
        prefs.edit().putBoolean("showWordByWord", show).apply()
    }

    fun setPlaybackSpeed(speed: Float) {
        _playbackSpeed.value = speed
        prefs.edit().putFloat("playbackSpeed", speed).apply()
    }

    fun setFollowAlong(follow: Boolean) {
        _followAlong.value = follow
        prefs.edit().putBoolean("followAlong", follow).apply()
    }

    fun setSelectedTheme(theme: String) {
        _selectedTheme.value = theme
        prefs.edit().putString("selectedTheme", theme).apply()
    }

    fun setPreferredHindiAuthor(author: String) {
        _preferredHindiAuthor.value = author
        prefs.edit().putString("preferredHindiAuthor", author).apply()
    }

    fun setPreferredEnglishAuthor(author: String) {
        _preferredEnglishAuthor.value = author
        prefs.edit().putString("preferredEnglishAuthor", author).apply()
    }

    fun setPreferredCommentaryLanguage(language: String) {
        _preferredCommentaryLanguage.value = language
        prefs.edit().putString("preferredCommentaryLanguage", language).apply()
    }

    fun setPreferredHindiCommentaryAuthor(author: String) {
        _preferredHindiCommentaryAuthor.value = author
        prefs.edit().putString("preferredHindiCommentaryAuthor", author).apply()
    }

    fun setPreferredEnglishCommentaryAuthor(author: String) {
        _preferredEnglishCommentaryAuthor.value = author
        prefs.edit().putString("preferredEnglishCommentaryAuthor", author).apply()
    }

    fun setPreferredSanskritCommentaryAuthor(author: String) {
        _preferredSanskritCommentaryAuthor.value = author
        prefs.edit().putString("preferredSanskritCommentaryAuthor", author).apply()
    }

    fun setHasSeenOnboarding(seen: Boolean) {
        _hasSeenOnboarding.value = seen
        prefs.edit().putBoolean("hasSeenOnboarding", seen).apply()
    }

    fun toggleFavorite(verseId: String) {
        val current = _favoriteVerseIds.value.toMutableList()
        val index = current.indexOf(verseId)
        if (index >= 0) {
            current.removeAt(index)
        } else {
            current.add(0, verseId)
        }
        _favoriteVerseIds.value = current
        prefs.edit().putString("favoriteVerseIds", Json.encodeToString(current)).apply()
    }
}
