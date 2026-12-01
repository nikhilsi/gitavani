import Foundation

@Observable
class ReadingProgress {
    var lastReadChapter: Int {
        didSet { UserDefaults.standard.set(lastReadChapter, forKey: "lastReadChapter") }
    }

    var lastReadVerse: Int {
        didSet { UserDefaults.standard.set(lastReadVerse, forKey: "lastReadVerse") }
    }

    /// The screen the reader was on: "chapter" (the reading view) or "verse" (docs/reading-view-spec.md 4.6).
    /// Empty on installs from before 1.2, which read as "verse".
    var lastReadScreen: String {
        didSet { UserDefaults.standard.set(lastReadScreen, forKey: "lastReadScreen") }
    }

    var hasProgress: Bool {
        lastReadChapter > 0 && lastReadVerse > 0
    }

    var screen: ReadingLogic.Screen { ReadingLogic.screen(saved: lastReadScreen) }

    init() {
        let defaults = UserDefaults.standard
        lastReadChapter = defaults.integer(forKey: "lastReadChapter")
        lastReadVerse = defaults.integer(forKey: "lastReadVerse")
        lastReadScreen = defaults.string(forKey: "lastReadScreen") ?? ""
    }

    func update(chapter: Int, verse: Int, screen: ReadingLogic.Screen) {
        if lastReadChapter != chapter { lastReadChapter = chapter }
        if lastReadVerse != verse { lastReadVerse = verse }
        if lastReadScreen != screen.rawValue { lastReadScreen = screen.rawValue }
    }
}
