package com.nikhilsi.gitavani.ui.verses

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nikhilsi.gitavani.state.LearnProgress
import com.nikhilsi.gitavani.theme.AppTheme

private class ActionButton(
    val icon: ImageVector,
    val word: String,
    val color: Color,
    val spoken: String,
    val state: String? = null,
    val onClick: () -> Unit
)

/**
 * The buttons under the verse (PT 1.4): Play, Romanize, Save, Share, and Learn when the phone and the verse allow it.
 * Equal widths. Each shows its word under the icon when every word fits whole in its share, else all show icons
 * alone, as iOS does; a button without its word keeps its spoken label.
 */
@Composable
fun ActionBar(
    isPlaying: Boolean,
    showTransliteration: Boolean,
    isFavorite: Boolean,
    theme: AppTheme,
    onPlayPause: () -> Unit,
    onToggleTransliteration: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
    learnStatus: LearnProgress.Status? = null,
    onLearn: (() -> Unit)? = null
) {
    val accent = theme.accentColor
    val buttons = buildList {
        add(
            ActionButton(
                if (isPlaying) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Outlined.VolumeUp,
                if (isPlaying) "Pause" else "Play", accent,
                if (isPlaying) "Pause audio" else "Play audio", onClick = onPlayPause
            )
        )
        add(
            ActionButton(
                if (showTransliteration) Icons.AutoMirrored.Filled.MenuBook else Icons.AutoMirrored.Outlined.MenuBook,
                "Romanize", accent,
                if (showTransliteration) "Hide transliteration" else "Show transliteration", onClick = onToggleTransliteration
            )
        )
        add(
            ActionButton(
                if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                if (isFavorite) "Saved" else "Save", if (isFavorite) theme.slippedColor else accent,
                if (isFavorite) "Remove from favorites" else "Add to favorites", onClick = onToggleFavorite
            )
        )
        add(ActionButton(Icons.Default.Share, "Share", accent, "Share verse", onClick = onShare))
        if (onLearn != null) {
            val word = when (learnStatus) {
                LearnProgress.Status.LEARNED -> "Learned"
                LearnProgress.Status.LEARNING -> "Learning"
                null -> "Learn"
            }
            add(
                ActionButton(
                    if (learnStatus == LearnProgress.Status.LEARNED) Icons.Filled.School else Icons.Outlined.School,
                    word, accent, "Learn to chant this verse", if (learnStatus == null) "New" else word, onLearn
                )
            )
        }
    }

    val measurer = rememberTextMeasurer()
    // The style the words are drawn in: Text merges the theme's style, letter spacing included.
    val wordStyle = LocalTextStyle.current.merge(TextStyle(fontSize = 12.sp))
    BoxWithConstraints(modifier.fillMaxWidth()) {
        // 4 dp each side, so a word never fills its button edge to edge.
        val padding = with(LocalDensity.current) { 8.dp.roundToPx() }
        val share = constraints.maxWidth / buttons.size
        val showWords = buttons.all {
            measurer.measure(it.word, wordStyle, maxLines = 1, softWrap = false).size.width + padding <= share
        }
        Row(Modifier.fillMaxWidth()) {
            buttons.forEach { ActionBarButton(it, showWords, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun ActionBarButton(button: ActionButton, showWord: Boolean, modifier: Modifier) {
    Column(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clickable(role = Role.Button, onClick = button.onClick)
            .clearAndSetSemantics {
                contentDescription = button.spoken
                button.state?.let { stateDescription = it }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(button.icon, contentDescription = null, tint = button.color, modifier = Modifier.size(24.dp))
        if (showWord) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = button.word,
                fontSize = 12.sp,
                color = button.color,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}
