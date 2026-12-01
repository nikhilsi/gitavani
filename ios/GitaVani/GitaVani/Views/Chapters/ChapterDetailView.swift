import SwiftUI

/// The chapter's reading view (docs/reading-view-spec.md 4): the header, the translation menu, then every
/// verse top to bottom with one translation. Tapping a verse opens the verse screen. The player at the
/// bottom plays the chapter and highlights the verse being recited (spec 5).
struct ChapterDetailView: View {
    let chapterNumber: Int
    let dataService: GitaDataService
    let themeManager: ThemeManager
    let settings: AppSettings
    let readingProgress: ReadingProgress
    let chapterPlayer: ChapterPlayer
    @Binding var navigationPath: NavigationPath

    @AppStorage("followAlong") private var follow = true
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var theme: AppTheme { themeManager.currentTheme }

    private static let headerId = "header"

    @State private var showSummary = false
    @State private var searchText = ""
    @State private var debouncedSearchText = ""
    @State private var searchPresented = false
    /// The verse (or "header") at the top of the screen. Read for the place, set to restore it (spec 4.1).
    @State private var top: String?
    @State private var topBeforeSearch: String?
    @State private var appeared = false
    /// The verse tapped open, so coming back scrolls only if the verse screen moved on (spec 4.4).
    @State private var openedVerseId: String?
    /// Continue Reading's verse. A scroll view ignores a starting position, so it's set once laid out.
    private let initialTop: String?

    init(chapterNumber: Int, initialVerse: Int?, dataService: GitaDataService, themeManager: ThemeManager,
         settings: AppSettings, readingProgress: ReadingProgress, chapterPlayer: ChapterPlayer,
         navigationPath: Binding<NavigationPath>) {
        self.chapterNumber = chapterNumber
        self.dataService = dataService
        self.themeManager = themeManager
        self.settings = settings
        self.readingProgress = readingProgress
        self.chapterPlayer = chapterPlayer
        _navigationPath = navigationPath
        initialTop = initialVerse.map { "BG\(chapterNumber).\($0)" }
    }

    private var chapter: Chapter? { dataService.chapter(number: chapterNumber) }

    private var chapterVerses: [Verse] { dataService.verses(forChapter: chapterNumber) }

    private var language: String { ReadingLogic.normalized(settings.defaultLanguage) }

    private var preferred: String {
        language == "hindi" ? settings.preferredHindiAuthor : settings.preferredEnglishAuthor
    }

    private func shown(_ verse: Verse) -> ReadingLogic.Shown? {
        let entries = verse.translations.map {
            ReadingLogic.Entry(author: $0.author, language: $0.language.rawValue, text: $0.text)
        }
        return ReadingLogic.shown(entries, chapter: verse.chapter, verse: verse.verse, language: language, preferred: preferred)
    }

    private var isSearching: Bool { searchPresented && ReadingLogic.isSearching(debouncedSearchText) }

    // MARK: - Player state (spec 5.1, 5.2)

    private var verseIds: [String] { chapterVerses.map(\.id) }

    private var isLoaded: Bool { chapterPlayer.isLoaded(chapter: chapterNumber) }

    private var isPlaying: Bool { isLoaded && chapterPlayer.isPlaying }

    /// Where Play starts when nothing is loaded: verse 1 after the chapter played to its end, else the verse
    /// at the top of the screen.
    private var startIndex: Int {
        chapterPlayer.endedChapter == chapterNumber ? 0 : ReadingLogic.startIndex(top: top, verseIds: verseIds)
    }

    /// "Verse 47 of 72": the verse playing or paused, else the one Play starts from.
    private var positionText: String {
        let index = (isLoaded ? chapterPlayer.position : nil) ?? startIndex
        let number = chapterVerses.indices.contains(index) ? chapterVerses[index].verse : index + 1
        return "Verse \(number) of \(chapterVerses.count)"
    }

    /// English default: transliteration title, Hindi meaning subtitle.
    /// Hindi default: Sanskrit name title, English meaning subtitle.
    private var chapterTitle: String {
        guard let chapter else { return "" }
        return settings.defaultLanguage == "hindi" ? chapter.name : chapter.transliteration
    }

    private var chapterSubtitle: String {
        guard let chapter else { return "" }
        return chapter.meaning.oppositeLanguage(settings.defaultLanguage)
    }

    var body: some View {
        let showTransliteration = settings.showTransliteration
        let rows: [(verse: Verse, shown: ReadingLogic.Shown?)] = chapterVerses.map { ($0, shown($0)) }
        // Search looks only at what the reader can see (spec 4.5).
        let listed = isSearching ? rows.filter { row in
            let texts = [row.verse.slok] + (showTransliteration ? [row.verse.transliteration] : []) + [row.shown?.text ?? ""]
            return ReadingLogic.matches(debouncedSearchText, in: texts)
        } : rows

        ScrollView {
            VStack(alignment: .leading, spacing: 0) {
                if !searchPresented {
                    header
                        .id(Self.headerId)
                }
                if isSearching && listed.isEmpty {
                    noResults
                }
                ForEach(listed, id: \.verse.id) { row in
                    verseRow(row.verse, shown: row.shown, showTransliteration: showTransliteration)
                }
            }
            .scrollTargetLayout()
            .padding(.horizontal, 6)
            .padding(.bottom, 24)
            .frame(maxWidth: 720)
            .frame(maxWidth: .infinity)
        }
        .scrollPosition(id: $top, anchor: .top)
        .background(theme.backgroundColor)
        .safeAreaInset(edge: .bottom) {
            if !searchPresented && !chapterVerses.isEmpty {
                PlayerBarView(
                    player: chapterPlayer,
                    positionText: positionText,
                    isPlaying: isPlaying,
                    canGoNext: ReadingLogic.nextIndex(current: (isLoaded ? chapterPlayer.position : nil) ?? startIndex,
                                                      count: chapterVerses.count) != nil,
                    theme: theme,
                    follow: $follow,
                    onPlay: playTapped,
                    onPrevious: { chapterPlayer.previous(chapter: chapterNumber, verseIds: verseIds, start: startIndex) },
                    onNext: { chapterPlayer.next(chapter: chapterNumber, verseIds: verseIds, start: startIndex) }
                )
            }
        }
        .searchable(text: $searchText, isPresented: $searchPresented, placement: .navigationBarDrawer(displayMode: .always),
                    prompt: "Search this chapter...")
        .task(id: searchText) {
            do {
                try await Task.sleep(for: .milliseconds(300))
                debouncedSearchText = searchText
            } catch {}
        }
        .onChange(of: searchPresented) { _, presented in
            if presented {
                topBeforeSearch = top
                chapterPlayer.unload()      // search stops playback (spec 4.5)
            } else {
                debouncedSearchText = ""
                let back = topBeforeSearch
                // After the header comes back: return to the verse the reader was on (spec 4.5).
                Task { @MainActor in top = back }
            }
        }
        .onChange(of: top) { _, id in
            if !isPlaying { savePlace(id) }      // while playing, the verse being recited is the place
        }
        .onChange(of: chapterPlayer.verseId) { _, id in recitedVerseChanged(id) }
        .onAppear { appear() }
        .onDisappear { chapterPlayer.unload() }     // leaving the chapter in any direction stops it (spec 5.8)
        #if DEBUG
        .task { await runDebugAids() }
        #endif
        .navigationTitle("Chapter \(chapterNumber)")
        .navigationBarTitleDisplayMode(.inline)
        .toolbarBackground(theme.backgroundColor, for: .navigationBar)
        .toolbarBackground(.visible, for: .navigationBar)
        .toolbar {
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

    // MARK: - Place (spec 4.4, 4.6)

    /// The verse at the top is the reader's place, with screen "chapter". The header and search save nothing.
    private func savePlace(_ id: String?) {
        guard !searchPresented, let id, id != Self.headerId, let verse = dataService.verse(id: id) else { return }
        readingProgress.update(chapter: verse.chapter, verse: verse.verse, screen: .chapter)
    }

    private func appear() {
        guard appeared else {
            appeared = true
            if let initialTop {
                Task { @MainActor in top = initialTop }
            }
            return
        }
        // Back from the verse screen, Settings or Favorites: the reader is in this chapter again.
        if let opened = openedVerseId {
            openedVerseId = nil
            if readingProgress.lastReadChapter == chapterNumber {
                let id = "BG\(chapterNumber).\(readingProgress.lastReadVerse)"
                if id != opened {
                    top = id        // the verse screen moved on: follow it (savePlace runs on the change)
                } else {
                    readingProgress.update(chapter: chapterNumber, verse: readingProgress.lastReadVerse, screen: .chapter)
                }
                return
            }
        }
        savePlace(top)
    }

    private func open(_ verse: Verse) {
        openedVerseId = verse.id
        navigationPath.append(verse.id)
    }

    // MARK: - Player (spec 5)

    private func playTapped() {
        if isPlaying {
            chapterPlayer.pause()
        } else {
            chapterPlayer.play(chapter: chapterNumber, verseIds: verseIds, from: startIndex)
        }
    }

    private func playFrom(_ verse: Verse) {
        guard let index = verseIds.firstIndex(of: verse.id) else { return }
        chapterPlayer.start(chapter: chapterNumber, verseIds: verseIds, at: index)
    }

    /// The verse being recited (or paused, or stepped to) changed: it's the reader's place, and Follow puts
    /// it at the top of the screen (spec 4.6, 5.4).
    private func recitedVerseChanged(_ id: String?) {
        guard isLoaded, let id, let verse = dataService.verse(id: id) else { return }
        readingProgress.update(chapter: verse.chapter, verse: verse.verse, screen: .chapter)
        guard follow, !searchPresented else { return }
        withAnimation(reduceMotion ? nil : .easeInOut(duration: 0.35)) { top = id }
    }

    #if DEBUG
    /// Test aids for the simulator, which can't be tapped from a script. Once per launch:
    /// "-GVSearch <text>" opens search with that text, "-GVScrollTo BG2.30" scrolls as a reader would,
    /// "-GVTapVerse BG2.47" taps a verse open.
    private static var debugAidsDone = false

    private func runDebugAids() async {
        guard !Self.debugAidsDone else { return }
        Self.debugAidsDone = true
        let args = ProcessInfo.processInfo.arguments
        func value(_ flag: String) -> String? {
            args.firstIndex(of: flag).flatMap { $0 + 1 < args.count ? args[$0 + 1] : nil }
        }
        try? await Task.sleep(for: .seconds(1))
        if args.contains("-GVPlay") && args.contains("-GVSearch") {
            playTapped()
            try? await Task.sleep(for: .seconds(2))
        }
        if let text = value("-GVSearch") {
            searchPresented = true
            searchText = text
        }
        if let id = value("-GVScrollTo") { top = id }
        if let id = value("-GVTapVerse"), let verse = dataService.verse(id: id) {
            try? await Task.sleep(for: .seconds(1))
            open(verse)
        }
        // "-GVPlay" presses Play. "-GVPlayerNext 2" presses Next twice after that.
        if args.contains("-GVPlay") && !args.contains("-GVSearch") { playTapped() }
        if let count = value("-GVPlayerNext").flatMap(Int.init) {
            for _ in 0..<count {
                try? await Task.sleep(for: .milliseconds(600))
                chapterPlayer.next(chapter: chapterNumber, verseIds: verseIds, start: startIndex)
            }
        }
    }
    #endif

    // MARK: - Views

    private var header: some View {
        VStack(alignment: .leading, spacing: 8) {
            if let chapter {
                Text(chapterTitle)
                    .font(.system(size: settings.scaledFontSize + 2, weight: .semibold))
                    .foregroundStyle(theme.primaryTextColor)

                Text(chapterSubtitle)
                    .font(.system(size: settings.scaledFontSize - 2))
                    .foregroundStyle(theme.secondaryTextColor)

                Text(chapter.summary.forLanguage(settings.defaultLanguage))
                    .font(.system(size: settings.scaledFontSize))
                    .foregroundStyle(theme.primaryTextColor)
                    .lineLimit(showSummary ? nil : 3)
                    .padding(.top, 4)

                Button {
                    withAnimation { showSummary.toggle() }
                } label: {
                    Text(showSummary ? "Show less" : "Read more...")
                        .font(.system(size: settings.scaledFontSize - 4))
                        .foregroundStyle(theme.highlightBarColor)
                        .frame(minHeight: 44, alignment: .leading)
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
            }

            translationMenu

            Divider()
                .background(theme.secondaryTextColor.opacity(0.3))
        }
        .padding(.horizontal, 14)
        .padding(.top, 12)
    }

    /// One tap sets the language and the translator (spec 4.3).
    private var translationMenu: some View {
        let current = ReadingLogic.translator(language: language, preferred: preferred)
        let title = "\(language == "hindi" ? "Hindi" : "English") · \(current)"
        return Menu {
            Section("English") {
                ForEach(ReadingLogic.englishTranslators, id: \.self) { name in
                    translatorButton(name, language: "english", current: current)
                }
            }
            Section("Hindi") {
                ForEach(ReadingLogic.hindiTranslators, id: \.self) { name in
                    translatorButton(name, language: "hindi", current: current)
                }
            }
        } label: {
            HStack(spacing: 6) {
                Text(title)
                    .font(.system(size: settings.scaledFontSize - 3))
                    .multilineTextAlignment(.leading)
                Image(systemName: "chevron.down")
                    .font(.system(size: max(settings.scaledFontSize - 7, 10), weight: .semibold))
            }
            .foregroundStyle(theme.secondaryTextColor)
            .frame(minHeight: 44, alignment: .leading)
            .contentShape(Rectangle())
        }
        .accessibilityLabel("Translation")
        .accessibilityValue(title)
        .accessibilityHint("Choose a translator.")
    }

    private func translatorButton(_ name: String, language lang: String, current: String) -> some View {
        Button {
            settings.defaultLanguage = lang
            if lang == "hindi" {
                settings.preferredHindiAuthor = name
            } else {
                settings.preferredEnglishAuthor = name
            }
        } label: {
            if lang == language && name == current {
                Label(name, systemImage: "checkmark")
            } else {
                Text(name)
            }
        }
    }

    private func verseRow(_ verse: Verse, shown: ReadingLogic.Shown?, showTransliteration: Bool) -> some View {
        let isCurrent = isLoaded && chapterPlayer.verseId == verse.id
        let view = ReadingVerseView(verse: verse, shown: shown, showTransliteration: showTransliteration,
                                    isCurrent: isCurrent, theme: theme, fontSize: settings.scaledFontSize)
        return VStack(spacing: 0) {
            Button { open(verse) } label: { view }
                .buttonStyle(.plain)
                .contextMenu {
                    Button { playFrom(verse) } label: { Label("Play from This Verse", systemImage: "play") }
                }
                .accessibilityElement(children: .ignore)
                .accessibilityLabel(view.spokenText)
                .accessibilityHint("Opens the verse.")
                .accessibilityAddTraits(isCurrent ? [.isButton, .isSelected] : .isButton)
                .accessibilityAction(named: "Play from This Verse") { playFrom(verse) }
            Divider()
                .background(theme.secondaryTextColor.opacity(0.3))
                .padding(.horizontal, 14)
        }
    }

    private var noResults: some View {
        VStack(spacing: 12) {
            Image(systemName: "magnifyingglass")
                .font(.system(size: 36))
                .foregroundStyle(theme.secondaryTextColor.opacity(0.5))
            Text("No results in this chapter")
                .font(.subheadline)
                .foregroundStyle(theme.secondaryTextColor)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 40)
    }
}
