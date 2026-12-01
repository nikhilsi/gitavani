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
        XCTAssertEqual(hindi, ["BG12.3", "BG12.18"])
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
            ("Hindi Translation By Swami Ramsukhdas।।18.2।।", 18, 2),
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
