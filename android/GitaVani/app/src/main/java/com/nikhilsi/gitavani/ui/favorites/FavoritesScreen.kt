package com.nikhilsi.gitavani.ui.favorites

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nikhilsi.gitavani.data.GitaDataService
import com.nikhilsi.gitavani.model.Language
import com.nikhilsi.gitavani.model.Verse
import com.nikhilsi.gitavani.logic.ReadingLogic
import com.nikhilsi.gitavani.ui.verses.LanguageSwitch
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Box
import com.nikhilsi.gitavani.state.AppSettings
import com.nikhilsi.gitavani.theme.AppTheme

private enum class SortOrder { RECENT, CHAPTER }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    dataService: GitaDataService,
    settings: AppSettings,
    theme: AppTheme,
    onVerseClick: (String) -> Unit,
    onBack: () -> Unit
) {
    val favoriteIds by settings.favoriteVerseIds.collectAsState()
    val defaultLanguage by settings.defaultLanguage.collectAsState()
    val prefEnglish by settings.preferredEnglishAuthor.collectAsState()
    val prefHindi by settings.preferredHindiAuthor.collectAsState()
    val fontSize by settings.fontSize.collectAsState()
    // Not saved: every visit starts on Recent, as on iOS (PT 1.6).
    var sortOrder by remember { mutableStateOf(SortOrder.RECENT) }
    val language = ReadingLogic.normalized(defaultLanguage)
    val preferred = if (language == "hindi") prefHindi else prefEnglish

    val favoriteVerses = remember(favoriteIds, sortOrder) {
        val verses = favoriteIds.mapNotNull { dataService.verse(it) }
        when (sortOrder) {
            SortOrder.RECENT -> verses
            SortOrder.CHAPTER -> verses.sortedWith(compareBy({ it.chapter }, { it.verse }))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Favorites", color = theme.primaryTextColor) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = theme.accentColor
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = theme.backgroundColor)
            )
        },
        containerColor = theme.backgroundColor
    ) { innerPadding ->
        if (favoriteIds.isEmpty()) {
            // Empty state
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Default.FavoriteBorder,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = theme.secondaryTextColor
                )
                Text(
                    "No Favorites Yet",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = theme.primaryTextColor,
                    modifier = Modifier.padding(top = 16.dp)
                )
                Text(
                    "Tap the heart icon on any verse to save it here.",
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                    color = theme.secondaryTextColor,
                    modifier = Modifier.padding(top = 8.dp, start = 40.dp, end = 40.dp)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // The sort switch: 48 dp, and TalkBack hears which is selected.
                item {
                    Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        LanguageSwitch(listOf("Recent", "Chapter Order"), sortOrder.ordinal, theme) {
                            sortOrder = SortOrder.entries[it]
                        }
                    }
                }

                items(favoriteVerses, key = { it.id }) { verse ->
                    FavoriteVerseRow(
                        verse = verse,
                        theme = theme,
                        fontSize = fontSize,
                        snippet = snippet(verse, language, preferred),
                        onClick = { onVerseClick(verse.id) },
                        onRemove = { settings.toggleFavorite(verse.id) }
                    )
                    HorizontalDivider(
                        color = theme.cardBackgroundColor,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoriteVerseRow(
    verse: Verse,
    theme: AppTheme,
    fontSize: Float,
    snippet: String,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Chapter ${verse.chapter}, Verse ${verse.verse}",
                fontSize = 12.sp,
                color = theme.accentColor
            )
            Spacer(Modifier.weight(1f))
            // A 48 dp target; it removes at once, as on iOS.
            IconButton(onClick = onRemove) {
                Icon(Icons.Default.Favorite, contentDescription = "Remove from favorites", tint = theme.slippedColor)
            }
        }
        Text(
            verse.slok.split("\n").firstOrNull() ?: "",
            fontSize = (fontSize - 2).sp,
            color = theme.primaryTextColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("favorite.preview")
        )
        Text(
            snippet,
            fontSize = (fontSize - 4).sp,
            color = theme.secondaryTextColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("favorite.preview")
        )
    }
}

/** The reading view's translation, without the verse's own number, cut at 120 characters (PT 1.6, 2.12). */
private fun snippet(verse: Verse, language: String, preferred: String): String {
    val entries = verse.translations.map { ReadingLogic.Entry(it.author, it.language.name.lowercase(), it.text) }
    val text = ReadingLogic.shown(entries, verse.chapter, verse.verse, language, preferred)?.text ?: return ""
    return ReadingLogic.cut(text, 120) ?: text
}
