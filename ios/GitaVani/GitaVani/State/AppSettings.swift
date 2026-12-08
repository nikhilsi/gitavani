import SwiftUI

@Observable
class AppSettings {
    var fontSize: Double {
        didSet { UserDefaults.standard.set(fontSize, forKey: "fontSize") }
    }

    var defaultLanguage: String {
        didSet { UserDefaults.standard.set(defaultLanguage, forKey: "defaultLanguage") }
    }

    var showTransliteration: Bool {
        didSet { UserDefaults.standard.set(showTransliteration, forKey: "showTransliteration") }
    }

    /// Whether the Word by word section on the reading screen is open.
    var showWordByWord: Bool {
        didSet { UserDefaults.standard.set(showWordByWord, forKey: "showWordByWord") }
    }

    var preferredHindiAuthor: String {
        didSet { UserDefaults.standard.set(preferredHindiAuthor, forKey: "preferredHindiAuthor") }
    }

    var preferredEnglishAuthor: String {
        didSet { UserDefaults.standard.set(preferredEnglishAuthor, forKey: "preferredEnglishAuthor") }
    }

    var preferredCommentaryLanguage: String {
        didSet { UserDefaults.standard.set(preferredCommentaryLanguage, forKey: "preferredCommentaryLanguage") }
    }

    var preferredHindiCommentaryAuthor: String {
        didSet { UserDefaults.standard.set(preferredHindiCommentaryAuthor, forKey: "preferredHindiCommentaryAuthor") }
    }

    var preferredEnglishCommentaryAuthor: String {
        didSet { UserDefaults.standard.set(preferredEnglishCommentaryAuthor, forKey: "preferredEnglishCommentaryAuthor") }
    }

    var preferredSanskritCommentaryAuthor: String {
        didSet { UserDefaults.standard.set(preferredSanskritCommentaryAuthor, forKey: "preferredSanskritCommentaryAuthor") }
    }

    /// Dynamic Type scale factor — set from ContentView's @ScaledMetric, not persisted
    var dynamicTypeScale: Double = 1.0

    /// Font size adjusted for Dynamic Type system setting
    var scaledFontSize: Double { fontSize * dynamicTypeScale }

    var favoriteVerseIds: [String] {
        didSet {
            if let data = try? JSONEncoder().encode(favoriteVerseIds) {
                UserDefaults.standard.set(data, forKey: "favoriteVerseIds")
            }
        }
    }

    func isFavorite(_ verseId: String) -> Bool {
        favoriteVerseIds.contains(verseId)
    }

    func toggleFavorite(_ verseId: String) {
        if let index = favoriteVerseIds.firstIndex(of: verseId) {
            favoriteVerseIds.remove(at: index)
        } else {
            favoriteVerseIds.insert(verseId, at: 0)
        }
    }

    init() {
        let defaults = UserDefaults.standard
        let defaultFontSize: Double = UIDevice.current.userInterfaceIdiom == .pad ? 22.0 : 18.0
        fontSize = defaults.object(forKey: "fontSize") as? Double ?? defaultFontSize
        defaultLanguage = defaults.string(forKey: "defaultLanguage") ?? "english"
        showTransliteration = defaults.object(forKey: "showTransliteration") as? Bool ?? true
        showWordByWord = defaults.object(forKey: "showWordByWord") as? Bool ?? false
        preferredHindiAuthor = defaults.string(forKey: "preferredHindiAuthor") ?? ""
        preferredEnglishAuthor = defaults.string(forKey: "preferredEnglishAuthor") ?? ""
        preferredCommentaryLanguage = defaults.string(forKey: "preferredCommentaryLanguage") ?? ""
        preferredHindiCommentaryAuthor = defaults.string(forKey: "preferredHindiCommentaryAuthor") ?? ""
        preferredEnglishCommentaryAuthor = defaults.string(forKey: "preferredEnglishCommentaryAuthor") ?? ""
        preferredSanskritCommentaryAuthor = defaults.string(forKey: "preferredSanskritCommentaryAuthor") ?? ""
        var ids: [String] = []
        if let data = defaults.data(forKey: "favoriteVerseIds"),
           let saved = try? JSONDecoder().decode([String].self, from: data) {
            ids = saved
        }
        #if DEBUG
        // Test aid for the sweeps (#728): "-GVFavorites BG2.47,BG4.7" sets the favorites for this launch only.
        // It changes the local list before the one assignment below: a second assignment to the property would
        // go through its didSet and save over the device's own favorites.
        if let i = ProcessInfo.processInfo.arguments.firstIndex(of: "-GVFavorites"),
           i + 1 < ProcessInfo.processInfo.arguments.count {
            ids = ProcessInfo.processInfo.arguments[i + 1].split(separator: ",").map(String.init)
        }
        #endif
        favoriteVerseIds = ids
    }
}
