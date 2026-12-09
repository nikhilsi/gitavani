package com.nikhilsi.gitavani.logic

import com.nikhilsi.gitavani.logic.ReadingLogic.Caption
import java.io.File
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The same cases as ios/ReadingLogicTests (docs/android-1.2-spec.md 8), against the repo's data/ files, so the
 * two apps' reading rules can't drift apart. Gradle runs unit tests from the app module, three folders below the
 * repo's root.
 */
class ReadingLogicTest {

    @Serializable data class TEntry(val author: String, val language: String, val text: String)
    @Serializable data class TVerse(
        val id: String, val chapter: Int, val verse: Int,
        val slok: String, val transliteration: String, val translations: List<TEntry>,
    )
    @Serializable data class TData(val verses: List<TVerse>)
    @Serializable data class TLine(val deva: String, val audio: List<Double>? = null)
    @Serializable data class TChantVerse(val lines: List<TLine>)
    @Serializable data class TChant(val verses: Map<String, TChantVerse>)
    @Serializable data class TWordTimes(val verses: Map<String, List<List<Double>?>>)

    companion object {
        private val json = Json { ignoreUnknownKeys = true }
        private val root = File("../../..").canonicalFile
        private fun data(name: String) = File(root, "data/$name").readText()

        val verses: List<TVerse> by lazy { json.decodeFromString<TData>(data("gita_data.json")).verses }
        val byId: Map<String, TVerse> by lazy { verses.associateBy { it.id } }
        val chant: TChant by lazy { json.decodeFromString<TChant>(data("chant_data.json")) }
        val wordTimes: TWordTimes by lazy { json.decodeFromString<TWordTimes>(data("word_times.json")) }

        fun entries(v: TVerse) = v.translations.map { ReadingLogic.Entry(it.author, it.language, it.text) }

        fun shown(id: String, language: String, preferred: String = ""): ReadingLogic.Shown? {
            val v = byId.getValue(id)
            return ReadingLogic.shown(entries(v), v.chapter, v.verse, language, preferred)
        }

        /** Letters and vowel signs only, so a danda or quote stuck to a word doesn't count. */
        fun letters(s: String): String = buildString {
            s.codePoints().forEach { cp ->
                val type = Character.getType(cp)
                if (Character.isAlphabetic(cp) || type == Character.NON_SPACING_MARK.toInt() ||
                    type == Character.COMBINING_SPACING_MARK.toInt()
                ) appendCodePoint(cp)
            }
        }
    }

    // Translators

    @Test fun dataLoaded() = assertEquals(701, verses.size)

    @Test fun offeredTranslatorsAreAllInTheData() {
        val authors = verses.flatMap { it.translations }.groupBy({ it.language }, { it.author }).mapValues { it.value.toSet() }
        assertTrue(authors.getValue("english").containsAll(ReadingLogic.englishTranslators))
        assertTrue(authors.getValue("hindi").containsAll(ReadingLogic.hindiTranslators))
        assertEquals(ReadingLogic.englishTranslators.sorted(), ReadingLogic.englishTranslators)
        assertEquals(ReadingLogic.hindiTranslators.sorted(), ReadingLogic.hindiTranslators)
        for (name in listOf("Sri Shankaracharya", "Sri Ramanuja", "Sri Abhinav Gupta")) {
            assertFalse(name in ReadingLogic.englishTranslators)
            assertFalse(name in ReadingLogic.hindiTranslators)
        }
    }

    @Test fun emptyKeyEnglishIsPrabhupada() {
        val s = shown("BG2.47", "english")!!
        assertEquals(ReadingLogic.DEFAULT_ENGLISH, s.author)
        assertEquals(Caption.InHeader, s.caption)
        assertTrue(s.text.startsWith("You have a right to perform your prescribed duty"))
    }

    @Test fun emptyKeyHindiIsTejomayananda() {
        val s = shown("BG2.47", "hindi")!!
        assertEquals("Swami Tejomayananda", s.author)
        assertEquals(Caption.InHeader, s.caption)
        assertTrue(s.text, s.text.startsWith("कर्म करने मात्र में"))
    }

    @Test fun verseWithoutPrabhupadaNamesItsTranslator() {
        val s = shown("BG1.47", "english")!!
        assertEquals("Dr. S. Sankaranarayan", s.author)
        assertEquals(Caption.Translator("Dr. S. Sankaranarayan"), s.caption)
    }

    @Test fun versesWithoutHindiShowEnglish() {
        for (id in listOf("BG12.3", "BG12.18")) {
            val s = shown(id, "hindi")!!
            assertEquals(id, ReadingLogic.DEFAULT_ENGLISH, s.author)
            assertEquals(id, Caption.English(ReadingLogic.DEFAULT_ENGLISH), s.caption)
        }
    }

    @Test fun savedKeyOutsideTheEightReadsAsDefault() {
        assertEquals(ReadingLogic.DEFAULT_ENGLISH, ReadingLogic.translator("english", "Sri Ramanuja"))
        assertEquals(ReadingLogic.DEFAULT_HINDI, ReadingLogic.translator("hindi", "Sri Shankaracharya"))
        assertEquals(ReadingLogic.DEFAULT_ENGLISH, shown("BG2.47", "english", "Sri Ramanuja")!!.author)
    }

    @Test fun savedKeyInsideTheEightIsUsed() {
        val s = shown("BG2.47", "english", "Swami Sivananda")!!
        assertEquals("Swami Sivananda", s.author)
        assertEquals(Caption.InHeader, s.caption)
        assertTrue(s.text, s.text.startsWith("Thy right is to work only"))
        assertEquals("Swami Ramsukhdas", shown("BG2.47", "hindi", "Swami Ramsukhdas")!!.author)
    }

    @Test fun everyVerseShowsSomethingInBothLanguagesWithAnOfferedTranslator() {
        val offered = ReadingLogic.englishTranslators + ReadingLogic.hindiTranslators
        for (v in verses) for (lang in listOf("english", "hindi")) {
            for (preferred in listOf("") + ReadingLogic.translators(lang)) {
                val s = ReadingLogic.shown(entries(v), v.chapter, v.verse, lang, preferred)
                assertNotNull("${v.id} $lang $preferred", s)
                s!!
                assertTrue("${v.id} shows ${s.author}", s.author in offered)
                assertTrue("${v.id} ${s.author}", s.text.isNotEmpty())
                if (s.author == ReadingLogic.translator(lang, preferred)) {
                    assertEquals(v.id, Caption.InHeader, s.caption)
                } else {
                    assertNotEquals("${v.id} shows ${s.author} without naming it", Caption.InHeader, s.caption)
                }
            }
        }
    }

    @Test fun onlyTheKnownVersesFallBackForTheDefaults() {
        val english = verses.filter { shown(it.id, "english")!!.caption != Caption.InHeader }.map { it.id }
        val hindi = verses.filter { shown(it.id, "hindi")!!.caption != Caption.InHeader }.map { it.id }
        assertEquals(listOf("BG1.47"), english)
        assertEquals(listOf("BG12.3", "BG12.18", "BG18.45"), hindi)
    }

    @Test fun verseScreenDefaults() {
        val hindi = listOf("Sri Shankaracharya", "Swami Ramsukhdas", "Swami Tejomayananda")
        assertEquals("Swami Tejomayananda", ReadingLogic.verseScreenAuthor(hindi, "hindi", ""))
        assertEquals("Sri Shankaracharya", ReadingLogic.verseScreenAuthor(hindi, "hindi", "Sri Shankaracharya"))
        val english = byId.getValue("BG1.47").translations.filter { it.language == "english" }.map { it.author }
        assertEquals("Dr. S. Sankaranarayan", ReadingLogic.verseScreenAuthor(english, "english", ""))
        assertEquals("", ReadingLogic.verseScreenAuthor(emptyList(), "english", ""))
    }

    // Leading verse numbers

    @Test fun stripOwnNumberForms() {
        assertEquals("Thy right", ReadingLogic.stripOwnNumber("2.47 Thy right", 2, 47))
        assertEquals("Let your claim", ReadingLogic.stripOwnNumber("2.47. Let your claim", 2, 47))
        assertEquals("कर्म", ReadingLogic.stripOwnNumber("।।2.47।। कर्म", 2, 47))
        assertEquals("धृतराष्ट्र", ReadingLogic.stripOwnNumber("।।1.1।।धृतराष्ट्र", 1, 1))
        assertEquals("मेरेमें", ReadingLogic.stripOwnNumber("।।10.9।।। मेरेमें", 10, 9))
        assertEquals("जो-जो", ReadingLogic.stripOwnNumber("।।7.21।। जो-जो", 7, 21))
        assertEquals("The divine", ReadingLogic.stripOwnNumber("16.5  The divine", 16, 5))
    }

    @Test fun groupsAndOtherVersesStay() {
        val keep = listOf(
            Triple("1.23. - 1.24. Sanjaya said", 1, 23),
            Triple("1.23. - 1.24. Sanjaya said", 1, 24),
            Triple("2.42-2.43 O son of Prtha", 2, 42),
            Triple("2.42-2.43 O son of Prtha", 2, 43),
            Triple("1.24  1.25 Sanjay said", 1, 24),
            Triple("1.24  1.25 Sanjay said", 1, 25),
            Triple("।।1.4 -- 1.6।। यहाँ", 1, 4),
            Triple("।।1.28 1.29।।अर्जुन", 1, 28),
            Triple("2.47 Thy right", 2, 4),
            Triple("।।2.47।। कर्म", 2, 4),
            Triple("You have a right", 2, 47),
        )
        for ((text, c, v) in keep) assertEquals("$c.$v: $text", text, ReadingLogic.stripOwnNumber(text, c, v))
    }

    /** After stripping, a text that still opens with its own number must be a group ("1.23. - 1.24."). */
    @Test fun noShownTextStartsWithItsOwnNumberAlone() {
        val offered = ReadingLogic.englishTranslators + ReadingLogic.hindiTranslators
        val reference = Regex("^\\p{Nd}+\\.\\p{Nd}+")
        var groups = 0
        for (v in verses) for (t in v.translations.filter { it.author in offered }) {
            val s = ReadingLogic.stripOwnNumber(t.text, v.chapter, v.verse)
            val own = "${v.chapter}.${v.verse}"
            assertFalse("${v.id} ${t.author}: ${s.take(30)}", s.startsWith("।।$own।।"))
            if (s.startsWith("$own ") || s.startsWith("$own. ")) {
                val after = s.substring(own.length).dropWhile { it == '.' || it.isWhitespace() }
                assertTrue("${v.id} ${t.author}: ${s.take(30)}", after.startsWith("-") || reference.containsMatchIn(after))
                groups++
            }
            assertFalse("${v.id} ${t.author} starts with a space", s.firstOrNull()?.isWhitespace() ?: false)
        }
        assertTrue(groups > 0)
    }

    /** Shri Purohit Swami's 11.27 and 15.13 read "1<tab>see": the source's "I see". */
    @Test fun aLoneDigitIsNotAGroup() =
        assertEquals("1\tsee them all", ReadingLogic.stripOwnNumber("11.27 1\tsee them all", 11, 27))

    @Test fun ramsukhdasBylineGoes() = assertEquals(
        "श्रीभगवान्",
        ReadingLogic.stripOwnNumber("Hindi Translation By Swami Ramsukhdas।।18.2।।श्रीभगवान्", 18, 2),
    )

    /** Kotlin only: Swift's Int() reads ASCII digits only, so a Devanagari "२.४७" is not a verse reference. */
    @Test fun devanagariDigitsAreNotAReference() {
        assertNull(ReadingLogic.leadingReferences("२.४७ कर्म"))
        assertTrue(ReadingLogic.isUsable("२.४७ कर्म", 18, 45))
        assertEquals("२.४७ कर्म", ReadingLogic.stripOwnNumber("२.४७ कर्म", 2, 47))
    }

    // Unusable entries

    @Test fun placeholdersAreSkipped() {
        for (id in listOf("BG5.29", "BG10.30", "BG13.1")) {
            val s = shown(id, "english", "Dr. S. Sankaranarayan")!!
            assertNotEquals(id, "Dr. S. Sankaranarayan", s.author)
            assertEquals(id, Caption.Translator(s.author), s.caption)
            assertFalse(id, s.text.lowercase().contains("no such translation"))
        }
        assertNotEquals("Swami Adidevananda", shown("BG13.1", "english", "Swami Adidevananda")!!.author)
    }

    @Test fun textNumberedForAnotherVerseIsSkipped() {
        assertEquals(ReadingLogic.DEFAULT_ENGLISH, shown("BG18.45", "english")!!.author)
        assertEquals(Caption.English(ReadingLogic.DEFAULT_ENGLISH), shown("BG18.45", "hindi")!!.caption)
        assertEquals(ReadingLogic.DEFAULT_ENGLISH, shown("BG18.45", "english", "Swami Sivananda")!!.author)
        assertFalse(ReadingLogic.isUsable("5.10 He who does actions", 18, 45))
        assertTrue(ReadingLogic.isUsable("1.23. - 1.24. Sanjaya said", 1, 24))
        assertTrue(ReadingLogic.isUsable("।।1.4 -- 1.6।। यहाँ", 1, 5))
        assertFalse(ReadingLogic.isUsable("।।1.4 -- 1.6।। यहाँ", 1, 7))
        assertTrue(ReadingLogic.isUsable("You have a right", 2, 47))
    }

    @Test fun everyShownTextBelongsToItsVerse() {
        for (v in verses) for (lang in listOf("english", "hindi")) for (preferred in ReadingLogic.translators(lang)) {
            val s = ReadingLogic.shown(entries(v), v.chapter, v.verse, lang, preferred)!!
            assertTrue("${v.id} ${s.author}", ReadingLogic.isUsable(s.text, v.chapter, v.verse))
        }
    }

    // Word follow (#688)

    @Test fun litWord() {
        val starts = listOf(0.2, 6.8, 14.0)
        val ends = listOf(6.4, 13.6, 20.0)
        val words: List<List<Double>?> = listOf(listOf(0.2, 2.8, 3.3, 4.6), null, listOf(15.0, 17.0))
        fun lit(t: Double) = ReadingLogic.litWord(t, starts, ends, words)
        assertNull(lit(0.1))
        assertEquals(ReadingLogic.WordPosition(0, 0), lit(0.2))
        assertEquals(ReadingLogic.WordPosition(0, 1), lit(3.0))
        assertEquals(ReadingLogic.WordPosition(0, 3), lit(6.0))
        assertEquals(ReadingLogic.WordPosition(0, 3), lit(6.5))   // the pause after the line, within the grace
        assertNull(lit(7.0))                                       // a line that lights whole
        assertNull(lit(14.5))                                      // the line has begun, its first word hasn't
        assertEquals(ReadingLogic.WordPosition(2, 1), lit(17.5))
        assertNull(lit(30.0))                                      // the chapter's closing words after the last line
    }

    /** Every verse's word lines in the Sanskrit match chant_data.json's lines, so line numbers agree. */
    @Test fun wordLinesMatchChantData() {
        assertEquals(701, wordTimes.verses.size)
        for ((id, verse) in chant.verses) {
            assertEquals(id, verse.lines.size, ReadingLogic.wordLineIndices(byId.getValue(id).slok).size)
            assertEquals(id, verse.lines.size, wordTimes.verses[id]?.size)
        }
    }

    /** Every timed word can be lit in the Sanskrit; report how many can in the Roman letters. */
    @Test fun everyTimedWordLightsInTheSanskrit() {
        var sanskrit = 0
        var roman = 0
        var total = 0
        for ((id, rows) in wordTimes.verses) {
            val lines = chant.verses.getValue(id).lines
            val v = byId.getValue(id)
            rows.forEachIndexed { l, row ->
                if (row == null) return@forEachIndexed
                // The app's own count (ReadingLogic.wordCount), as Swift counts: empty pieces dropped.
                val parts = lines[l].deva.split(" ").filter { it.isNotEmpty() }
                val count = ReadingLogic.wordCount(lines[l].deva)
                assertEquals("$id line $l", parts.size, count)
                assertEquals("$id line $l", count, row.size)
                assertEquals("$id line $l out of order", row.sorted(), row)
                lines[l].audio?.let { span ->
                    assertTrue("$id line $l starts before its line", row.first() >= span[0])
                    assertTrue("$id line $l ends after its line", row.last() <= span[1])
                }
                for (w in row.indices) {
                    total++
                    ReadingLogic.litRange(v.slok, l, w, count, lines.size)?.let { (displayLine, range) ->
                        sanskrit++
                        val display = v.slok.split("\n")[displayLine]
                        assertEquals("$id line $l word $w", letters(parts[w]), letters(display.substring(range)))
                    }
                    if (ReadingLogic.litRange(v.transliteration, l, w, count, lines.size) != null) roman++
                }
            }
        }
        println("lit words: Sanskrit $sanskrit of $total, Roman $roman of $total")
        // iOS's figures (docs/reading-view-spec.md 5.9): every timed word in the Sanskrit, 5,580 in the Roman letters.
        assertEquals(6304, total)
        assertEquals(total, sanskrit)
        assertEquals(5580, roman)
    }

    // Search

    @Test fun search() {
        assertFalse(ReadingLogic.isSearching(" k "))
        assertTrue(ReadingLogic.isSearching("ka"))
        assertTrue(ReadingLogic.matches(" DUTY ", listOf("You have a right to perform your prescribed duty")))
        assertFalse(ReadingLogic.matches("wisdom", listOf("You have a right to perform your prescribed duty")))
        assertTrue(ReadingLogic.matches("कर्म", listOf("कर्मण्येवाधिकारस्ते")))
    }

    // Continue Reading

    @Test fun screen() {
        assertEquals(ReadingLogic.Screen.VERSE, ReadingLogic.screen(null))
        assertEquals(ReadingLogic.Screen.VERSE, ReadingLogic.screen(""))
        assertEquals(ReadingLogic.Screen.CHAPTER, ReadingLogic.screen("chapter"))
        assertEquals(ReadingLogic.Screen.VERSE, ReadingLogic.screen("verse"))
    }

    // Player

    @Test fun speeds() {
        assertEquals(listOf(0.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f), ReadingLogic.speeds)
        assertEquals(1f, ReadingLogic.savedSpeed(0f))
        assertEquals(1f, ReadingLogic.savedSpeed(3f))
        assertEquals(0.75f, ReadingLogic.savedSpeed(0.75f))
        assertEquals(listOf("0.25x", "0.5x", "0.75x", "1x", "1.25x", "1.5x", "2x"), ReadingLogic.speeds.map(ReadingLogic::speedLabel))
        assertEquals("1 times", ReadingLogic.speedSpoken(1f))
        assertEquals("0.5 times", ReadingLogic.speedSpoken(0.5f))
    }

    @Test fun wherePlayStartsAndSteps() {
        val ids = listOf("BG12.1", "BG12.2", "BG12.3")
        assertEquals(0, ReadingLogic.startIndex(null, ids))
        assertEquals(0, ReadingLogic.startIndex("header", ids))
        assertEquals(2, ReadingLogic.startIndex("BG12.3", ids))
        assertEquals(1, ReadingLogic.previousIndex(2, 1.0))
        assertEquals(2, ReadingLogic.previousIndex(2, 2.5))
        assertEquals(0, ReadingLogic.previousIndex(0, 0.5))
        assertEquals(2, ReadingLogic.nextIndex(1, 3))
        assertNull(ReadingLogic.nextIndex(2, 3))
    }

    @Test fun cutCountsWhatAReaderSees() {
        assertNull(ReadingLogic.cut("a".repeat(1500)))
        assertEquals("a".repeat(1500) + "...", ReadingLogic.cut("a".repeat(1501)))
        // An accent written as its own code point belongs to its letter: 1,501 letters are 3,002 chars.
        val accented = "e\u0301"
        assertNull(ReadingLogic.cut(accented.repeat(1500)))
        assertEquals(accented.repeat(1500) + "...", ReadingLogic.cut(accented.repeat(1501)))
        assertNull(ReadingLogic.cut(""))
    }
}
