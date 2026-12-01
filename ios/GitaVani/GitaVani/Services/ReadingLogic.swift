import Foundation

/// The reading view's rules (docs/reading-view-spec.md 4.2, 4.5, 5.2, 5.5 and 6). Plain values in and out,
/// so ios/ReadingLogicTests checks them against the bundled data. The app's models are MainActor by
/// default. This file never touches them.
nonisolated enum ReadingLogic {

    // MARK: - Translators (spec 4.2, D9, D10)

    /// One translation of a verse: its author, language ("english" or "hindi") and text.
    struct Entry: Equatable {
        let author: String
        let language: String
        let text: String
    }

    /// What a verse shows, and how its author is named when it isn't the translator in the header.
    struct Shown: Equatable {
        enum Caption: Equatable {
            /// The header's translator: nothing to add.
            case inHeader
            /// The verse lacks the chosen translator: "Translation: <author>".
            case translator(String)
            /// The verse has nothing in the chosen language: "English: <author>".
            case english(String)
        }
        let author: String
        let text: String
        let caption: Caption
    }

    static let defaultEnglish = "A.C. Bhaktivedanta Swami Prabhupada"
    static let defaultHindi = "Swami Tejomayananda"

    /// The translators the reading view offers, alphabetical. Sri Shankaracharya, Sri Ramanuja and Sri
    /// Abhinav Gupta carry commentary-length text (up to 35,403 characters a verse) and stay on the verse
    /// screen only.
    static let englishTranslators = [
        "A.C. Bhaktivedanta Swami Prabhupada", "Dr. S. Sankaranarayan", "Shri Purohit Swami",
        "Swami Adidevananda", "Swami Gambirananda", "Swami Sivananda",
    ]
    static let hindiTranslators = ["Swami Ramsukhdas", "Swami Tejomayananda"]

    static func normalized(_ language: String) -> String {
        language == "hindi" ? "hindi" : "english"
    }

    static func translators(language: String) -> [String] {
        normalized(language) == "hindi" ? hindiTranslators : englishTranslators
    }

    /// The translator in the header: the saved one when it's offered here, else the default.
    static func translator(language: String, preferred: String) -> String {
        let lang = normalized(language)
        if translators(language: lang).contains(preferred) { return preferred }
        return lang == "hindi" ? defaultHindi : defaultEnglish
    }

    /// The translation a verse shows in the reading view (spec 4.2), or nil when it has none.
    static func shown(_ entries: [Entry], chapter: Int, verse: Int, language: String, preferred: String) -> Shown? {
        let lang = normalized(language)
        let wanted = translator(language: lang, preferred: preferred)
        if let pick = pick(entries, chapter: chapter, verse: verse, language: lang, wanted: wanted) {
            let caption: Shown.Caption = pick.author == wanted ? .inHeader : .translator(pick.author)
            return Shown(author: pick.author, text: stripOwnNumber(pick.text, chapter: chapter, verse: verse), caption: caption)
        }
        guard lang == "hindi", let pick = pick(entries, chapter: chapter, verse: verse, language: "english",
                                               wanted: defaultEnglish) else { return nil }
        return Shown(author: pick.author, text: stripOwnNumber(pick.text, chapter: chapter, verse: verse),
                     caption: .english(pick.author))
    }

    /// The wanted translator if the verse has it, else the first offered one it has, alphabetically.
    private static func pick(_ entries: [Entry], chapter: Int, verse: Int, language: String, wanted: String) -> Entry? {
        let offered = translators(language: language)
        let mine = entries.filter {
            $0.language == language && offered.contains($0.author) && isUsable($0.text, chapter: chapter, verse: verse)
        }
        return mine.first { $0.author == wanted } ?? mine.min { $0.author < $1.author }
    }

    /// False for the source's placeholders ("There is no such translation for this sloka.", BG5.29, 10.30 and
    /// 13.1) and for text numbered for another verse (BG18.45 carries 5.10's text for seven translators).
    /// The verse then shows the next translator, named under it (breaker B8, B9).
    static func isUsable(_ text: String, chapter: Int, verse: Int) -> Bool {
        let lower = text.lowercased()
        if lower.contains("no such translation") { return false }
        guard let refs = leadingReferences(text) else { return true }
        let (first, last) = refs
        if first == last { return first == (chapter, verse) }
        return first.0 == chapter && last.0 == chapter && first.1 <= verse && verse <= last.1
    }

    /// The verse number or range a text opens with: "2.47", "।।2.47।।", "1.23. - 1.24.", "2.42-2.43",
    /// "1.24  1.25", "।।1.4 -- 1.6।।". Nil when it opens with none.
    static func leadingReferences(_ text: String) -> ((Int, Int), (Int, Int))? {
        var rest = Substring(text).drop { $0 == "।" || $0.isWhitespace }
        guard let first = reference(&rest) else { return nil }
        var tail = rest.drop { $0 == "." || $0.isWhitespace || $0 == "-" || $0 == "–" }
        if let second = reference(&tail) { return (first, second) }
        return (first, first)
    }

    /// Reads "<chapter>.<verse>" off the front of the text.
    private static func reference(_ text: inout Substring) -> (Int, Int)? {
        let chapter = text.prefix(while: \.isNumber)
        guard !chapter.isEmpty, text.dropFirst(chapter.count).first == "." else { return nil }
        let verse = text.dropFirst(chapter.count + 1).prefix(while: \.isNumber)
        guard !verse.isEmpty, let c = Int(chapter), let v = Int(verse) else { return nil }
        text = text.dropFirst(chapter.count + 1 + verse.count)
        return (c, v)
    }

    /// The verse screen's first translator when nothing is saved for this verse (spec 4.2): the saved
    /// one if the verse has it, else the default if it has that, else the first alphabetically.
    static func verseScreenAuthor(available: [String], language: String, preferred: String) -> String {
        if !preferred.isEmpty, available.contains(preferred) { return preferred }
        let fallback = normalized(language) == "hindi" ? defaultHindi : defaultEnglish
        if available.contains(fallback) { return fallback }
        return available.sorted().first ?? ""
    }

    /// Removes a leading verse number when it is this verse's own: "2.47 ", "2.47. ", "।।2.47।।".
    /// A group such as "1.23. - 1.24.", "2.42-2.43" or "।।1.4 -- 1.6।।" stays, since it tells the reader
    /// one text covers several verses.
    static func stripOwnNumber(_ text: String, chapter: Int, verse: Int) -> String {
        let own = "\(chapter).\(verse)"
        let space: (Character) -> Bool = { $0.isWhitespace }
        // Swami Ramsukhdas's BG18.2 opens with a byline before its number (breaker B10).
        let byline = "Hindi Translation By Swami Ramsukhdas"
        if text.hasPrefix(byline) {
            return stripOwnNumber(String(text.dropFirst(byline.count).drop(while: space)), chapter: chapter, verse: verse)
        }
        if text.hasPrefix("।।") {
            let inner = text.dropFirst(2).drop(while: space)
            guard inner.hasPrefix(own) else { return text }
            let rest = inner.dropFirst(own.count).drop(while: space)
            guard rest.first == "।" else { return text }       // a range or something else inside
            return String(rest.drop { $0 == "।" }.drop(while: space))
        }
        guard text.hasPrefix(own) else { return text }
        var rest = text.dropFirst(own.count)
        if let next = rest.first, next.isNumber { return text }     // "2.4" against "2.47"
        if rest.first == "." { rest = rest.dropFirst() }
        guard let gap = rest.first, space(gap) else { return text }
        let body = rest.drop(while: space)
        if body.first == "-" || body.first == "–" || startsWithReference(body) { return text }   // a group
        return String(body)
    }

    /// True when the text opens with a verse reference such as "1.25".
    private static func startsWithReference(_ text: Substring) -> Bool {
        let chapter = text.prefix(while: \.isNumber)
        guard !chapter.isEmpty, text.dropFirst(chapter.count).first == "." else { return false }
        return text.dropFirst(chapter.count + 1).first?.isNumber ?? false
    }

    // MARK: - Word follow (#688)

    /// The word being recited: its line (as in chant_data.json) and its place in that line.
    struct WordPosition: Equatable {
        let line: Int
        let word: Int
    }

    /// How long a line's last word stays lit after the line's end, so the pause before the next line
    /// doesn't flicker. Past it nothing is lit: the chapter's closing words after its last verse run 22 to
    /// 39 seconds (breaker C6).
    static let lineEndGrace = 0.75

    /// The word lit at `time` seconds into a verse's recording. `lineStarts` and `lineEnds` are the lines'
    /// spans (Learn's line timings); `words` holds each line's word starts, or nil for a line that lights
    /// whole. Before a line's first word, after its end, or inside a line without word times, nothing is lit.
    static func litWord(at time: Double, lineStarts: [Double], lineEnds: [Double], words: [[Double]?]) -> WordPosition? {
        guard let line = lineStarts.lastIndex(where: { $0 <= time }), words.indices.contains(line),
              lineEnds.indices.contains(line), time <= lineEnds[line] + lineEndGrace,
              let starts = words[line], let word = starts.lastIndex(where: { $0 <= time }) else { return nil }
        return WordPosition(line: line, word: word)
    }

    /// The verse text's lines that hold words, in order: the lines chant_data.json numbers. Lines left with
    /// nothing once the verse number, dandas and alternate readings go are skipped, as build_chant_data.py does.
    static func wordLineIndices(_ text: String) -> [Int] {
        let lines = text.components(separatedBy: "\n")
        return lines.indices.filter { !wordTokens(lines[$0]).isEmpty }
    }

    /// The words of one displayed line: tokens with at least one letter, so "|", "||२-४७||", "." and
    /// "||2-47||" don't count, and neither does an alternate reading in parentheses ("(or वियुक्तैस्तु)"),
    /// which build_chant_data.py drops too.
    static func wordTokens(_ line: String) -> [Range<String.Index>] {
        var out: [Range<String.Index>] = []
        var inParentheses = false
        var i = line.startIndex
        while i < line.endIndex {
            while i < line.endIndex, line[i].isWhitespace { i = line.index(after: i) }
            let start = i
            while i < line.endIndex, !line[i].isWhitespace { i = line.index(after: i) }
            guard start < i else { continue }
            let token = line[start..<i]
            if token.hasPrefix("(") { inParentheses = true }
            if inParentheses {
                if token.contains(")") { inParentheses = false }
                continue
            }
            if token.contains(where: { $0.isLetter }), !token.hasPrefix("||") {
                out.append(start..<i)
            }
        }
        return out
    }

    /// Where to light word `word` of a line in the displayed text (the Sanskrit or the Roman letters): the
    /// display line's index and the word's range in it. Nil when this text's words don't line up with the
    /// line's words one for one, so the verse lights whole there.
    static func litRange(in text: String, line: Int, word: Int, wordCount: Int,
                         lineCount: Int) -> (line: Int, range: Range<String.Index>)? {
        let rows = wordLineIndices(text)
        guard rows.count == lineCount, rows.indices.contains(line) else { return nil }
        let display = text.components(separatedBy: "\n")[rows[line]]
        let tokens = wordTokens(display)
        guard tokens.count == wordCount, tokens.indices.contains(word) else { return nil }
        return (rows[line], tokens[word])
    }

    // MARK: - Search in a chapter (spec 4.5)

    static func isSearching(_ query: String) -> Bool {
        query.trimmingCharacters(in: .whitespaces).count >= 2
    }

    /// True when the query is in any of the texts the reader can see.
    static func matches(_ query: String, in shownTexts: [String]) -> Bool {
        let q = query.trimmingCharacters(in: .whitespaces).lowercased()
        guard !q.isEmpty else { return true }
        return shownTexts.contains { $0.lowercased().contains(q) }
    }

    // MARK: - Continue Reading (spec 4.6, 6)

    enum Screen: String {
        case chapter, verse
    }

    /// Installs from before 1.2 saved no screen. They opened the verse screen, so that's what they get.
    static func screen(saved: String?) -> Screen {
        Screen(rawValue: saved ?? "") ?? .verse
    }

    // MARK: - Player (spec 5.2, 5.5)

    static let speeds: [Float] = [0.25, 0.5, 0.75, 1, 1.25, 1.5, 2]

    /// A saved speed that isn't offered (or none, which reads as 0) plays at 1x.
    static func savedSpeed(_ value: Float) -> Float {
        speeds.contains(value) ? value : 1
    }

    /// "0.25x", "1x", "1.5x".
    static func speedLabel(_ speed: Float) -> String {
        String(format: "%gx", Double(speed))
    }

    /// For VoiceOver, which reads "1x" as "one x": "1 times".
    static func speedSpoken(_ speed: Float) -> String {
        String(format: "%g times", Double(speed))
    }

    /// Where Play starts when nothing is loaded: the verse at the top of the screen, else verse 1.
    static func startIndex(top: String?, verseIds: [String]) -> Int {
        top.flatMap { verseIds.firstIndex(of: $0) } ?? 0
    }

    /// Previous: back to the start of this verse once more than 2 seconds in, else the verse before.
    /// Verse 1 restarts itself.
    static func previousIndex(current: Int, elapsed: Double) -> Int {
        elapsed > 2 || current == 0 ? current : current - 1
    }

    /// Next, or nil on the last verse.
    static func nextIndex(current: Int, count: Int) -> Int? {
        current + 1 < count ? current + 1 : nil
    }
}
