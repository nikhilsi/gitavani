package com.nikhilsi.gitavani.ui.verses

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.ui.platform.LocalContext
import com.nikhilsi.gitavani.audio.AudioService
import com.nikhilsi.gitavani.data.CommentaryState
import com.nikhilsi.gitavani.data.GitaDataService
import com.nikhilsi.gitavani.model.Verse
import com.nikhilsi.gitavani.model.VerseWords
import com.nikhilsi.gitavani.learn.deviceCanLearn
import com.nikhilsi.gitavani.state.AppSettings
import com.nikhilsi.gitavani.state.LearnProgress
import com.nikhilsi.gitavani.state.ReadingProgress
import com.nikhilsi.gitavani.theme.AppTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerseDetailScreen(
    initialVerseId: String,
    dataService: GitaDataService,
    settings: AppSettings,
    readingProgress: ReadingProgress,
    audioService: AudioService,
    learnProgress: LearnProgress,
    theme: AppTheme,
    onLearnClick: (String) -> Unit,
    onSettingsClick: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val allVerses = dataService.verses
    val foundIndex = allVerses.indexOfFirst { it.id == initialVerseId }
    // An unknown verse id shows "Verse not found", as on iOS, rather than opening verse 1.1 (spec 7.1.4).
    if (foundIndex < 0) {
        VerseNotFound(theme, onBack)
        return
    }
    val initialIndex = foundIndex
    val fontSize by settings.fontSize.collectAsState()
    val defaultLanguage by settings.defaultLanguage.collectAsState()
    val showTransliteration by settings.showTransliteration.collectAsState()
    val showWordByWord by settings.showWordByWord.collectAsState()
    val favoriteIds by settings.favoriteVerseIds.collectAsState()
    val isPlaying by audioService.isPlaying.collectAsState()
    val currentAudioVerseId by audioService.currentVerseId.collectAsState()
    val learnStatuses by learnProgress.statuses.collectAsState()
    val deviceCanLearn = remember { deviceCanLearn(context) }
    val coroutineScope = rememberCoroutineScope()

    val pagerState = rememberPagerState(initialPage = initialIndex) { allVerses.size }

    // Stop audio when verse changes
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            val verse = allVerses.getOrNull(page)
            if (verse != null) {
                readingProgress.update(verse.chapter, verse.verse)
                // Stop audio if navigated away from the playing verse
                if (currentAudioVerseId != null && currentAudioVerseId != verse.id) {
                    audioService.stop()
                }
            }
        }
    }

    Scaffold(
        topBar = {
            // No title, as on iOS: "Chapter X, Verse Y" is the first line of the content (spec 7.1.7).
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = theme.accentColor
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onSettingsClick) {
                        Icon(
                            Icons.Default.Settings,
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
            VerseNavigationBar(
                hasPrevious = pagerState.currentPage > 0,
                hasNext = pagerState.currentPage < allVerses.size - 1,
                theme = theme,
                onPrevious = {
                    val target = pagerState.currentPage - 1
                    if (target >= 0) {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(target)
                        }
                    }
                },
                onNext = {
                    val target = pagerState.currentPage + 1
                    if (target < allVerses.size) {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(target)
                        }
                    }
                }
            )
        },
        containerColor = theme.backgroundColor
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            key = { allVerses[it].id }
        ) { page ->
            val verse = allVerses[page]
            // The chapter's commentaries load off the main thread the first time one of its verses shows.
            // A cached chapter shows at once; otherwise the placeholder holds the space until it loads.
            val commentaryState by produceState(
                dataService.cachedCommentaries(verse) ?: CommentaryState.Loading, verse.id
            ) {
                value = dataService.commentaries(verse)
            }
            VerseContent(
                verse = verse,
                commentaryState = commentaryState,
                theme = theme,
                fontSize = fontSize,
                showTransliteration = showTransliteration,
                isFavorite = favoriteIds.contains(verse.id),
                settings = settings,
                words = dataService.words(verse.id),
                showWordByWord = showWordByWord,
                onToggleWordByWord = { settings.setShowWordByWord(!showWordByWord) },
                onToggleTransliteration = {
                    settings.setShowTransliteration(!showTransliteration)
                },
                onToggleFavorite = { settings.toggleFavorite(verse.id) },
                onPlayPause = { audioService.play(verse.id) },
                learnStatus = learnStatuses[verse.id],
                onLearn = if (deviceCanLearn && dataService.words(verse.id)?.learn == true) {
                    { audioService.stop(); onLearnClick(verse.id) }
                } else null,
                onShare = {
                    val lang = if (defaultLanguage == "hindi") com.nikhilsi.gitavani.model.Language.HINDI else com.nikhilsi.gitavani.model.Language.ENGLISH
                    val translation = verse.translations.firstOrNull { it.language == lang }
                        ?: verse.translations.firstOrNull()

                    // Render themed image card
                    val bitmap = ShareCardRenderer.render(
                        verse = verse,
                        translation = translation,
                        showTransliteration = showTransliteration,
                        theme = theme
                    )
                    val imageUri = ShareCardRenderer.saveBitmapToCache(context, bitmap)

                    val shareText = buildString {
                        appendLine("Bhagavad Gita — Chapter ${verse.chapter}, Verse ${verse.verse}")
                        appendLine()
                        appendLine(verse.slok)
                        if (translation != null) {
                            appendLine()
                            appendLine(translation.text)
                            appendLine("— ${translation.author}")
                        }
                        appendLine()
                        append("Shared via GitaVani")
                    }

                    val intent = if (imageUri != null) {
                        Intent(Intent.ACTION_SEND).apply {
                            type = "image/png"
                            putExtra(Intent.EXTRA_STREAM, imageUri)
                            putExtra(Intent.EXTRA_TEXT, shareText)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                    } else {
                        Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                    }
                    try {
                        context.startActivity(Intent.createChooser(intent, "Share Verse"))
                    } catch (_: ActivityNotFoundException) { }
                },
                isPlaying = isPlaying && currentAudioVerseId == verse.id
            )
        }
    }
}

@Composable
private fun VerseContent(
    verse: Verse,
    commentaryState: CommentaryState,
    theme: AppTheme,
    fontSize: Float,
    showTransliteration: Boolean,
    isFavorite: Boolean,
    isPlaying: Boolean,
    settings: AppSettings,
    words: VerseWords?,
    showWordByWord: Boolean,
    onToggleWordByWord: () -> Unit,
    onToggleTransliteration: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPlayPause: () -> Unit,
    learnStatus: LearnProgress.Status?,
    onLearn: (() -> Unit)?,
    onShare: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            "Chapter ${verse.chapter}, Verse ${verse.verse}",
            color = theme.secondaryTextColor,
            fontSize = 15.sp
        )

        // Sanskrit shlok
        ShlokSection(
            slok = verse.slok,
            transliteration = verse.transliteration,
            showTransliteration = showTransliteration,
            theme = theme,
            fontSize = fontSize
        )

        // Action bar
        ActionBar(
            isPlaying = isPlaying,
            showTransliteration = showTransliteration,
            isFavorite = isFavorite,
            theme = theme,
            onPlayPause = onPlayPause,
            onToggleTransliteration = onToggleTransliteration,
            onToggleFavorite = onToggleFavorite,
            onShare = onShare,
            learnStatus = learnStatus,
            onLearn = onLearn
        )

        // Word by word meanings
        if (words != null) {
            WordByWordSection(
                words = words,
                expanded = showWordByWord,
                onToggle = onToggleWordByWord,
                theme = theme,
                fontSize = fontSize
            )
        }

        // Translation
        TranslationSection(
            translations = verse.translations,
            theme = theme,
            fontSize = fontSize,
            settings = settings
        )

        HorizontalDivider(color = theme.secondaryTextColor.copy(alpha = 0.3f))

        // Commentary
        when (commentaryState) {
            // A fixed height while loading, so the page doesn't jump when it arrives.
            CommentaryState.Loading -> Box(Modifier.fillMaxWidth().height(160.dp))
            CommentaryState.Failed -> CommentaryUnavailable(theme)
            is CommentaryState.Ready -> CommentarySection(
                commentaries = commentaryState.commentaries,
                theme = theme,
                fontSize = fontSize,
                settings = settings
            )
        }
    }
}

@Composable
private fun VerseNavigationBar(
    hasPrevious: Boolean,
    hasNext: Boolean,
    theme: AppTheme,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    // Clears the system navigation bar: with 3-button navigation the buttons sat behind it (spec 7.5.1).
    Column(Modifier.background(theme.backgroundColor).navigationBarsPadding()) {
        HorizontalDivider(color = theme.secondaryTextColor.copy(alpha = 0.3f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = onPrevious,
                enabled = hasPrevious
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = null,
                    tint = if (hasPrevious) theme.accentColor else theme.secondaryTextColor.copy(alpha = 0.4f)
                )
                Text(
                    "Previous",
                    color = if (hasPrevious) theme.accentColor else theme.secondaryTextColor.copy(alpha = 0.4f),
                    fontSize = 14.sp
                )
            }
            TextButton(
                onClick = onNext,
                enabled = hasNext
            ) {
                Text(
                    "Next",
                    color = if (hasNext) theme.accentColor else theme.secondaryTextColor.copy(alpha = 0.4f),
                    fontSize = 14.sp
                )
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = if (hasNext) theme.accentColor else theme.secondaryTextColor.copy(alpha = 0.4f)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VerseNotFound(theme: AppTheme, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = theme.accentColor)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = theme.backgroundColor)
            )
        },
        containerColor = theme.backgroundColor
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
            Text("Verse not found", color = theme.secondaryTextColor)
        }
    }
}
