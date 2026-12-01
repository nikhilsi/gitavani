import Foundation

@Observable
class GitaDataService {
    private(set) var chapters: [Chapter] = []
    private(set) var verses: [Verse] = []
    private(set) var isLoaded = false
    private(set) var loadError: String?

    // Dictionary lookups for O(1) access
    private var verseById: [String: Verse] = [:]
    private var versesByChapter: [Int: [Verse]] = [:]
    private var chapterByNumber: [Int: Chapter] = [:]
    private var wordsByVerse: [String: VerseWords] = [:]
    /// When each word of each verse line starts in the recording (#688). Optional, like Word by word.
    private var wordStartsByVerse: [String: [[Double]?]] = [:]

    init() {
        Task { await loadData() }
    }

    @MainActor
    private func loadData() async {
        guard let url = Bundle.main.url(forResource: "gita_data", withExtension: "json") else {
            loadError = "Data file not found in app bundle."
            return
        }

        do {
            let data = try Data(contentsOf: url)
            let decoded = try await Task.detached {
                let decoder = JSONDecoder()
                decoder.keyDecodingStrategy = .convertFromSnakeCase
                return try decoder.decode(GitaData.self, from: data)
            }.value

            chapters = decoded.chapters
            verses = decoded.verses

            // Build lookup dictionaries
            verseById = Dictionary(uniqueKeysWithValues: verses.map { ($0.id, $0) })
            versesByChapter = Dictionary(grouping: verses, by: { $0.chapter })
            chapterByNumber = Dictionary(uniqueKeysWithValues: chapters.map { ($0.chapterNumber, $0) })

            // Word by word meanings are optional: the reader works without them.
            if let wordsURL = Bundle.main.url(forResource: "chant_data", withExtension: "json"),
               let wordsData = try? Data(contentsOf: wordsURL) {
                do {
                    wordsByVerse = try await Task.detached(operation: {
                        try JSONDecoder().decode(ChantData.self, from: wordsData)
                    }).value.verses
                } catch {
                    #if DEBUG
                    print("GitaDataService: word by word data not loaded: \(error)")
                    #endif
                }
            }

            if let url = Bundle.main.url(forResource: "word_times", withExtension: "json"),
               let data = try? Data(contentsOf: url) {
                do {
                    wordStartsByVerse = try await Task.detached(operation: {
                        try JSONDecoder().decode(WordTimes.self, from: data)
                    }).value.verses
                } catch {
                    #if DEBUG
                    print("GitaDataService: word times not loaded: \(error)")
                    #endif
                }
            }

            isLoaded = true
            #if DEBUG
            print("GitaDataService: Loaded \(chapters.count) chapters, \(verses.count) verses")
            #endif
        } catch {
            loadError = "Failed to load Gita data: \(error.localizedDescription)"
            #if DEBUG
            print("GitaDataService: \(loadError!)")
            #endif
        }
    }

    func verses(forChapter chapterNumber: Int) -> [Verse] {
        versesByChapter[chapterNumber] ?? []
    }

    func verse(id: String) -> Verse? {
        verseById[id]
    }

    func chapter(number: Int) -> Chapter? {
        chapterByNumber[number]
    }

    func words(forVerse verseId: String) -> VerseWords? {
        wordsByVerse[verseId]
    }

    /// A verse's line starts (Learn's line timings) and each line's word starts, for lighting the word
    /// being recited (#688). Nil when either file lacks the verse.
    func timing(forVerse verseId: String) -> (lineStarts: [Double], lineEnds: [Double], words: [[Double]?])? {
        guard let lines = wordsByVerse[verseId]?.lines, let words = wordStartsByVerse[verseId],
              words.count == lines.count else { return nil }
        let starts = lines.map { $0.audio?.first ?? .infinity }
        let ends = lines.map { $0.audio?.last ?? -.infinity }
        return (starts, ends, words)
    }
}

/// word_times.json (scripts/build_word_timings.py).
nonisolated struct WordTimes: Codable {
    let source: String
    let verses: [String: [[Double]?]]
}
