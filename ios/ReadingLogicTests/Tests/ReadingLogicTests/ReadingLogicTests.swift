import Foundation
import XCTest
@testable import ReadingLogic

/// Checks the reading view's rules (docs/reading-view-spec.md 4.2 to 6) against the bundled gita_data.json.
final class ReadingLogicTests: XCTestCase {
    struct Data_: Decodable {
        struct Translation: Decodable { let author: String; let language: String; let text: String }
        struct Verse: Decodable {
            let id: String
            let chapter: Int
            let verse: Int
            let translations: [Translation]
        }
        let verses: [Verse]
    }

    static let data: Data_ = {
        let url = URL(fileURLWithPath: #filePath)
            .deletingLastPathComponent().deletingLastPathComponent().deletingLastPathComponent()
            .deletingLastPathComponent().deletingLastPathComponent()
            .appendingPathComponent("ios/GitaVani/GitaVani/Resources/gita_data.json")
        return try! JSONDecoder().decode(Data_.self, from: try! Data(contentsOf: url))
    }()

    static func verse(_ id: String) -> Data_.Verse { data.verses.first { $0.id == id }! }

    static func entries(_ v: Data_.Verse) -> [ReadingLogic.Entry] {
        v.translations.map { ReadingLogic.Entry(author: $0.author, language: $0.language, text: $0.text) }
    }

    static func shown(_ id: String, _ language: String, preferred: String = "") -> ReadingLogic.Shown? {
        let v = verse(id)
        return ReadingLogic.shown(entries(v), chapter: v.chapter, verse: v.verse, language: language, preferred: preferred)
    }

    // MARK: - Translators

    func testDataLoaded() {
        XCTAssertEqual(Self.data.verses.count, 701)
    }

    func testOfferedTranslatorsAreAllInTheData() {
        var authors: [String: Set<String>] = [:]
        for v in Self.data.verses {
            for t in v.translations { authors[t.language, default: []].insert(t.author) }
        }
        XCTAssertTrue(Set(ReadingLogic.englishTranslators).isSubset(of: authors["english"]!))
        XCTAssertTrue(Set(ReadingLogic.hindiTranslators).isSubset(of: authors["hindi"]!))
        XCTAssertEqual(ReadingLogic.englishTranslators, ReadingLogic.englishTranslators.sorted())
        XCTAssertEqual(ReadingLogic.hindiTranslators, ReadingLogic.hindiTranslators.sorted())
        for name in ["Sri Shankaracharya", "Sri Ramanuja", "Sri Abhinav Gupta"] {
            XCTAssertFalse(ReadingLogic.englishTranslators.contains(name))
            XCTAssertFalse(ReadingLogic.hindiTranslators.contains(name))
        }
    }

    func testEmptyKeyEnglishIsPrabhupada() {
        let s = Self.shown("BG2.47", "english")!
        XCTAssertEqual(s.author, ReadingLogic.defaultEnglish)
        XCTAssertEqual(s.caption, .inHeader)
        XCTAssertTrue(s.text.hasPrefix("You have a right to perform your prescribed duty"))
    }

    func testEmptyKeyHindiIsTejomayananda() {
        let s = Self.shown("BG2.47", "hindi")!
        XCTAssertEqual(s.author, "Swami Tejomayananda")
        XCTAssertEqual(s.caption, .inHeader)
        XCTAssertTrue(s.text.hasPrefix("कर्म करने मात्र में"), s.text)
    }

    func testVerseWithoutPrabhupadaNamesItsTranslator() {
        let s = Self.shown("BG1.47", "english")!
        XCTAssertEqual(s.author, "Dr. S. Sankaranarayan")
        XCTAssertEqual(s.caption, .translator("Dr. S. Sankaranarayan"))
    }

    func testVersesWithoutHindiShowEnglish() {
        for id in ["BG12.3", "BG12.18"] {
            let s = Self.shown(id, "hindi")!
            XCTAssertEqual(s.author, ReadingLogic.defaultEnglish, id)
            XCTAssertEqual(s.caption, .english(ReadingLogic.defaultEnglish), id)
        }
    }

    func testSavedKeyOutsideTheEightReadsAsDefault() {
        XCTAssertEqual(ReadingLogic.translator(language: "english", preferred: "Sri Ramanuja"), ReadingLogic.defaultEnglish)
        XCTAssertEqual(ReadingLogic.translator(language: "hindi", preferred: "Sri Shankaracharya"), ReadingLogic.defaultHindi)
        XCTAssertEqual(Self.shown("BG2.47", "english", preferred: "Sri Ramanuja")!.author, ReadingLogic.defaultEnglish)
    }

    func testSavedKeyInsideTheEightIsUsed() {
        let s = Self.shown("BG2.47", "english", preferred: "Swami Sivananda")!
        XCTAssertEqual(s.author, "Swami Sivananda")
        XCTAssertEqual(s.caption, .inHeader)
        XCTAssertTrue(s.text.hasPrefix("Thy right is to work only"), s.text)
        XCTAssertEqual(Self.shown("BG2.47", "hindi", preferred: "Swami Ramsukhdas")!.author, "Swami Ramsukhdas")
    }

    func testEveryVerseShowsSomethingInBothLanguagesWithAnOfferedTranslator() {
        for v in Self.data.verses {
            for lang in ["english", "hindi"] {
                for preferred in [""] + ReadingLogic.translators(language: lang) {
                    let s = ReadingLogic.shown(Self.entries(v), chapter: v.chapter, verse: v.verse,
                                               language: lang, preferred: preferred)
                    XCTAssertNotNil(s, "\(v.id) \(lang) \(preferred)")
                    guard let s else { continue }
                    let offered = ReadingLogic.englishTranslators + ReadingLogic.hindiTranslators
                    XCTAssertTrue(offered.contains(s.author), "\(v.id) shows \(s.author)")
                    XCTAssertFalse(s.text.isEmpty, "\(v.id) \(s.author)")
                    if s.author == ReadingLogic.translator(language: lang, preferred: preferred) {
                        XCTAssertEqual(s.caption, .inHeader, v.id)
                    } else {
                        XCTAssertNotEqual(s.caption, .inHeader, "\(v.id) shows \(s.author) without naming it")
                    }
                }
            }
        }
    }

    func testOnlyTheKnownVersesFallBackForTheDefaults() {
        var english: [String] = [], hindi: [String] = []
        for v in Self.data.verses {
            if Self.shown(v.id, "english")!.caption != .inHeader { english.append(v.id) }
            if Self.shown(v.id, "hindi")!.caption != .inHeader { hindi.append(v.id) }
        }
        XCTAssertEqual(english, ["BG1.47"])
        XCTAssertEqual(hindi, ["BG12.3", "BG12.18", "BG18.45"])
    }

    func testVerseScreenDefaults() {
        let hindi = ["Sri Shankaracharya", "Swami Ramsukhdas", "Swami Tejomayananda"]
        XCTAssertEqual(ReadingLogic.verseScreenAuthor(available: hindi, language: "hindi", preferred: ""), "Swami Tejomayananda")
        XCTAssertEqual(ReadingLogic.verseScreenAuthor(available: hindi, language: "hindi", preferred: "Sri Shankaracharya"),
                       "Sri Shankaracharya")
        let english = Self.verse("BG1.47").translations.filter { $0.language == "english" }.map(\.author)
        XCTAssertEqual(ReadingLogic.verseScreenAuthor(available: english, language: "english", preferred: ""),
                       "Dr. S. Sankaranarayan")
        XCTAssertEqual(ReadingLogic.verseScreenAuthor(available: [], language: "english", preferred: ""), "")
    }

    // MARK: - Leading verse numbers

    func testStripOwnNumberForms() {
        XCTAssertEqual(ReadingLogic.stripOwnNumber("2.47 Thy right", chapter: 2, verse: 47), "Thy right")
        XCTAssertEqual(ReadingLogic.stripOwnNumber("2.47. Let your claim", chapter: 2, verse: 47), "Let your claim")
        XCTAssertEqual(ReadingLogic.stripOwnNumber("।।2.47।। कर्म", chapter: 2, verse: 47), "कर्म")
        XCTAssertEqual(ReadingLogic.stripOwnNumber("।।1.1।।धृतराष्ट्र", chapter: 1, verse: 1), "धृतराष्ट्र")
        XCTAssertEqual(ReadingLogic.stripOwnNumber("।।10.9।।। मेरेमें", chapter: 10, verse: 9), "मेरेमें")
        XCTAssertEqual(ReadingLogic.stripOwnNumber("।।7.21।।\u{a0}जो-जो", chapter: 7, verse: 21), "जो-जो")
        XCTAssertEqual(ReadingLogic.stripOwnNumber("16.5  The divine", chapter: 16, verse: 5), "The divine")
    }

    func testGroupsAndOtherVersesStay() {
        let keep = [
            ("1.23. - 1.24. Sanjaya said", 1, 23),
            ("1.23. - 1.24. Sanjaya said", 1, 24),
            ("2.42-2.43 O son of Prtha", 2, 42),
            ("2.42-2.43 O son of Prtha", 2, 43),
            ("1.24  1.25 Sanjay said", 1, 24),
            ("1.24  1.25 Sanjay said", 1, 25),
            ("।।1.4 -- 1.6।। यहाँ", 1, 4),
            ("।।1.28 1.29।।अर्जुन", 1, 28),
            ("2.47 Thy right", 2, 4),
            ("।।2.47।। कर्म", 2, 4),
            ("You have a right", 2, 47),
        ]
        for (text, c, v) in keep {
            XCTAssertEqual(ReadingLogic.stripOwnNumber(text, chapter: c, verse: v), text, "\(c).\(v): \(text)")
        }
    }

    /// After stripping, a text that still opens with its own number must be a group ("1.23. - 1.24.").
    func testNoShownTextStartsWithItsOwnNumberAlone() {
        var groups = 0
        for v in Self.data.verses {
            for t in v.translations where (ReadingLogic.englishTranslators + ReadingLogic.hindiTranslators).contains(t.author) {
                let s = ReadingLogic.stripOwnNumber(t.text, chapter: v.chapter, verse: v.verse)
                let own = "\(v.chapter).\(v.verse)"
                XCTAssertFalse(s.hasPrefix("।।" + own + "।।"), "\(v.id) \(t.author): \(s.prefix(30))")
                if s.hasPrefix(own + " ") || s.hasPrefix(own + ". ") {
                    let after = s.dropFirst(own.count).drop { $0 == "." || $0.isWhitespace }
                    let isGroup = after.first == "-" || after.range(of: #"^\d+\.\d+"#, options: .regularExpression) != nil
                    XCTAssertTrue(isGroup, "\(v.id) \(t.author): \(s.prefix(30))")
                    groups += 1
                }
                XCTAssertFalse(s.first?.isWhitespace ?? false, "\(v.id) \(t.author) starts with a space")
            }
        }
        XCTAssertGreaterThan(groups, 0)
    }

    /// Shri Purohit Swami's 11.27 and 15.13 read "1<tab>see": the source's "I see". The verse number goes,
    /// the glitch stays as the source has it.
    func testALoneDigitIsNotAGroup() {
        XCTAssertEqual(ReadingLogic.stripOwnNumber("11.27 1\tsee them all", chapter: 11, verse: 27), "1\tsee them all")
    }

    func testRamsukhdasBylineGoes() {
        XCTAssertEqual(ReadingLogic.stripOwnNumber("Hindi Translation By Swami Ramsukhdas।।18.2।।श्रीभगवान्", chapter: 18, verse: 2),
                       "श्रीभगवान्")
    }

    // MARK: - Unusable entries (breaker B8, B9)

    func testPlaceholdersAreSkipped() {
        for id in ["BG5.29", "BG10.30", "BG13.1"] {
            let s = Self.shown(id, "english", preferred: "Dr. S. Sankaranarayan")!
            XCTAssertNotEqual(s.author, "Dr. S. Sankaranarayan", id)
            XCTAssertEqual(s.caption, .translator(s.author), id)
            XCTAssertFalse(s.text.lowercased().contains("no such translation"), id)
        }
        XCTAssertNotEqual(Self.shown("BG13.1", "english", preferred: "Swami Adidevananda")!.author, "Swami Adidevananda")
    }

    func testTextNumberedForAnotherVerseIsSkipped() {
        XCTAssertEqual(Self.shown("BG18.45", "english")!.author, ReadingLogic.defaultEnglish)
        let hindi = Self.shown("BG18.45", "hindi")!
        XCTAssertEqual(hindi.caption, .english(ReadingLogic.defaultEnglish))
        let sivananda = Self.shown("BG18.45", "english", preferred: "Swami Sivananda")!
        XCTAssertEqual(sivananda.author, ReadingLogic.defaultEnglish)
        XCTAssertFalse(ReadingLogic.isUsable("5.10 He who does actions", chapter: 18, verse: 45))
        XCTAssertTrue(ReadingLogic.isUsable("1.23. - 1.24. Sanjaya said", chapter: 1, verse: 24))
        XCTAssertTrue(ReadingLogic.isUsable("।।1.4 -- 1.6।। यहाँ", chapter: 1, verse: 5))
        XCTAssertFalse(ReadingLogic.isUsable("।।1.4 -- 1.6।। यहाँ", chapter: 1, verse: 7))
        XCTAssertTrue(ReadingLogic.isUsable("You have a right", chapter: 2, verse: 47))
    }

    func testEveryShownTextBelongsToItsVerse() {
        for v in Self.data.verses {
            for lang in ["english", "hindi"] {
                for preferred in ReadingLogic.translators(language: lang) {
                    let s = ReadingLogic.shown(Self.entries(v), chapter: v.chapter, verse: v.verse, language: lang, preferred: preferred)!
                    XCTAssertTrue(ReadingLogic.isUsable(s.text, chapter: v.chapter, verse: v.verse), "\(v.id) \(s.author)")
                }
            }
        }
    }

    // MARK: - Word follow (#688)

    struct Chant: Decodable {
        struct Line: Decodable { let deva: String; let audio: [Double]? }
        struct Verse: Decodable { let lines: [Line] }
        let verses: [String: Verse]
    }

    struct WordTimes: Decodable { let verses: [String: [[Double]?]] }

    static func repoFile(_ path: String) -> URL {
        URL(fileURLWithPath: #filePath)
            .deletingLastPathComponent().deletingLastPathComponent().deletingLastPathComponent()
            .deletingLastPathComponent().deletingLastPathComponent()
            .appendingPathComponent(path)
    }

    static let chant: Chant = try! JSONDecoder().decode(Chant.self, from: try! Data(contentsOf: repoFile("data/chant_data.json")))
    static let wordTimes: WordTimes = try! JSONDecoder().decode(
        WordTimes.self, from: try! Data(contentsOf: repoFile("ios/GitaVani/GitaVani/Resources/word_times.json")))

    struct Full: Decodable {
        struct Verse: Decodable { let id: String; let slok: String; let transliteration: String }
        let verses: [Verse]
    }
    static let full: [String: Full.Verse] = {
        let d = try! JSONDecoder().decode(Full.self, from: try! Data(contentsOf: repoFile("ios/GitaVani/GitaVani/Resources/gita_data.json")))
        return Dictionary(uniqueKeysWithValues: d.verses.map { ($0.id, $0) })
    }()

    /// Letters and vowel signs only, so a danda or quote stuck to a word doesn't count.
    static func letters(_ s: String) -> String {
        String(String.UnicodeScalarView(s.unicodeScalars.filter {
            $0.properties.isAlphabetic || $0.properties.generalCategory == .nonspacingMark
                || $0.properties.generalCategory == .spacingMark
        }))
    }

    func testLitWord() {
        let starts: [Double] = [0.2, 6.8, 14.0]
        let ends: [Double] = [6.4, 13.6, 20.0]
        let words: [[Double]?] = [[0.2, 2.8, 3.3, 4.6], nil, [15.0, 17.0]]
        func lit(_ t: Double) -> ReadingLogic.WordPosition? {
            ReadingLogic.litWord(at: t, lineStarts: starts, lineEnds: ends, words: words)
        }
        XCTAssertNil(lit(0.1))
        XCTAssertEqual(lit(0.2), .init(line: 0, word: 0))
        XCTAssertEqual(lit(3.0), .init(line: 0, word: 1))
        XCTAssertEqual(lit(6.0), .init(line: 0, word: 3))
        XCTAssertEqual(lit(6.5), .init(line: 0, word: 3))      // the pause after the line, within the grace
        XCTAssertNil(lit(7.0))                                 // a line that lights whole
        XCTAssertNil(lit(14.5))                                // the line has begun, its first word hasn't (C7)
        XCTAssertEqual(lit(17.5), .init(line: 2, word: 1))
        XCTAssertNil(lit(30.0))                                // the chapter's closing words after the last line (C6)
    }

    /// Every verse's word lines in the Sanskrit match chant_data.json's lines, so line numbers agree.
    func testWordLinesMatchChantData() {
        XCTAssertEqual(Self.wordTimes.verses.count, 701)
        for (id, verse) in Self.chant.verses {
            XCTAssertEqual(ReadingLogic.wordLineIndices(Self.full[id]!.slok).count, verse.lines.count, id)
            XCTAssertEqual(Self.wordTimes.verses[id]?.count, verse.lines.count, id)
        }
    }

    /// Every timed word can be lit in the Sanskrit; report how many can in the Roman letters.
    func testEveryTimedWordLightsInTheSanskrit() {
        var sanskrit = 0, roman = 0, total = 0
        for (id, rows) in Self.wordTimes.verses {
            let lines = Self.chant.verses[id]!.lines
            for (l, row) in rows.enumerated() {
                guard let row else { continue }
                let count = lines[l].deva.split(separator: " ").count
                XCTAssertEqual(row.count, count, "\(id) line \(l)")
                XCTAssertEqual(row, row.sorted(), "\(id) line \(l) out of order")
                if let span = lines[l].audio {
                    XCTAssertGreaterThanOrEqual(row.first!, span[0], "\(id) line \(l) starts before its line")
                    XCTAssertLessThanOrEqual(row.last!, span[1], "\(id) line \(l) ends after its line")
                }
                for w in row.indices {
                    total += 1
                    let v = Self.full[id]!
                    if let hit = ReadingLogic.litRange(in: v.slok, line: l, word: w, wordCount: count, lineCount: lines.count) {
                        sanskrit += 1
                        let display = v.slok.components(separatedBy: "\n")[hit.line]
                        let shownWord = Self.letters(String(display[hit.range]))
                        let timedWord = Self.letters(String(lines[l].deva.split(separator: " ")[w]))
                        XCTAssertEqual(shownWord, timedWord, "\(id) line \(l) word \(w)")
                    }
                    if ReadingLogic.litRange(in: v.transliteration, line: l, word: w, wordCount: count, lineCount: lines.count) != nil {
                        roman += 1
                    }
                }
            }
        }
        print("lit words: Sanskrit \(sanskrit) of \(total), Roman \(roman) of \(total)")
        XCTAssertGreaterThan(Double(sanskrit) / Double(total), 0.99)
    }

    // MARK: - Search

    func testSearch() {
        XCTAssertFalse(ReadingLogic.isSearching(" k "))
        XCTAssertTrue(ReadingLogic.isSearching("ka"))
        XCTAssertTrue(ReadingLogic.matches(" DUTY ", in: ["You have a right to perform your prescribed duty"]))
        XCTAssertFalse(ReadingLogic.matches("wisdom", in: ["You have a right to perform your prescribed duty"]))
        XCTAssertTrue(ReadingLogic.matches("कर्म", in: ["कर्मण्येवाधिकारस्ते"]))
    }

    // MARK: - Continue Reading

    func testScreen() {
        XCTAssertEqual(ReadingLogic.screen(saved: nil), .verse)
        XCTAssertEqual(ReadingLogic.screen(saved: ""), .verse)
        XCTAssertEqual(ReadingLogic.screen(saved: "chapter"), .chapter)
        XCTAssertEqual(ReadingLogic.screen(saved: "verse"), .verse)
    }

    // MARK: - Player

    func testSpeeds() {
        XCTAssertEqual(ReadingLogic.speeds, [0.25, 0.5, 0.75, 1, 1.25, 1.5, 2])
        XCTAssertEqual(ReadingLogic.savedSpeed(0), 1)
        XCTAssertEqual(ReadingLogic.savedSpeed(3), 1)
        XCTAssertEqual(ReadingLogic.savedSpeed(0.75), 0.75)
        XCTAssertEqual(ReadingLogic.speeds.map(ReadingLogic.speedLabel), ["0.25x", "0.5x", "0.75x", "1x", "1.25x", "1.5x", "2x"])
        XCTAssertEqual(ReadingLogic.speedSpoken(1), "1 times")
        XCTAssertEqual(ReadingLogic.speedSpoken(0.5), "0.5 times")
    }

    func testWherePlayStartsAndSteps() {
        let ids = ["BG12.1", "BG12.2", "BG12.3"]
        XCTAssertEqual(ReadingLogic.startIndex(top: nil, verseIds: ids), 0)
        XCTAssertEqual(ReadingLogic.startIndex(top: "header", verseIds: ids), 0)
        XCTAssertEqual(ReadingLogic.startIndex(top: "BG12.3", verseIds: ids), 2)
        XCTAssertEqual(ReadingLogic.previousIndex(current: 2, elapsed: 1.0), 1)
        XCTAssertEqual(ReadingLogic.previousIndex(current: 2, elapsed: 2.5), 2)
        XCTAssertEqual(ReadingLogic.previousIndex(current: 0, elapsed: 0.5), 0)
        XCTAssertEqual(ReadingLogic.nextIndex(current: 1, count: 3), 2)
        XCTAssertNil(ReadingLogic.nextIndex(current: 2, count: 3))
    }
}
