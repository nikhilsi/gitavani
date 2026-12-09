package com.nikhilsi.gitavani.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.automirrored.filled.Subject
import androidx.compose.material.icons.filled.SwipeRight
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nikhilsi.gitavani.theme.AppTheme

private data class HelpItem(
    val icon: ImageVector,
    val title: String,
    val description: String
)

// iOS's Help, item for item (HelpView.swift), with Android's names where iOS names its own pieces.
private val helpItems = listOf(
    HelpItem(
        Icons.Filled.AutoStories,
        "Read a Chapter",
        "Open a chapter to read it top to bottom, each verse with one translation. Tap the translator's name at the top to choose another. Tap a verse for its word meanings, commentary and Learn (Android 13 and later)."
    ),
    HelpItem(
        Icons.Filled.PlayCircle,
        "Listen and Read Along",
        "Tap Play at the bottom of a chapter to hear it from the verse named in the player. The verse being recited is highlighted word by word. Follow keeps it on screen and the speed button sets the pace. Playback keeps going when you lock the phone and stops when you open a verse, search or leave the chapter."
    ),
    HelpItem(
        Icons.Default.SwipeRight,
        "Navigate Verses",
        "Swipe left or right on the verse screen to move between verses. You can also use the Previous/Next buttons at the bottom."
    ),
    HelpItem(
        Icons.Default.Translate,
        "Switch Language",
        "On the verse screen, tap English or Hindi to switch the translation language. Tap an author's name to see their translation."
    ),
    HelpItem(
        Icons.AutoMirrored.Filled.MenuBook,
        "Transliteration",
        "Tap the book icon on the verse screen to show Sanskrit verses in Roman script. You can also toggle this in Settings."
    ),
    HelpItem(
        Icons.AutoMirrored.Filled.ListAlt,
        "Word by Word",
        "Tap Word by word on the verse screen to see each word of the verse in Devanagari and Roman letters, with its meaning. Meanings are from Swami Sivananda."
    ),
    HelpItem(
        Icons.Outlined.School,
        "Learn to Chant",
        "Tap Learn on a verse to practice chanting it, one line at a time. The reciter chants a line, then you chant it back. GitaVani listens on the device and marks each word Right or Slipped, with one tip for the next try. The lesson ends when you chant the whole verse from memory. Headphones help. Audio stays on your device. Learn needs Android 13 or later and a one-time download from Google. The lesson is called Abhyāsa, practice, after verse 6.35: the restless mind is steadied by practice and letting go."
    ),
    HelpItem(
        Icons.AutoMirrored.Filled.Subject,
        "Commentaries",
        "Scroll below the translation on any verse to find commentaries from 17 scholars in English, Hindi, and Sanskrit. Use the language and author tabs to switch between them."
    ),
    HelpItem(
        Icons.Default.Search,
        "Search Verses",
        "Search from the home screen to find any verse by its Sanskrit, Roman letters or translation. Search inside a chapter to look in that chapter only."
    ),
    HelpItem(
        Icons.Default.Favorite,
        "Favorites",
        "Tap the heart icon on the verse screen to save a verse as a favorite. Access your saved verses from the heart icon in the toolbar. Sort by recent or chapter order."
    ),
    HelpItem(
        Icons.Default.Share,
        "Share Verses",
        "Tap the share icon on the verse screen to share a verse as a themed image card. The card has the Sanskrit and the translation. It adds the Roman letters when they're on."
    ),
    HelpItem(
        Icons.Default.Palette,
        "Change Theme",
        "Go to Settings (gear icon) to choose between 4 themes: Sattva (light), Parchment (warm), Dusk (dark), or Lotus (saffron)."
    ),
    HelpItem(
        Icons.Default.FormatSize,
        "Adjust Font Size",
        "In Settings, use the font size slider to make text larger or smaller (14–28pt). Text also grows with your phone's font size setting."
    ),
    HelpItem(
        Icons.Default.Bookmark,
        "Resume Reading",
        "GitaVani remembers where you left off. Tap Continue Reading on the home screen to go back there. It opens the screen you were on: the chapter or the verse."
    ),
    HelpItem(
        Icons.AutoMirrored.Filled.Notes,
        "Chapter Summary",
        "Tap Read more at the top of a chapter to see the whole summary. Tap Show less to fold it again."
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpScreen(
    theme: AppTheme,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Help", color = theme.primaryTextColor) },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(
                "How to use GitaVani",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = theme.primaryTextColor
            )

            helpItems.forEach { item ->
                Row(
                    modifier = Modifier.padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        item.icon,
                        contentDescription = null,
                        tint = theme.accentColor,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            item.title,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = theme.primaryTextColor
                        )
                        Text(
                            item.description,
                            fontSize = 14.sp,
                            color = theme.secondaryTextColor,
                            lineHeight = 20.sp
                        )
                    }
                }
            }
        }
    }
}
