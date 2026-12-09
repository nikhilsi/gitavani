package com.nikhilsi.gitavani.ui.verses

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nikhilsi.gitavani.logic.ReadingLogic
import com.nikhilsi.gitavani.model.Language
import com.nikhilsi.gitavani.model.Translation
import com.nikhilsi.gitavani.state.AppSettings
import com.nikhilsi.gitavani.theme.AppTheme

/**
 * The verse screen's translation (PT 1.4). The English and Hindi switch is local to this verse and starts on the
 * default language; it doesn't change the setting. The translator starts by the verse-screen rule (PT 2.12): the
 * saved author if the verse has one, else Prabhupada or Tejomayananda, else the first alphabetically. The text is raw:
 * it keeps its leading verse number. Plain remember, not rememberSaveable: in the pager a saved state would come back
 * when the reader returns to the verse, and these reset on every verse (spec 7.1.9).
 */
@Composable
fun TranslationSection(
    translations: List<Translation>,
    theme: AppTheme,
    fontSize: Float,
    settings: AppSettings,
    modifier: Modifier = Modifier
) {
    val defaultLanguage by settings.defaultLanguage.collectAsState()
    var selectedLanguage by remember(defaultLanguage) {
        mutableStateOf(if (defaultLanguage == "hindi") Language.HINDI else Language.ENGLISH)
    }
    val inLanguage = translations.filter { it.language == selectedLanguage }
    val authors = inLanguage.map { it.author }.distinct().sorted()
    var selectedAuthor by remember(selectedLanguage) {
        val hindi = selectedLanguage == Language.HINDI
        val preferred = if (hindi) settings.preferredHindiAuthor.value else settings.preferredEnglishAuthor.value
        mutableStateOf(ReadingLogic.verseScreenAuthor(authors, if (hindi) "hindi" else "english", preferred))
    }
    val current = inLanguage.firstOrNull { it.author == selectedAuthor } ?: inLanguage.firstOrNull()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val languages = listOf(Language.ENGLISH, Language.HINDI)
        LanguageSwitch(listOf("English", "Hindi"), languages.indexOf(selectedLanguage), theme) {
            selectedLanguage = languages[it]
        }

        if (authors.size > 1) {
            AuthorChips(authors, selectedAuthor, theme) { author ->
                selectedAuthor = author
                if (selectedLanguage == Language.HINDI) settings.setPreferredHindiAuthor(author)
                else settings.setPreferredEnglishAuthor(author)
            }
        }

        // A language without a translation for this verse shows nothing, as on iOS.
        if (current != null) {
            Text(
                text = current.text,
                fontSize = fontSize.sp,
                color = theme.primaryTextColor,
                lineHeight = (fontSize * 1.2f + 4).sp
            )
            Text(text = current.author, fontSize = 12.sp, color = theme.secondaryTextColor)
        }
    }
}
