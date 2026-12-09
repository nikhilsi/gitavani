package com.nikhilsi.gitavani.logic

import java.math.BigDecimal
import java.text.BreakIterator

/**
 * The reading view's rules, ported from iOS's Services/ReadingLogic.swift (docs/android-1.2-spec.md 8) so both
 * apps give the same answers. Plain values in and out; app/src/test/.../ReadingLogicTest.kt holds the same
 * cases as ios/ReadingLogicTests, run against the repo's data/ files.
 *
 * Where Swift and Kotlin read text differently, the helpers at the bottom follow Swift: only ASCII digits make a
 * number, the non-breaking space counts as a space, and "whitespace" for trimming means spaces and tabs.
 */
object ReadingLogic {

    // Translators (reading-view spec 4.2)

    /** One translation of a verse: its author, language ("english" or "hindi") and text. */
    data class Entry(val author: String, val language: String, val text: String)

    /** What a verse shows, and how its author is named when it isn't the translator in the header. */
    data class Shown(val author: String, val text: String, val caption: Caption)

    sealed interface Caption {
        /** The header's translator: nothing to add. */
        data object InHeader : Caption
        /** The verse lacks the chosen translator: "Translation: <author>". */
        data class Translator(val author: String) : Caption
        /** The verse has nothing in the chosen language: "English: <author>". */
        data class English(val author: String) : Caption
    }

    const val DEFAULT_ENGLISH = "A.C. Bhaktivedanta Swami Prabhupada"
    const val DEFAULT_HINDI = "Swami Tejomayananda"

    /**
     * The translators the reading view offers, alphabetical. Sri Shankaracharya, Sri Ramanuja and Sri Abhinav
     * Gupta carry commentary-length text and stay on the verse screen only.
     */
    val englishTranslators = listOf(
        "A.C. Bhaktivedanta Swami Prabhupada", "Dr. S. Sankaranarayan", "Shri Purohit Swami",
        "Swami Adidevananda", "Swami Gambirananda", "Swami Sivananda",
    )
    val hindiTranslators = listOf("Swami Ramsukhdas", "Swami Tejomayananda")

    fun normalized(language: String): String = if (language == "hindi") "hindi" else "english"

    fun translators(language: String): List<String> =
        if (normalized(language) == "hindi") hindiTranslators else englishTranslators

    /** The translator in the header: the saved one when it's offered here, else the default. */
    fun translator(language: String, preferred: String): String {
        val lang = normalized(language)
        if (preferred in translators(lang)) return preferred
        return if (lang == "hindi") DEFAULT_HINDI else DEFAULT_ENGLISH
    }

    /** The translation a verse shows in the reading view, or null when it has none. */
    fun shown(entries: List<Entry>, chapter: Int, verse: Int, language: String, preferred: String): Shown? {
        val lang = normalized(language)
        val wanted = translator(lang, preferred)
        pick(entries, chapter, verse, lang, wanted)?.let { pick ->
            val caption = if (pick.author == wanted) Caption.InHeader else Caption.Translator(pick.author)
            return Shown(pick.author, stripOwnNumber(pick.text, chapter, verse), caption)
        }
        if (lang != "hindi") return null
        val pick = pick(entries, chapter, verse, "english", DEFAULT_ENGLISH) ?: return null
        return Shown(pick.author, stripOwnNumber(pick.text, chapter, verse), Caption.English(pick.author))
    }

    /** The wanted translator if the verse has it, else the first offered one it has, alphabetically. */
    private fun pick(entries: List<Entry>, chapter: Int, verse: Int, language: String, wanted: String): Entry? {
        val offered = translators(language)
        val mine = entries.filter { it.language == language && it.author in offered && isUsable(it.text, chapter, verse) }
        return mine.firstOrNull { it.author == wanted } ?: mine.minByOrNull { it.author }
    }

    /**
     * False for the source's placeholders ("There is no such translation for this sloka.", BG5.29, 10.30 and
     * 13.1) and for text numbered for another verse (BG18.45 carries 5.10's text for seven translators).
     */
    fun isUsable(text: String, chapter: Int, verse: Int): Boolean {
        if (text.lowercase().contains("no such translation")) return false
        val (first, last) = leadingReferences(text) ?: return true
        if (first == last) return first == chapter to verse
        return first.first == chapter && last.first == chapter && first.second <= verse && verse <= last.second
    }

    /**
     * The verse number or range a text opens with: "2.47", "।।2.47।।", "1.23. - 1.24.", "2.42-2.43",
     * "1.24  1.25", "।।1.4 -- 1.6।।". Null when it opens with none.
     */
    fun leadingReferences(text: String): Pair<Pair<Int, Int>, Pair<Int, Int>>? {
        var i = 0
        while (i < text.length && (text[i] == '।' || isSpace(text[i]))) i++
        val (first, afterFirst) = reference(text, i) ?: return null
        var j = afterFirst
        while (j < text.length && (text[j] == '.' || isSpace(text[j]) || text[j] == '-' || text[j] == '–')) j++
        val second = reference(text, j)
        return first to (second?.first ?: first)
    }

    /** Reads "<chapter>.<verse>" at [start]: the pair and the index after it. */
    private fun reference(text: String, start: Int): Pair<Pair<Int, Int>, Int>? {
        var i = start
        while (i < text.length && isNumber(text[i])) i++
        if (i == start || i >= text.length || text[i] != '.') return null
        val chapter = asciiInt(text.substring(start, i)) ?: return null
        val verseStart = i + 1
        var j = verseStart
        while (j < text.length && isNumber(text[j])) j++
        if (j == verseStart) return null
        val verse = asciiInt(text.substring(verseStart, j)) ?: return null
        return (chapter to verse) to j
    }

    /**
     * The verse screen's first translator (spec 4.2): the saved one if the verse has it, else the default if it
     * has that, else the first alphabetically.
     */
    fun verseScreenAuthor(available: List<String>, language: String, preferred: String): String {
        if (preferred.isNotEmpty() && preferred in available) return preferred
        val fallback = if (normalized(language) == "hindi") DEFAULT_HINDI else DEFAULT_ENGLISH
        if (fallback in available) return fallback
        return available.sorted().firstOrNull() ?: ""
    }

    /**
     * Removes a leading verse number when it is this verse's own: "2.47 ", "2.47. ", "।।2.47।।". A group such as
     * "1.23. - 1.24.", "2.42-2.43" or "।।1.4 -- 1.6।।" stays: it tells the reader one text covers several verses.
     */
    fun stripOwnNumber(text: String, chapter: Int, verse: Int): String {
        val own = "$chapter.$verse"
        // Swami Ramsukhdas's BG18.2 opens with a byline before its number.
        val byline = "Hindi Translation By Swami Ramsukhdas"
        if (text.startsWith(byline)) {
            return stripOwnNumber(text.substring(byline.length).dropWhile(::isSpace), chapter, verse)
        }
        if (text.startsWith("।।")) {
            val inner = text.substring(2).dropWhile(::isSpace)
            if (!inner.startsWith(own)) return text
            val rest = inner.substring(own.length).dropWhile(::isSpace)
            if (rest.firstOrNull() != '।') return text           // a range or something else inside
            return rest.dropWhile { it == '।' }.dropWhile(::isSpace)
        }
        if (!text.startsWith(own)) return text
        var rest = text.substring(own.length)
        if (rest.firstOrNull()?.let(::isNumber) == true) return text   // "2.4" against "2.47"
        if (rest.firstOrNull() == '.') rest = rest.substring(1)
        if (rest.firstOrNull()?.let(::isSpace) != true) return text
        val body = rest.dropWhile(::isSpace)
        if (body.firstOrNull() == '-' || body.firstOrNull() == '–' || startsWithReference(body)) return text   // a group
        return body
    }

    /** True when the text opens with a verse reference such as "1.25". */
    private fun startsWithReference(text: String): Boolean {
        var i = 0
        while (i < text.length && isNumber(text[i])) i++
        if (i == 0 || i >= text.length || text[i] != '.') return false
        return text.getOrNull(i + 1)?.let(::isNumber) == true
    }

    // Word follow (#688)

    /** The word being recited: its line (as in chant_data.json) and its place in that line. */
    data class WordPosition(val line: Int, val word: Int)

    /**
     * How long a line's last word stays lit after the line's end, so the pause before the next line doesn't
     * flicker. Past it nothing is lit: the chapter's closing words after its last verse run 22 to 39 seconds.
     */
    const val LINE_END_GRACE = 0.75

    /**
     * The word lit at [time] seconds into a verse's recording. [lineStarts] and [lineEnds] are the lines' spans;
     * [words] holds each line's word starts, or null for a line that lights whole. Before a line's first word,
     * after its end, or inside a line without word times, nothing is lit.
     */
    fun litWord(time: Double, lineStarts: List<Double>, lineEnds: List<Double>, words: List<List<Double>?>): WordPosition? {
        val line = lineStarts.indexOfLast { it <= time }
        if (line < 0 || line >= words.size || line >= lineEnds.size) return null
        if (time > lineEnds[line] + LINE_END_GRACE) return null
        val starts = words[line] ?: return null
        val word = starts.indexOfLast { it <= time }
        if (word < 0) return null
        return WordPosition(line, word)
    }

    /** The verse text's lines that hold words, in order: the lines chant_data.json numbers. */
    fun wordLineIndices(text: String): List<Int> {
        val lines = text.split("\n")
        return lines.indices.filter { wordTokens(lines[it]).isNotEmpty() }
    }

    /**
     * The words of one displayed line, as ranges in it: tokens with at least one letter, so "|", "||२-४७||", "."
     * and "||2-47||" don't count, and neither does an alternate reading in parentheses ("(or वियुक्तैस्तु)").
     */
    fun wordTokens(line: String): List<IntRange> {
        val out = mutableListOf<IntRange>()
        var inParentheses = false
        var i = 0
        while (i < line.length) {
            while (i < line.length && isSpace(line[i])) i++
            val start = i
            while (i < line.length && !isSpace(line[i])) i++
            if (start >= i) continue
            val token = line.substring(start, i)
            if (token.startsWith("(")) inParentheses = true
            if (inParentheses) {
                if (token.contains(")")) inParentheses = false
                continue
            }
            if (token.any { it.isLetter() } && !token.startsWith("||")) out.add(start until i)
        }
        return out
    }

    /**
     * Where to light word [word] of a line in the displayed text (the Sanskrit or the Roman letters): the display
     * line's index and the word's range in it. Null when this text's words don't line up with the line's words one
     * for one, so the verse lights whole there.
     */
    fun litRange(text: String, line: Int, word: Int, wordCount: Int, lineCount: Int): Pair<Int, IntRange>? {
        val rows = wordLineIndices(text)
        if (rows.size != lineCount || line !in rows.indices) return null
        val display = text.split("\n")[rows[line]]
        val tokens = wordTokens(display)
        if (tokens.size != wordCount || word !in tokens.indices) return null
        return rows[line] to tokens[word]
    }

    // Search in a chapter (spec 4.5)

    fun isSearching(query: String): Boolean = trimSpaces(query).length >= 2

    /** True when the query is in any of the texts the reader can see. */
    fun matches(query: String, shownTexts: List<String>): Boolean {
        val q = trimSpaces(query).lowercase()
        if (q.isEmpty()) return true
        return shownTexts.any { it.lowercase().contains(q) }
    }

    // Continue Reading (spec 4.6, 6)

    enum class Screen { CHAPTER, VERSE }

    /** Installs from before 1.2 saved no screen. They opened the verse screen, so that's what they get. */
    fun screen(saved: String?): Screen = if (saved == "chapter") Screen.CHAPTER else Screen.VERSE

    // Player (spec 5.2, 5.5)

    val speeds = listOf(0.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)

    /** A saved speed that isn't offered (or none, which reads as 0) plays at 1x. */
    fun savedSpeed(value: Float): Float = if (value in speeds) value else 1f

    /** "0.25x", "1x", "1.5x". */
    fun speedLabel(speed: Float): String = "${plain(speed)}x"

    /** For TalkBack, which reads "1x" as "one x": "1 times". */
    fun speedSpoken(speed: Float): String = "${plain(speed)} times"

    /** Where Play starts when nothing is loaded: the verse at the top of the screen, else verse 1. */
    fun startIndex(top: String?, verseIds: List<String>): Int =
        top?.let { verseIds.indexOf(it) }?.takeIf { it >= 0 } ?: 0

    /** Previous: back to the start of this verse once more than 2 seconds in, else the verse before. Verse 1 restarts itself. */
    fun previousIndex(current: Int, elapsed: Double): Int = if (elapsed > 2 || current == 0) current else current - 1

    /** Next, or null on the last verse. */
    fun nextIndex(current: Int, count: Int): Int? = if (current + 1 < count) current + 1 else null

    /** Words in a chanted line, as Swift's split(separator: " ") counts them: empty pieces dropped (PT 2.1.4). */
    fun wordCount(deva: String): Int = deva.split(" ").count { it.isNotEmpty() }

    /** The verse screen's commentary cut (PT 1.4). Favorites cut their snippet at 120 the same way (PT 1.6). */
    const val COMMENTARY_LIMIT = 1500

    /**
     * Text longer than [limit] characters, cut at [limit] with "...", or null when it isn't longer. Characters
     * are counted as a reader sees them (grapheme clusters), as Swift's String.count does: "é" written as e plus an
     * accent is one. On Android this follows the system's ICU, which can split some Devanagari conjuncts differently
     * from iOS, so the cut can land a few letters apart on Hindi and Sanskrit text.
     */
    fun cut(text: String, limit: Int = COMMENTARY_LIMIT): String? {
        val boundaries = BreakIterator.getCharacterInstance().apply { setText(text) }
        var end = boundaries.first()
        repeat(limit) {
            end = boundaries.next()
            if (end == BreakIterator.DONE) return null
        }
        return if (boundaries.next() == BreakIterator.DONE) null else text.substring(0, end) + "..."
    }

    // Swift's reading of text, for the rules above

    /** Swift's Character.isWhitespace: Unicode white space, including the non-breaking space. */
    private fun isSpace(c: Char): Boolean = c.isWhitespace()

    /** Swift's Character.isNumber: any Unicode number, such as ४ as well as 4. */
    private fun isNumber(c: Char): Boolean = when (Character.getType(c).toByte()) {
        Character.DECIMAL_DIGIT_NUMBER, Character.LETTER_NUMBER, Character.OTHER_NUMBER -> true
        else -> false
    }

    /** Swift's Int(String): ASCII digits only. Kotlin's toIntOrNull would also read "२" as 2. */
    private fun asciiInt(s: String): Int? = if (s.isNotEmpty() && s.all { it in '0'..'9' }) s.toIntOrNull() else null

    /** Swift's trimmingCharacters(in: .whitespaces): spaces and tabs, not line breaks. */
    private fun trimSpaces(s: String): String =
        s.trim { it == '\t' || Character.getType(it).toByte() == Character.SPACE_SEPARATOR }

    /** 0.25 → "0.25", 1 → "1": Swift's %g for these speeds. */
    private fun plain(speed: Float): String = BigDecimal(speed.toString()).stripTrailingZeros().toPlainString()
}
