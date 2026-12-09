package com.nikhilsi.gitavani.ui.verses

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nikhilsi.gitavani.logic.ReadingLogic
import com.nikhilsi.gitavani.model.Commentary
import com.nikhilsi.gitavani.model.Language
import com.nikhilsi.gitavani.state.AppSettings
import com.nikhilsi.gitavani.theme.AppTheme

private val Language.displayName: String
    get() = when (this) {
        Language.ENGLISH -> "English"
        Language.HINDI -> "Hindi"
        Language.SANSKRIT -> "Sanskrit"
    }

@Composable
private fun CommentaryHeading(theme: AppTheme) {
    Text(text = "Commentary", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = theme.primaryTextColor)
}

@Composable
private fun NoCommentary(theme: AppTheme) {
    Text(
        text = "No commentary available for this language.",
        fontSize = 15.sp,
        fontStyle = FontStyle.Italic,
        color = theme.secondaryTextColor
    )
}

/** Shown when a chapter's commentary file can't be loaded: the section's heading and its no-commentary line. */
@Composable
fun CommentaryUnavailable(theme: AppTheme, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CommentaryHeading(theme)
        NoCommentary(theme)
    }
}

/**
 * The verse screen's commentary (PT 1.4). Languages in the order Hindi, English, Sanskrit (the enum's order). It
 * starts on the saved commentary language if the verse has it, else Hindi when the app is in Hindi, else English, else
 * the first; and on the saved author for that language, else the first alphabetically. Choosing a language or an
 * author saves it. Text longer than 1,500 characters is cut, with Read more. The expansion resets on every verse
 * (spec 7.1.9), so the state uses plain remember: in the pager a saved state would come back with the verse.
 */
@Composable
fun CommentarySection(
    commentaries: List<Commentary>,
    theme: AppTheme,
    fontSize: Float,
    settings: AppSettings,
    modifier: Modifier = Modifier
) {
    if (commentaries.isEmpty()) return

    val availableLanguages = Language.entries.filter { lang -> commentaries.any { it.language == lang } }
    var selectedLanguage by remember {
        val saved = Language.entries.firstOrNull { it.name.lowercase() == settings.preferredCommentaryLanguage.value }
        mutableStateOf(
            when {
                saved != null && saved in availableLanguages -> saved
                settings.defaultLanguage.value == "hindi" && Language.HINDI in availableLanguages -> Language.HINDI
                Language.ENGLISH in availableLanguages -> Language.ENGLISH
                else -> availableLanguages.first()
            }
        )
    }
    val inLanguage = commentaries.filter { it.language == selectedLanguage }
    val authors = inLanguage.map { it.author }.distinct().sorted()
    var selectedAuthor by remember(selectedLanguage) {
        val preferred = when (selectedLanguage) {
            Language.HINDI -> settings.preferredHindiCommentaryAuthor.value
            Language.ENGLISH -> settings.preferredEnglishCommentaryAuthor.value
            Language.SANSKRIT -> settings.preferredSanskritCommentaryAuthor.value
        }
        mutableStateOf(if (preferred.isNotEmpty() && preferred in authors) preferred else authors.firstOrNull() ?: "")
    }
    // A new language or author starts collapsed.
    var isExpanded by remember(selectedLanguage, selectedAuthor) { mutableStateOf(false) }
    val current = inLanguage.firstOrNull { it.author == selectedAuthor } ?: inLanguage.firstOrNull()
    val cut = remember(current?.text) { current?.text?.let { ReadingLogic.commentaryCut(it) } }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CommentaryHeading(theme)

        if (availableLanguages.size > 1) {
            LanguageSwitch(availableLanguages.map { it.displayName }, availableLanguages.indexOf(selectedLanguage), theme) {
                selectedLanguage = availableLanguages[it]
                settings.setPreferredCommentaryLanguage(selectedLanguage.name.lowercase())
            }
        }

        if (authors.size > 1) {
            AuthorChips(authors, selectedAuthor, theme) { author ->
                selectedAuthor = author
                when (selectedLanguage) {
                    Language.HINDI -> settings.setPreferredHindiCommentaryAuthor(author)
                    Language.ENGLISH -> settings.setPreferredEnglishCommentaryAuthor(author)
                    Language.SANSKRIT -> settings.setPreferredSanskritCommentaryAuthor(author)
                }
            }
        }

        if (current != null) {
            Text(
                text = if (cut != null && !isExpanded) cut else current.text,
                fontSize = fontSize.sp,
                color = theme.primaryTextColor,
                lineHeight = (fontSize + 4).sp,
                modifier = Modifier.animateContentSize()
            )
            if (cut != null) {
                Box(
                    Modifier
                        .heightIn(min = 48.dp)
                        .clickable(role = Role.Button) { isExpanded = !isExpanded },
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(text = if (isExpanded) "Show less" else "Read more...", fontSize = 15.sp, color = theme.accentColor)
                }
            }
            Text(text = current.author, fontSize = 12.sp, color = theme.secondaryTextColor)
        } else {
            NoCommentary(theme)
        }
    }
}
