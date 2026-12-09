import SwiftUI

struct ChapterListView: View {
    let dataService: GitaDataService
    let themeManager: ThemeManager
    let settings: AppSettings
    let readingProgress: ReadingProgress
    @Binding var navigationPath: NavigationPath

    @State private var searchText = ""
    @State private var debouncedSearchText = ""
    @State private var searchPresented = false

    var theme: AppTheme { themeManager.currentTheme }

    /// The search text without spaces at either end, so a trailing space isn't part of the match.
    private var searchQuery: String {
        debouncedSearchText.trimmingCharacters(in: .whitespaces)
    }

    private var isSearching: Bool {
        searchQuery.count >= 2
    }

    private var searchResults: [Verse] {
        guard isSearching else { return [] }
        let query = searchQuery.lowercased()
        return dataService.verses.filter { verse in
            verse.slok.lowercased().contains(query) ||
            verse.transliteration.lowercased().contains(query) ||
            verse.translations.contains { $0.text.lowercased().contains(query) }
        }
    }

    private func matchSnippet(for verse: Verse, query: String) -> String? {
        let q = query.lowercased()

        // Check translations first (most useful to show)
        let lang: Language = settings.defaultLanguage == "hindi" ? .hindi : .english
        if let match = verse.translations.first(where: { $0.language == lang && $0.text.lowercased().contains(q) }) {
            return snippetAround(text: match.text, query: q)
        }
        // Any translation
        if let match = verse.translations.first(where: { $0.text.lowercased().contains(q) }) {
            return snippetAround(text: match.text, query: q)
        }
        // Transliteration
        if verse.transliteration.lowercased().contains(q) {
            return snippetAround(text: verse.transliteration, query: q)
        }
        // Sanskrit
        if verse.slok.lowercased().contains(q) {
            return verse.slok.components(separatedBy: "\n").first
        }
        return nil
    }

    private func snippetAround(text: String, query: String) -> String {
        guard let range = text.lowercased().range(of: query) else {
            return String(text.prefix(120))
        }
        let matchStart = text.distance(from: text.startIndex, to: range.lowerBound)
        let snippetStart = max(0, matchStart - 40)
        let startIndex = text.index(text.startIndex, offsetBy: snippetStart)
        let endIndex = text.index(startIndex, offsetBy: min(120, text.distance(from: startIndex, to: text.endIndex)))
        var snippet = String(text[startIndex..<endIndex])
        if snippetStart > 0 { snippet = "..." + snippet }
        if endIndex < text.endIndex { snippet = snippet + "..." }
        return snippet
    }

    /// Back to the screen the reader was on (docs/reading-view-spec.md 6). For the verse screen, the chapter
    /// opens at that verse and opens the verse on top itself, so Back lands in the chapter at that verse and
    /// the chapter sees the verse screen come and go (breaker B1).
    private func continueReading() {
        guard readingProgress.hasProgress else { return }
        navigationPath.append(ChapterPlace(chapter: readingProgress.lastReadChapter, verse: readingProgress.lastReadVerse,
                                           openVerse: readingProgress.screen == .verse))
    }

    var body: some View {
        List {
            if isSearching {
                // Search results
                if searchResults.isEmpty {
                    Section {
                        VStack(spacing: 12) {
                            Image(systemName: "magnifyingglass")
                                .font(.system(size: 36))
                                .foregroundStyle(theme.secondaryTextColor)
                            Text("No results for \"\(searchQuery)\"")
                                .font(.subheadline)
                                .foregroundStyle(theme.secondaryTextColor)
                        }
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 40)
                        .listRowBackground(Color.clear)
                        .listRowSeparator(.hidden)
                    }
                } else {
                    Section {
                        Text("\(searchResults.count) result\(searchResults.count == 1 ? "" : "s")")
                            .font(.caption)
                            .foregroundStyle(theme.secondaryTextColor)
                            .listRowBackground(Color.clear)
                            .listRowSeparator(.hidden)
                    }
                    Section {
                        ForEach(searchResults) { verse in
                            NavigationLink(value: verse.id) {
                                VStack(alignment: .leading, spacing: 6) {
                                    Text("Chapter \(verse.chapter), Verse \(verse.verse)")
                                        .font(.caption)
                                        .foregroundStyle(theme.accentColor)

                                    if let snippet = matchSnippet(for: verse, query: searchQuery) {
                                        Text(snippet)
                                            .font(.system(size: settings.scaledFontSize - 2))
                                            .foregroundStyle(theme.primaryTextColor)
                                            .lineLimit(3)
                                            .lineSpacing(2)
                                    }
                                }
                                .padding(.vertical, 4)
                            }
                            .listRowBackground(theme.backgroundColor)
                        }
                    }
                }
            } else {
                // Book cover header
                Section {
                    VStack(spacing: 12) {
                        Image(systemName: "book.fill")
                            .font(.system(size: 36))
                            .foregroundStyle(theme.accentColor)

                        Text("GitaVani")
                            .font(.system(size: settings.scaledFontSize + 10, weight: .bold, design: .serif))
                            .foregroundStyle(theme.primaryTextColor)

                        Text("The Bhagavad Gita")
                            .font(.system(size: settings.scaledFontSize, design: .serif))
                            .italic()
                            .foregroundStyle(theme.secondaryTextColor)

                        Text("\(dataService.chapters.count) chapters  ·  \(dataService.verses.count) verses")
                            .font(.system(size: settings.scaledFontSize - 4))
                            .foregroundStyle(theme.secondaryTextColor)
                            .padding(.top, 2)
                    }
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 20)
                    .listRowBackground(Color.clear)
                    .listRowSeparator(.hidden)
                }

                // Resume reading banner
                if readingProgress.hasProgress,
                   let ch = dataService.chapter(number: readingProgress.lastReadChapter) {
                    Section {
                        ResumeReadingBanner(
                            chapter: readingProgress.lastReadChapter,
                            verse: readingProgress.lastReadVerse,
                            chapterName: ch.meaning.oppositeLanguage(settings.defaultLanguage),
                            theme: theme,
                            onTap: continueReading
                        )
                        .listRowInsets(EdgeInsets(top: 8, leading: 16, bottom: 8, trailing: 16))
                        .listRowBackground(Color.clear)
                    }
                }

                // Chapters
                Section {
                    ForEach(dataService.chapters) { chapter in
                        NavigationLink(value: ChapterPlace(chapter: chapter.chapterNumber, verse: nil)) {
                            ChapterRowView(chapter: chapter, theme: theme, fontSize: settings.scaledFontSize, defaultLanguage: settings.defaultLanguage)
                        }
                        .accessibilityIdentifier("chapter.row.\(chapter.chapterNumber)")     // for the UI tests
                        .listRowBackground(theme.backgroundColor)
                    }
                }
            }
        }
        .listStyle(.plain)
        .background(theme.backgroundColor)
        .scrollContentBackground(.hidden)
        .searchable(text: $searchText, isPresented: $searchPresented, prompt: "Search verses...")
        // Leaving Home with search open and fewer than two letters typed (a row, or a bar button on iPad) closes
        // it, so Home comes back as it was, with its bar buttons. On an iPhone, iOS hides them while searching.
        // A search the reader typed stays, with its results, for coming back from a verse (#728). This looks at
        // the typed text, not the delayed copy, so a quick tap within the 300 ms delay is judged the same way.
        .onDisappear {
            if searchText.trimmingCharacters(in: .whitespaces).count < 2 {
                searchPresented = false
                searchText = ""
                debouncedSearchText = ""
            }
        }
        .task(id: searchText) {
            do {
                try await Task.sleep(for: .milliseconds(300))
                debouncedSearchText = searchText
            } catch {
                // Task cancelled — user kept typing, ignore
            }
        }
        .toolbarBackground(theme.backgroundColor, for: .navigationBar)
        .toolbarBackground(.visible, for: .navigationBar)
        #if DEBUG
        .task {
            // Test aid: "-GVContinue" taps Continue Reading once the data is loaded.
            if ProcessInfo.processInfo.arguments.contains("-GVContinue"), navigationPath.isEmpty {
                try? await Task.sleep(for: .seconds(1))
                continueReading()
            }
        }
        #endif
        .toolbar {
            ToolbarItem(placement: .navigationBarLeading) {
                NavigationLink(value: "help") {
                    Image(systemName: "questionmark.circle")
                        .foregroundStyle(theme.accentColor)
                }
                .accessibilityLabel("Help")
            }
            ToolbarItem(placement: .navigationBarTrailing) {
                HStack(spacing: 16) {
                    NavigationLink(value: "favorites") {
                        Image(systemName: settings.favoriteVerseIds.isEmpty ? "heart" : "heart.fill")
                            .foregroundStyle(theme.accentColor)
                    }
                    .accessibilityLabel("Favorites")

                    NavigationLink(value: "settings") {
                        Image(systemName: "gearshape")
                            .foregroundStyle(theme.accentColor)
                    }
                    .accessibilityLabel("Settings")
                }
            }
        }
    }
}
