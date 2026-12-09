package com.nikhilsi.gitavani.ui.chapters

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.nikhilsi.gitavani.audio.ChapterPlayback
import com.nikhilsi.gitavani.audio.LocalChapterPlayer
import com.nikhilsi.gitavani.data.GitaDataService
import com.nikhilsi.gitavani.logic.ReadingLogic
import com.nikhilsi.gitavani.model.Verse
import com.nikhilsi.gitavani.state.AppSettings
import com.nikhilsi.gitavani.state.ReadingProgress
import com.nikhilsi.gitavani.theme.AppTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val HEADER = "header"

/**
 * The chapter's reading view (spec 7.4; PT 1.3): the header with the translation menu, then every verse top to bottom
 * with one translation, and the player bar. The verse at the top of the list is the reader's place.
 *
 * [initialVerse] (0 for none) is Continue Reading's verse: the list opens there, and with [openVerse] that verse's
 * screen opens on top once, so Back lands in the chapter at that verse.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChapterDetailScreen(
    chapterNumber: Int,
    initialVerse: Int,
    openVerse: Boolean,
    dataService: GitaDataService,
    settings: AppSettings,
    readingProgress: ReadingProgress,
    theme: AppTheme,
    onVerseClick: (String) -> Unit,
    onSettingsClick: () -> Unit,
    onFavoritesClick: () -> Unit,
    onBack: () -> Unit
) {
    val fontSize by settings.fontSize.collectAsState()
    val defaultLanguage by settings.defaultLanguage.collectAsState()
    val showTransliteration by settings.showTransliteration.collectAsState()
    val prefEnglish by settings.preferredEnglishAuthor.collectAsState()
    val prefHindi by settings.preferredHindiAuthor.collectAsState()
    val favoriteIds by settings.favoriteVerseIds.collectAsState()
    val chapter = dataService.chapter(chapterNumber)
    val verses = dataService.versesForChapter(chapterNumber)
    val language = ReadingLogic.normalized(defaultLanguage)
    val preferred = if (language == "hindi") prefHindi else prefEnglish
    val rows = remember(verses, language, preferred) { verses.map { it to shown(it, language, preferred) } }
    val verseIds = remember(verses) { verses.map { it.id } }
    // Continue Reading's verse is where the list starts, not a jump after the screen shows (breaker steps 7-9, 6).
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = verses.indexOfFirst { it.id == "BG$chapterNumber.$initialVerse" }
            .takeIf { initialVerse > 0 && it >= 0 }?.plus(if (chapter != null) 1 else 0) ?: 0
    )
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    var showFullSummary by rememberSaveable { mutableStateOf(false) }

    // Search (spec 7.4.7). Saved, so rotation and coming back from a result keep it (spec 7.1.9).
    var searchText by rememberSaveable { mutableStateOf("") }
    var debouncedText by rememberSaveable { mutableStateOf("") }
    var searchActive by rememberSaveable { mutableStateOf(false) }
    // The query the results last scrolled to the top for: coming back from a result or rotating keeps the place.
    var scrolledQuery by rememberSaveable { mutableStateOf("") }
    val searching = searchActive && ReadingLogic.isSearching(debouncedText)
    // Search looks only at what the reader can see (PT 2.3).
    val listed = if (!searching) rows else rows.filter { (verse, shown) ->
        ReadingLogic.matches(debouncedText, listOfNotNull(verse.slok, verse.transliteration.takeIf { showTransliteration }, shown?.text))
    }
    val headerShown = !searchActive && chapter != null

    /** The list position of a verse, or the header for null. */
    fun itemIndex(id: String?): Int? {
        if (id == null || id == HEADER) return if (headerShown) 0 else null
        val i = listed.indexOfFirst { it.first.id == id }
        return if (i < 0) null else i + (if (headerShown) 1 else 0)
    }

    // The verse (or the header) at the top of the list: the reader's place.
    val topKey by remember { derivedStateOf { listState.layoutInfo.visibleItemsInfo.firstOrNull()?.key as? String } }

    /** Scrolls as the app, not the reader: only the reader's own drags save the place (spec 7.4.10). */
    fun scrollTo(id: String?, animate: Boolean = false) {
        val index = itemIndex(id) ?: return
        scope.launch { if (animate) listState.animateScrollToItem(index) else listState.scrollToItem(index) }
    }

    /** Puts the verse at the top back at the top, after the layout changed under it (spec 7.4.11). */
    fun reanchor() {
        val index = listState.firstVisibleItemIndex
        scope.launch { listState.scrollToItem(index) }
    }

    /** The verse at the top is the place, with screen "chapter". The header and search save nothing. */
    fun savePlace(id: String?) {
        if (searchActive) return
        val (c, v) = ChapterPlayback.place(id) ?: return
        readingProgress.update(c, v, "chapter")
    }

    // The chapter player (spec 6.3, PT 2.1.2).
    val player = LocalChapterPlayer.current
    val playerState by player.state.collectAsState()
    val endedChapter by ChapterPlayback.endedChapter.collectAsState()
    val speed by settings.playbackSpeed.collectAsState()
    val follow by settings.followAlong.collectAsState()
    val loadedHere = playerState.chapter == chapterNumber
    // Where Previous and Next before Play put the start. Forgotten whenever the player would unload, as iOS's paused
    // load is: leaving the chapter or opening its search. While set, that verse is the current one (spec 7.4.4).
    var chosenStart by rememberSaveable { mutableStateOf<Int?>(null) }
    val startIndex = chosenStart ?: if (endedChapter == chapterNumber) 0 else ReadingLogic.startIndex(topKey, verseIds)
    val current = if (loadedHere) playerState.index else startIndex
    val currentId = if (loadedHere) verseIds.getOrNull(playerState.index) else chosenStart?.let { verseIds.getOrNull(it) }

    // Coming and going (PT 1.3). [away] is set when the reader leaves for another screen of the app, so a return from
    // the background or a rotation doesn't count as coming back.
    var appeared by rememberSaveable { mutableStateOf(false) }
    var away by rememberSaveable { mutableStateOf(false) }
    var openedVerseId by rememberSaveable { mutableStateOf<String?>(null) }
    var topBeforeSearch by rememberSaveable { mutableStateOf<String?>(null) }
    var returnAfterSearch by remember { mutableStateOf<String?>(null) }

    fun leave(go: () -> Unit) {
        // A second tap while the first is still opening a screen does nothing (breaker steps 7-9, 12).
        if (!lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return
        chosenStart = null
        away = true
        go()
    }

    fun open(verse: Verse) {
        if (!lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return
        openedVerseId = verse.id
        leave { onVerseClick(verse.id) }
    }

    val searchFocus = remember { FocusRequester() }
    var focusSearch by remember { mutableStateOf(false) }
    fun openSearch() {
        topBeforeSearch = topKey?.takeIf { it != HEADER }
        searchActive = true
        focusSearch = true
        player.unload()          // opening search stops the chapter (PT 2.1.7)
        chosenStart = null
    }
    fun closeSearch() {
        searchText = ""
        debouncedText = ""
        scrolledQuery = ""
        searchActive = false
        // Back to the verse the reader was on, which is the place again (spec 7.4.7, SR 20).
        returnAfterSearch = topBeforeSearch ?: HEADER
        savePlace(topBeforeSearch)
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
    // Each new query starts at the first match.
    LaunchedEffect(debouncedText) {
        if (searching && debouncedText != scrolledQuery) {
            scrolledQuery = debouncedText
            listState.scrollToItem(0)
        }
    }
    // Closing search: once the header is back in the list, return to the verse from before.
    LaunchedEffect(searchActive, returnAfterSearch) {
        val back = returnAfterSearch
        if (!searchActive && back != null) {
            returnAfterSearch = null
            scrollTo(back)
        }
    }

    // Only the reader's own scrolling saves the place (spec 7.4.10): a drag and its fling, below, and whatever is at the
    // top when the reader leaves the screen, which also covers TalkBack, keyboard and mouse scrolling (breaker steps
    // 7-9, 3). Not while the header is at the top, search is open, or a verse plays (the service saves the recited one).
    val saveAfterScroll by rememberUpdatedState {
        if (!(loadedHere && playerState.playing)) savePlace(topKey)
    }

    // Read through rememberUpdatedState, so a resume sees this composition's state (breaker steps 7-9, 9).
    val onResume by rememberUpdatedState {
        if (!appeared) {
            appeared = true
            if (initialVerse > 0 && openVerse) verses.firstOrNull { it.id == "BG$chapterNumber.$initialVerse" }?.let { open(it) }
        } else if (away) {
            away = false
            val lastChapter = readingProgress.lastReadChapter.value
            val lastVerse = readingProgress.lastReadVerse.value
            if (searchActive) {
                // Back from a verse opened from search: the verse opened becomes the place to return to.
                if (openedVerseId != null && lastChapter == chapterNumber) topBeforeSearch = "BG$chapterNumber.$lastVerse"
            } else if (openedVerseId != null) {
                // Swiped on into another chapter: keep that further place.
                if (lastChapter == chapterNumber) {
                    val id = "BG$chapterNumber.$lastVerse"
                    if (id != openedVerseId) scrollTo(id) else reanchor()
                    readingProgress.update(chapterNumber, lastVerse, "chapter")
                }
            } else {
                reanchor()
                if (!(loadedHere && playerState.playing)) savePlace(topKey)
            }
            openedVerseId = null
        }
    }
    LifecycleResumeEffect(Unit) {
        onResume()
        onPauseOrDispose { saveAfterScroll() }
    }

    LaunchedEffect(listState) {
        var dragged = false
        launch { listState.interactionSource.interactions.collect { if (it is DragInteraction.Start) dragged = true } }
        snapshotFlow { listState.isScrollInProgress }.collect { scrolling ->
            if (!scrolling && dragged) {
                dragged = false
                saveAfterScroll()
            }
        }
    }

    // Re-anchoring: a change of text size, Roman letters, language, translator or width keeps the top verse at the top.
    val width = LocalWindowInfo.current.containerSize.width
    val layoutKeys = "$fontSize|$showTransliteration|$language|$preferred|$width"
    var lastLayoutKeys by rememberSaveable { mutableStateOf(layoutKeys) }
    LaunchedEffect(layoutKeys) {
        if (layoutKeys != lastLayoutKeys) {
            lastLayoutKeys = layoutKeys
            reanchor()
        }
    }

    // Follow: when the recited verse changes, it scrolls to the top (PT 2.1.3). Only a change: reconnecting after a
    // rotation or an unlock, or turning Follow on, leaves the reader's scrolling alone.
    var followedIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    // After an unload, the next load follows again, even to the same verse (breaker steps 7-9, 8).
    LaunchedEffect(playerState.connected, loadedHere) {
        if (playerState.connected && !loadedHere) followedIndex = null
    }
    LaunchedEffect(playerState.index, loadedHere) {
        if (!loadedHere || playerState.index == followedIndex) return@LaunchedEffect
        followedIndex = playerState.index
        if (follow && !searchActive) itemIndex(verseIds.getOrNull(playerState.index))?.let { listState.animateScrollToItem(it) }
    }
    // Word follow (spec 6.4): ten times a second while this screen is in front and the chapter plays, the word being
    // recited. Nothing is worked out in the background; it catches up on return, as on iOS. Paused, the word stays.
    var litWord by remember { mutableStateOf<ReadingLogic.WordPosition?>(null) }
    val litVerseId = if (loadedHere) verseIds.getOrNull(playerState.index) else null
    // Bumped by Previous and Next, so a restart of the same verse while paused reads the position again.
    var stepped by remember { mutableIntStateOf(0) }
    LaunchedEffect(litVerseId, playerState.playing, playerState.connected, stepped) {
        // Cleared and read once on every change, paused or not: a new verse never shows the old verse's word, and a
        // paused verse shows its word again after a rotation or a return (breaker steps 7-9, 2).
        litWord = null
        val timing = litVerseId?.let { dataService.timing(it) } ?: return@LaunchedEffect
        fun read() = player.position()?.let { ReadingLogic.litWord(it / 1000.0, timing.lineStarts, timing.lineEnds, timing.words) }
        litWord = read()
        if (!playerState.playing) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val word = read()
                if (word != litWord) litWord = word
                delay(100)
            }
        }
    }

    /**
     * Previous or Next before Play: the start moves there. As iOS's paused load, it's the place now, with screen
     * "chapter", and Follow brings it to the top (PT 2.1.2; breaker steps 7-9, 4).
     */
    fun stepStart(index: Int) {
        chosenStart = index
        val id = verseIds.getOrNull(index) ?: return
        savePlace(id)
        if (follow) scrollTo(id, animate = true)
    }

    // The debug hook that opens a chapter and plays it (spec 4.2.7).
    LaunchedEffect(playerState.connected, player.playWhenConnected) {
        if (playerState.connected && player.playWhenConnected) {
            player.playWhenConnected = false
            // From the hook's verse when it gives one: the list may not have scrolled there yet.
            val from = verseIds.indexOf("BG$chapterNumber.$initialVerse").takeIf { it >= 0 } ?: startIndex
            player.playPause(chapterNumber, verseIds, from, speed)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Chapter $chapterNumber", color = theme.primaryTextColor) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = theme.accentColor)
                    }
                },
                actions = {
                    IconButton(onClick = { if (searchActive) closeSearch() else openSearch() }) {
                        Icon(Icons.Default.Search, contentDescription = "Search", tint = theme.accentColor)
                    }
                    IconButton(onClick = { leave(onFavoritesClick) }) {
                        Icon(
                            if (favoriteIds.isEmpty()) Icons.Default.FavoriteBorder else Icons.Default.Favorite,
                            contentDescription = "Favorites", tint = theme.accentColor,
                        )
                    }
                    IconButton(onClick = { leave(onSettingsClick) }) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = theme.accentColor)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = theme.backgroundColor)
            )
        },
        bottomBar = {
            // Hidden while search is open, which also unloads the player (PT 1.3).
            if (!searchActive && verses.isNotEmpty()) {
                PlayerBar(
                    position = "Verse ${current + 1} of ${verses.size}",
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
                    onPrevious = {
                        if (loadedHere) {
                            player.previous()
                            stepped++
                        } else {
                            stepStart(ReadingLogic.previousIndex(startIndex, 0.0))
                        }
                    },
                    onPlayPause = {
                        player.playPause(chapterNumber, verseIds, startIndex, speed)
                        chosenStart = null
                    },
                    onNext = {
                        if (loadedHere) {
                            player.next()
                            stepped++
                        } else {
                            ReadingLogic.nextIndex(startIndex, verses.size)?.let { stepStart(it) }
                        }
                    },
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
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = theme.secondaryTextColor) },
                    trailingIcon = {
                        IconButton(onClick = { closeSearch() }) {
                            Icon(Icons.Default.Close, contentDescription = "Close search", tint = theme.secondaryTextColor)
                        }
                    },
                    colors = SearchBarDefaults.colors(containerColor = theme.cardBackgroundColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .focusRequester(searchFocus)
                ) { }
            }

            // Content capped at 720 dp and centered (PT 1.3).
            val capped = Modifier.widthIn(max = 720.dp).fillMaxWidth()
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                contentPadding = PaddingValues(start = 6.dp, end = 6.dp, bottom = 24.dp),
            ) {
                if (headerShown && chapter != null) {
                    item(key = HEADER) {
                        ChapterHeader(
                            title = if (language == "hindi") chapter.name else chapter.transliteration,
                            subtitle = chapter.meaning.oppositeLanguage(defaultLanguage),
                            summary = chapter.summary.forLanguage(defaultLanguage),
                            expanded = showFullSummary,
                            onToggle = { showFullSummary = !showFullSummary },
                            language = language,
                            preferred = preferred,
                            theme = theme,
                            fontSize = fontSize,
                            onPickTranslator = { lang, name ->
                                settings.setDefaultLanguage(lang)
                                if (lang == "hindi") settings.setPreferredHindiAuthor(name) else settings.setPreferredEnglishAuthor(name)
                            },
                            modifier = capped,
                        )
                    }
                }
                if (searching && listed.isEmpty()) {
                    item(key = "none") {
                        Column(
                            modifier = capped.padding(vertical = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(36.dp), tint = theme.secondaryTextColor)
                            Text("No results in this chapter", fontSize = 15.sp, color = theme.secondaryTextColor)
                        }
                    }
                }
                items(listed, key = { it.first.id }) { (verse, shown) ->
                    Column(capped) {
                        ReadingVerseRow(
                            verse = verse,
                            shown = shown,
                            showTransliteration = showTransliteration,
                            isCurrent = verse.id == currentId,
                            canPlayFrom = !searchActive,
                            litWord = if (verse.id == litVerseId) litWord else null,
                            lineWordCounts = if (verse.id == litVerseId) wordCounts(dataService, verse.id) else emptyList(),
                            theme = theme,
                            fontSize = fontSize,
                            onOpen = { open(verse) },
                            onPlayFrom = {
                                // Search stops playback, so nothing starts while it's open.
                                if (!searchActive) {
                                    player.playFrom(verseIds, verseIds.indexOf(verse.id), speed)
                                    chosenStart = null
                                }
                            },
                        )
                        HorizontalDivider(
                            color = theme.secondaryTextColor.copy(alpha = 0.3f),
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                }
            }
        }
    }
}

/** Words per chanted line, as iOS counts them: the line's Devanagari split on spaces, empty pieces dropped. */
private fun wordCounts(dataService: GitaDataService, verseId: String): List<Int> =
    dataService.words(verseId)?.lines?.map { ReadingLogic.wordCount(it.deva) }.orEmpty()

/** The reading-view rule's translation for a verse (PT 2.12). */
private fun shown(verse: Verse, language: String, preferred: String): ReadingLogic.Shown? =
    ReadingLogic.shown(
        verse.translations.map { ReadingLogic.Entry(it.author, it.language.name.lowercase(), it.text) },
        verse.chapter, verse.verse, language, preferred,
    )

/** Title, subtitle, the summary with Read more, the translation menu and a divider (PT 1.3). */
@Composable
private fun ChapterHeader(
    title: String,
    subtitle: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    language: String,
    preferred: String,
    theme: AppTheme,
    fontSize: Float,
    onPickTranslator: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, fontSize = (fontSize + 2).sp, fontWeight = FontWeight.SemiBold, color = theme.primaryTextColor)
        Text(subtitle, fontSize = (fontSize - 2).sp, color = theme.secondaryTextColor)
        Text(
            summary,
            fontSize = fontSize.sp,
            lineHeight = (fontSize * 1.2f + 4).sp,
            color = theme.primaryTextColor,
            maxLines = if (expanded) Int.MAX_VALUE else 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp).animateContentSize().testTag("chapter.summary"),
        )
        Box(Modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onToggle), contentAlignment = Alignment.CenterStart) {
            Text(if (expanded) "Show less" else "Read more...", fontSize = (fontSize - 4).sp, color = theme.highlightBarColor)
        }
        TranslationMenu(language, preferred, theme, fontSize, onPickTranslator)
        HorizontalDivider(color = theme.secondaryTextColor.copy(alpha = 0.3f))
    }
}

/**
 * "English · A.C. Bhaktivedanta Swami Prabhupada" with a menu of the eight translators in two sections. One tap sets
 * the app's language and that language's translator (PT 1.3). TalkBack: "Translation", its value, "Choose a translator."
 */
@Composable
private fun TranslationMenu(language: String, preferred: String, theme: AppTheme, fontSize: Float, onPick: (String, String) -> Unit) {
    val current = ReadingLogic.translator(language, preferred)
    val title = "${if (language == "hindi") "Hindi" else "English"} · $current"
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier
                .heightIn(min = 48.dp)
                .clickable(onClickLabel = "choose a translator", role = Role.DropdownList) { open = true }
                .clearAndSetSemantics {
                    contentDescription = "Translation"
                    stateDescription = title
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(title, fontSize = (fontSize - 3).sp, color = theme.secondaryTextColor, modifier = Modifier.weight(1f, fill = false))
            Icon(Icons.Default.ExpandMore, null, tint = theme.secondaryTextColor, modifier = Modifier.size(maxOf(fontSize - 3f, 16f).dp))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for ((sectionLanguage, names) in listOf("english" to ReadingLogic.englishTranslators, "hindi" to ReadingLogic.hindiTranslators)) {
                Text(
                    if (sectionLanguage == "hindi") "Hindi" else "English",
                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = theme.secondaryTextColor,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
                names.forEach { name ->
                    val checked = sectionLanguage == language && name == current
                    DropdownMenuItem(
                        text = { Text(name) },
                        leadingIcon = { if (checked) Icon(Icons.Default.Check, contentDescription = "Selected") else Box(Modifier.size(24.dp)) },
                        onClick = {
                            open = false
                            onPick(sectionLanguage, name)
                        },
                    )
                }
            }
        }
    }
}
