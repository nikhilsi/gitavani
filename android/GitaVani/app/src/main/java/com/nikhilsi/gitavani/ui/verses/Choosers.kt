package com.nikhilsi.gitavani.ui.verses

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nikhilsi.gitavani.theme.AppTheme

/**
 * The translation's and the commentary's language switch (PT 1.4). Buttons of equal width side by side when every
 * name fits whole in its share, else one per row, as iOS's EqualWidthRow does: at large font sizes "Sanskrit" would
 * otherwise break or be cut. Each button is at least 48 dp tall and tells TalkBack whether it is selected.
 */
@Composable
fun LanguageSwitch(labels: List<String>, selected: Int, theme: AppTheme, onSelect: (Int) -> Unit) {
    val measurer = rememberTextMeasurer()
    // The widest the names are drawn: semibold, in the theme's style with its letter spacing.
    val boldStyle = LocalTextStyle.current.merge(TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold))
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(theme.cardBackgroundColor)
    ) {
        val padding = with(LocalDensity.current) { 32.dp.roundToPx() }
        val widest = labels.maxOf { measurer.measure(it, boldStyle, maxLines = 1, softWrap = false).size.width } + padding
        val sideBySide = widest * labels.size <= constraints.maxWidth
        val button: @Composable (Int, Modifier) -> Unit = { index, modifier ->
            val isSelected = index == selected
            Box(
                modifier
                    .heightIn(min = 48.dp)
                    .background(if (isSelected) theme.accentColor else Color.Transparent)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(index) }),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    labels[index],
                    fontSize = 15.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSelected) theme.textOnAccentColor else theme.secondaryTextColor,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
        if (sideBySide) {
            Row(Modifier.fillMaxWidth()) { labels.indices.forEach { button(it, Modifier.weight(1f)) } }
        } else {
            Column(Modifier.fillMaxWidth()) { labels.indices.forEach { button(it, Modifier.fillMaxWidth()) } }
        }
    }
}

/**
 * The author chips (PT 1.4): a sideways scroll of names, the chosen one filled with the accent. The chip looks as on
 * iOS; its touch target is 48 dp tall.
 */
@Composable
fun AuthorChips(authors: List<String>, selected: String, theme: AppTheme, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        authors.forEach { author ->
            val isSelected = author == selected
            Box(
                Modifier
                    .heightIn(min = 48.dp)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(author) }),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = author,
                    fontSize = 12.sp,
                    color = if (isSelected) theme.textOnAccentColor else theme.secondaryTextColor,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isSelected) theme.accentColor else theme.cardBackgroundColor)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}
