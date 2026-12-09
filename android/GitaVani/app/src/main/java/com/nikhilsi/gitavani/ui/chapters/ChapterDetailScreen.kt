package com.nikhilsi.gitavani.ui.chapters

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nikhilsi.gitavani.audio.ChapterPlayback
import com.nikhilsi.gitavani.audio.LocalChapterPlayer
import com.nikhilsi.gitavani.data.GitaDataService
import com.nikhilsi.gitavani.logic.ReadingLogic
import com.nikhilsi.gitavani.model.Verse
import com.nikhilsi.gitavani.state.AppSettings
import com.nikhilsi.gitavani.theme.AppTheme
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChapterDetailScreen(
    chapterNumber: Int,
    dataService: GitaDataService,
    settings: AppSettings,
    theme: AppTheme,
    onVerseClick: (String) -> Unit,
    onSettingsClick: () -> Unit,
    onFavoritesClick: () -> Unit,
    onBack: () -> Unit
) {
    val fontSize by settings.fontSize.collectAsState()
    val defaultLanguage by settings.defaultLanguage.collectAsState()
    val favoriteIds by settings.favoriteVerseIds.collectAsState()
    val chapter = dataService.chapter(chapterNumber)
    val verses = dataService.versesForChapter(chapterNumber)
    var showFullSummary by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    // The chapter player (spec 6.3, PT 2.1.2). Nothing is in the player before the first Play: Previous and Next
    // then move the verse Play starts from. Otherwise Play starts at verse 1 after the chapter played to its end,
    // else at the verse at the top of the list.
    val player = LocalChapterPlayer.current
    val playerState by player.state.collectAsState()
    val endedChapter by ChapterPlayback.endedChapter.collectAsState()
    val speed by settings.playbackSpeed.collectAsState()
    val follow by settings.followAlong.collectAsState()
    val verseIds = remember(verses) { verses.map { it.id } }
    val loadedHere = playerState.chapter == chapterNumber
    // Where Previous and Next before Play put the start. Forgotten whenever the player would unload, as iOS's
    // paused load is: leaving the chapter or opening its search.
    var chosenStart by rememberSaveable { mutableStateOf<Int?>(null) }
    fun leave(go: () -> Unit) {
        chosenStart = null
        go()
    }
    val topVerse by remember { derivedStateOf { listState.layoutInfo.visibleItemsInfo.firstOrNull()?.key as? String } }
    val startIndex = chosenStart ?: if (endedChapter == chapterNumber) 0 else ReadingLogic.startIndex(topVerse, verseIds)
    val current = if (loadedHere) playerState.index else startIndex

    // Saved, so rotation, folding and coming back from a result keep the search (spec 7.1.9).
    var searchText by rememberSaveable { mutableStateOf("") }
    var debouncedText by rememberSaveable { mutableStateOf("") }
    var searchActive by rememberSaveable { mutableStateOf(false) }
    fun closeSearch() {
        searchText = ""
        debouncedText = ""
        searchActive = false
    }
    // Opening the search puts the cursor in it, as on iOS. Only a tap does: coming back to an open search
    // from a result leaves the keyboard down.
    val searchFocus = remember { FocusRequester() }
    var focusSearch by remember { mutableStateOf(false) }
    fun openSearch() {
        searchActive = true
        focusSearch = true
        player.unload()          // opening search stops the chapter (PT 2.1.7)
        chosenStart = null
    }
    LaunchedEffect(focusSearch) {
        if (focusSearch) {
            searchFocus.requestFocus()
            focusSearch = false
        }
    }
    // Back closes an open search before it leaves the screen (spec 7.1.5).
    BackHandler(enabled = searchActive) { closeSearch() }

    LaunchedEffect(searchText) {
        delay(300)
        debouncedText = searchText
    }

    // Follow: when the recited verse changes, it scrolls to the top (PT 2.1.3). Only a change: reconnecting after a
    // rotation or an unlock, or turning Follow on, leaves the reader's scrolling alone. Item 0 is the chapter header.
    var followedIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    LaunchedEffect(playerState.index, loadedHere) {
        if (!loadedHere || playerState.index == followedIndex) return@LaunchedEffect
        followedIndex = playerState.index
        if (follow && !searchActive) listState.animateScrollToItem(playerState.index + 1)
    }
    // The debug hook that opens a chapter and plays it (spec 4.2.7).
    LaunchedEffect(playerState.connected, player.playWhenConnected) {
        if (playerState.connected && player.playWhenConnected) {
            player.playWhenConnected = false
            player.playPause(chapterNumber, verseIds, startIndex, speed)
        }
    }

    val isSearching = debouncedText.trim().length >= 2
    val filteredVerses = remember(debouncedText, isSearching, verses) {
        if (!isSearching) verses
        else {
            val query = debouncedText.trim().lowercase()
            verses.filter { verse ->
                verse.slok.lowercase().contains(query) ||
                verse.transliteration.lowercase().contains(query) ||
                verse.translations.any { it.text.lowercase().contains(query) }
            }
        }
    }

    val chapterTitle = if (defaultLanguage == "hindi") chapter?.name ?: "" else chapter?.transliteration ?: ""
    val chapterSubtitle = chapter?.meaning?.oppositeLanguage(defaultLanguage) ?: ""

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Chapter $chapterNumber",
                        color = theme.primaryTextColor
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = theme.accentColor
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { if (searchActive) closeSearch() else openSearch() }) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = theme.accentColor
                        )
                    }
                    IconButton(onClick = { leave(onFavoritesClick) }) {
                        Icon(
                            imageVector = if (favoriteIds.isEmpty()) Icons.Default.FavoriteBorder else Icons.Default.Favorite,
                            contentDescription = "Favorites",
                            tint = theme.accentColor
                        )
                    }
                    IconButton(onClick = { leave(onSettingsClick) }) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = theme.accentColor
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = theme.backgroundColor
                )
            )
        },
        bottomBar = {
            // Hidden while search is open, which also unloads the player (PT 1.3).
            if (!searchActive && verses.isNotEmpty()) {
                PlayerBar(
                    position = "Verse ${current + 1} of ${if (loadedHere) playerState.count else verses.size}",
                    playing = loadedHere && playerState.playing,
                    enabled = playerState.connected,
                    hasNext = current + 1 < verses.size,
                    speed = speed,
                    follow = follow,
                    theme = theme,
                    onSpeed = {
                        settings.setPlaybackSpeed(it)
                        player.setSpeed(it)
                    },
                    onPrevious = { if (loadedHere) player.previous() else chosenStart = ReadingLogic.previousIndex(startIndex, 0.0) },
                    onPlayPause = {
                        player.playPause(chapterNumber, verseIds, startIndex, speed)
                        chosenStart = null
                    },
                    onNext = { if (loadedHere) player.next() else ReadingLogic.nextIndex(startIndex, verses.size)?.let { chosenStart = it } },
                    onFollow = { settings.setFollowAlong(it) },
                )
            }
        },
        containerColor = theme.backgroundColor
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                // Search results stop above the keyboard, so the last ones can be scrolled into view (spec 7.1.8).
                .consumeWindowInsets(innerPadding)
                .imePadding()
        ) {
            if (searchActive) {
                SearchBar(
                    query = searchText,
                    onQueryChange = { searchText = it },
                    onSearch = { },
                    active = false,
                    onActiveChange = { },
                    placeholder = { Text("Search this chapter...") },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = theme.secondaryTextColor)
                    },
                    trailingIcon = {
                        IconButton(onClick = { closeSearch() }) {
                            Icon(Icons.Default.Close, contentDescription = "Close search", tint = theme.secondaryTextColor)
                        }
                    },
                    colors = SearchBarDefaults.colors(
                        containerColor = theme.cardBackgroundColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .focusRequester(searchFocus)
                ) { }
            }

            LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                // Chapter summary card (hide when searching)
                if (!isSearching && chapter != null) {
                    item(key = "header") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .background(theme.cardBackgroundColor, RoundedCornerShape(12.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = chapterTitle,
                                fontSize = (fontSize + 2).sp,
                                fontWeight = FontWeight.SemiBold,
                                color = theme.primaryTextColor
                            )
                            Text(
                                text = chapterSubtitle,
                                fontSize = (fontSize - 2).sp,
                                color = theme.secondaryTextColor
                            )
                            Text(
                                text = chapter.summary.forLanguage(defaultLanguage),
                                fontSize = fontSize.sp,
                                color = theme.primaryTextColor,
                                maxLines = if (showFullSummary) Int.MAX_VALUE else 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.animateContentSize()
                            )
                            Text(
                                text = if (showFullSummary) "Show less" else "Read more...",
                                fontSize = (fontSize - 4).sp,
                                color = theme.accentColor,
                                modifier = Modifier.clickable { showFullSummary = !showFullSummary }
                            )
                        }
                    }
                }

                if (isSearching && filteredVerses.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = null,
                                modifier = Modifier.size(36.dp),
                                tint = theme.secondaryTextColor
                            )
                            Text(
                                "No results in this chapter",
                                fontSize = 14.sp,
                                color = theme.secondaryTextColor
                            )
                        }
                    }
                }

                // Verse list
                items(filteredVerses, key = { it.id }) { verse ->
                    VerseListRowItem(
                        verse = verse,
                        theme = theme,
                        fontSize = fontSize,
                        modifier = Modifier
                            .clickable { leave { onVerseClick(verse.id) } }
                            .padding(horizontal = 16.dp)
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
private fun VerseListRowItem(
    verse: Verse,
    theme: AppTheme,
    fontSize: Float,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Verse ${verse.verse}",
            fontSize = (fontSize - 2).sp,
            fontWeight = FontWeight.SemiBold,
            color = theme.accentColor
        )
        Text(
            text = verse.slok.split("\n").firstOrNull() ?: "",
            fontSize = fontSize.sp,
            color = theme.primaryTextColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
