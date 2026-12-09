package com.nikhilsi.gitavani.ui.chapters

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nikhilsi.gitavani.logic.ReadingLogic
import com.nikhilsi.gitavani.model.Verse
import com.nikhilsi.gitavani.theme.AppTheme

/**
 * One verse in the reading view (PT 1.3; iOS ReadingVerseView): "Verse N", the Sanskrit, the Roman letters when they're
 * on, and one translation, with a caption when it isn't the header's translator. The current verse gets the highlight
 * and a bar at the start edge, so it never relies on color alone. Line heights are iOS's font size plus its spacing
 * (spec 10.4). Tap opens the verse; a long press offers Play from This Verse, which TalkBack has as an action. Neither
 * is offered while searching.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReadingVerseRow(
    verse: Verse,
    shown: ReadingLogic.Shown?,
    showTransliteration: Boolean,
    isCurrent: Boolean,
    canPlayFrom: Boolean,
    /** The word being recited, on the current verse only (spec 6.4). */
    litWord: ReadingLogic.WordPosition?,
    /** How many words each chanted line has (chant_data's deva), to find the lit word in the text shown. */
    lineWordCounts: List<Int>,
    theme: AppTheme,
    fontSize: Float,
    onOpen: () -> Unit,
    onPlayFrom: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val caption = when (val c = shown?.caption) {
        is ReadingLogic.Caption.Translator -> "Translation: ${c.author}"
        is ReadingLogic.Caption.English -> "English: ${c.author}"
        else -> null
    }
    // TalkBack (PT 2.10): the number, the translation, the caption, then the Sanskrit. The Roman letters are left
    // out, since an English voice garbles them.
    val spoken = listOfNotNull("Verse ${verse.verse}", shown?.text, caption, verse.slok).joinToString(". ")
    val bar = theme.highlightBarColor

    Box {
        Column(
            Modifier
                .fillMaxWidth()
                .background(if (isCurrent) theme.highlightColor else theme.backgroundColor, RoundedCornerShape(10.dp))
                .drawBehind {
                    if (isCurrent) {
                        drawRoundRect(
                            color = bar,
                            topLeft = Offset(0f, 8.dp.toPx()),
                            size = Size(4.dp.toPx(), size.height - 16.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx()),
                        )
                    }
                }
                .combinedClickable(
                    role = Role.Button,
                    onClickLabel = "open the verse",
                    onClick = onOpen,
                    onLongClick = if (canPlayFrom) ({ menu = true }) else null,
                )
                .clearAndSetSemantics {
                    contentDescription = spoken
                    // Only the current verse is selected, as iOS adds the trait only there; a "selected = false" on
                    // every other row would read "Not selected" (breaker steps 7-9, 5).
                    if (isCurrent) selected = true
                    if (canPlayFrom) customActions = listOf(CustomAccessibilityAction("Play from This Verse") { onPlayFrom(); true })
                }
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val color = if (isCurrent) theme.primaryTextColor else bar
                Text("Verse ${verse.verse}", fontSize = (fontSize - 2).sp, fontWeight = FontWeight.SemiBold, color = color)
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = color, modifier = Modifier.size(maxOf(fontSize - 2f, 14f).dp))
            }
            Text(
                withLitWord(verse.slok, litWord, lineWordCounts, theme),
                // Devanagari keeps its natural line height, which already exceeds iOS's natural height plus 6.
                fontSize = (fontSize + 2).sp, color = theme.primaryTextColor,
            )
            if (showTransliteration) {
                Text(
                    withLitWord(verse.transliteration, litWord, lineWordCounts, theme),
                    fontSize = (fontSize - 2).sp, lineHeight = ((fontSize - 2) * 1.2f + 4).sp,
                    fontStyle = FontStyle.Italic, color = theme.secondaryTextColor,
                )
            }
            if (shown != null) {
                Text(shown.text, fontSize = fontSize.sp, lineHeight = (fontSize * 1.2f + 4).sp, color = theme.primaryTextColor)
                if (caption != null) {
                    Text(caption, fontSize = maxOf(fontSize - 5f, 11f).sp, color = theme.secondaryTextColor)
                }
            }
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text("Play from This Verse") },
                leadingIcon = { Icon(Icons.Default.PlayArrow, null) },
                onClick = {
                    menu = false
                    onPlayFrom()
                },
            )
        }
    }
}

/**
 * The text with the word being recited drawn in the page's color on the bar's color, at least 4.5:1 in every theme
 * (scripts/check_theme_contrast.py). When this text's words don't line up with the timed words, it's shown plain and
 * the verse's highlight carries the place (PT 2.1.4).
 */
private fun withLitWord(text: String, litWord: ReadingLogic.WordPosition?, lineWordCounts: List<Int>, theme: AppTheme): AnnotatedString {
    val hit = litWord?.takeIf { it.line in lineWordCounts.indices }?.let {
        ReadingLogic.litRange(text, it.line, it.word, lineWordCounts[it.line], lineWordCounts.size)
    } ?: return AnnotatedString(text)
    val (row, range) = hit
    return buildAnnotatedString {
        text.split("\n").forEachIndexed { i, line ->
            if (i > 0) append("\n")
            if (i != row) {
                append(line)
            } else {
                append(line.substring(0, range.first))
                withStyle(SpanStyle(color = theme.backgroundColor, background = theme.highlightBarColor)) {
                    append(line.substring(range.first, range.last + 1))
                }
                append(line.substring(range.last + 1))
            }
        }
    }
}
