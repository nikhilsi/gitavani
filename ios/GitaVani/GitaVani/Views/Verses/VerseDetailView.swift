import SwiftUI

struct VerseDetailView: View {
    let initialVerseId: String
    let dataService: GitaDataService
    let themeManager: ThemeManager
    let settings: AppSettings
    let readingProgress: ReadingProgress
    let audioService: AudioService
    let learnProgress: LearnProgress

    @State private var currentVerseId: String = ""
    @State private var showShareSheet = false
    @State private var showLesson = false
    @State private var deviceCanLearn = false
    #if DEBUG
    @State private var debugLessonOpened = false
    @State private var debugStepped = false
    #endif

    var theme: AppTheme { themeManager.currentTheme }

    private var allVerses: [Verse] { dataService.verses }

    private var currentIndex: Int? {
        allVerses.firstIndex { $0.id == currentVerseId }
    }

    private var verse: Verse? {
        guard let index = currentIndex else { return nil }
        return allVerses[index]
    }

    private var hasPrevious: Bool {
        guard let index = currentIndex else { return false }
        return index > 0
    }

    private var hasNext: Bool {
        guard let index = currentIndex else { return false }
        return index < allVerses.count - 1
    }

    var body: some View {
        Group {
            if let verse {
                VStack(spacing: 0) {
                    ScrollViewReader { proxy in
                    ScrollView {
                        VStack(alignment: .leading, spacing: 20) {
                            // Verse header
                            Text("Chapter \(verse.chapter), Verse \(verse.verse)")
                                .font(.subheadline)
                                .foregroundStyle(theme.secondaryTextColor)

                            // Sanskrit shlok
                            ShlokView(
                                slok: verse.slok,
                                transliteration: verse.transliteration,
                                showTransliteration: settings.showTransliteration,
                                theme: theme,
                                fontSize: settings.scaledFontSize
                            )

                            // Action bar: with words when all of them fit at full size, else icons only (#728).
                            ViewThatFits(in: .horizontal) {
                                actionBar(showWords: true)
                                actionBar(showWords: false)
                            }

                            // Word by word meanings
                            if let words = dataService.words(forVerse: currentVerseId) {
                                WordByWordView(
                                    words: words,
                                    theme: theme,
                                    fontSize: settings.scaledFontSize,
                                    settings: settings
                                )
                                .id("words-\(currentVerseId)")
                            }

                            // Translation
                            TranslationView(
                                translations: verse.translations,
                                theme: theme,
                                fontSize: settings.scaledFontSize,
                                settings: settings
                            )
                            .id(currentVerseId)

                            Divider()
                                .background(theme.secondaryTextColor.opacity(0.3))

                            // Commentary
                            CommentaryView(
                                commentaries: verse.commentaries,
                                theme: theme,
                                fontSize: settings.scaledFontSize,
                                settings: settings
                            )
                            .id("commentary-\(currentVerseId)")
                        }
                        .padding()
                    }
                    #if DEBUG
                    .task {
                        // Screenshot aid: "-GVScrollToCommentary" shows the commentary at the top.
                        guard ProcessInfo.processInfo.arguments.contains("-GVScrollToCommentary") else { return }
                        try? await Task.sleep(for: .milliseconds(800))
                        proxy.scrollTo("commentary-\(currentVerseId)", anchor: .top)
                    }
                    #endif
                    }

                    Divider()
                        .background(theme.secondaryTextColor.opacity(0.3))

                    VerseNavigationView(
                        hasPrevious: hasPrevious,
                        hasNext: hasNext,
                        theme: theme,
                        onPrevious: goToPrevious,
                        onNext: goToNext
                    )
                    .background(theme.backgroundColor)
                }
                .background(theme.backgroundColor)
                .gesture(
                    DragGesture(minimumDistance: 50)
                        .onEnded { value in
                            if value.translation.width > 50 && hasPrevious {
                                goToPrevious()
                            } else if value.translation.width < -50 && hasNext {
                                goToNext()
                            }
                        }
                )
                .onChange(of: currentVerseId) { _, newId in
                    if let v = dataService.verse(id: newId) {
                        readingProgress.update(chapter: v.chapter, verse: v.verse, screen: .verse)
                    }
                }
            } else {
                Text("Verse not found")
                    .foregroundStyle(theme.secondaryTextColor)
            }
        }
        .navigationBarTitleDisplayMode(.inline)
        .toolbarBackground(theme.backgroundColor, for: .navigationBar)
        .toolbarBackground(.visible, for: .navigationBar)
        .toolbar {
            ToolbarItem(placement: .navigationBarTrailing) {
                NavigationLink(value: "settings") {
                    Image(systemName: "gearshape")
                        .foregroundStyle(theme.accentColor)
                }
                .accessibilityLabel("Settings")
            }
        }
        .onAppear {
            if currentVerseId.isEmpty {
                currentVerseId = initialVerseId
            }
            if let v = verse {
                readingProgress.update(chapter: v.chapter, verse: v.verse, screen: .verse)
            }
        }
        .onDisappear {
            // Covering this screen with the lesson also counts as disappearing. The lesson runs its own
            // audio. Leave it alone (the Learn button already stopped the verse).
            if !showLesson { audioService.stop() }
        }
        .task {
            if #available(iOS 27.0, *) { deviceCanLearn = await ChantListener.deviceCanLearn() }
            #if DEBUG
            // Test aid: "-GVNextVerses 3" moves on three verses, as three swipes would.
            let args = ProcessInfo.processInfo.arguments
            if let i = args.firstIndex(of: "-GVNextVerses"), i + 1 < args.count, let count = Int(args[i + 1]),
               !debugStepped {
                debugStepped = true
                for _ in 0..<count {
                    try? await Task.sleep(for: .milliseconds(400))
                    goToNext()
                }
            }
            // Screenshot aid: "-GVOpenVerse BG4.7 -GVOpenLesson" opens the lesson straight away.
            if deviceCanLearn, !debugLessonOpened, ProcessInfo.processInfo.arguments.contains("-GVOpenLesson") {
                debugLessonOpened = true
                showLesson = true
            }
            #endif
        }
        .fullScreenCover(isPresented: $showLesson) {
            if #available(iOS 27.0, *), let words = dataService.words(forVerse: currentVerseId) {
                LessonView(
                    model: LessonModel(verseId: currentVerseId, words: words, audio: audioService, progress: learnProgress),
                    theme: theme,
                    fontSize: settings.scaledFontSize,
                    onClose: { showLesson = false }
                )
            }
        }
        .sheet(isPresented: $showShareSheet) {
            if let verse {
                let translation = currentTranslation(for: verse)
                let shareImage = renderShareCard(verse: verse, translation: translation)
                let shareText = buildShareText(verse: verse, translation: translation)
                ShareSheetView(items: shareImage.map { [$0 as Any] } ?? [shareText])
            }
        }
    }

    /// The buttons under the verse: Play, Romanize, Save, Share and Learn, in equal widths.
    private func actionBar(showWords: Bool) -> some View {
        EqualWidthRow {
            Button {
                audioService.play(verseId: currentVerseId)
            } label: {
                actionLabel(icon: audioService.currentVerseId == currentVerseId && audioService.isPlaying ? "speaker.wave.2.fill" : "speaker.wave.2", text: audioService.currentVerseId == currentVerseId && audioService.isPlaying ? "Pause" : "Play", color: theme.accentColor, showWords: showWords)
            }
            .accessibilityLabel(audioService.currentVerseId == currentVerseId && audioService.isPlaying ? "Pause audio" : "Play audio")

            Button {
                settings.showTransliteration.toggle()
            } label: {
                actionLabel(icon: settings.showTransliteration ? "character.book.closed.fill" : "character.book.closed", text: "Romanize", color: theme.accentColor, showWords: showWords)
            }
            .accessibilityLabel(settings.showTransliteration ? "Hide transliteration" : "Show transliteration")

            Button {
                settings.toggleFavorite(currentVerseId)
            } label: {
                actionLabel(icon: settings.isFavorite(currentVerseId) ? "heart.fill" : "heart", text: settings.isFavorite(currentVerseId) ? "Saved" : "Save", color: settings.isFavorite(currentVerseId) ? theme.slippedColor : theme.accentColor, showWords: showWords)
            }
            .accessibilityLabel(settings.isFavorite(currentVerseId) ? "Remove from favorites" : "Add to favorites")

            Button {
                showShareSheet = true
            } label: {
                actionLabel(icon: "square.and.arrow.up", text: "Share", color: theme.accentColor, showWords: showWords)
            }
            .accessibilityLabel("Share verse")

            if deviceCanLearn, dataService.words(forVerse: currentVerseId)?.learn == true {
                learnButton(showWords: showWords)
            }
        }
    }

    /// One button's look in the action bar under the verse. The icon and the word grow with the text size, and
    /// the box grows with them. The word is one size up from the smallest text style it used before. Without its
    /// word, a button keeps its spoken label ("Romanize" was cut to "Roma..." at large sizes, #728).
    private func actionLabel(icon: String, text: String, color: Color, showWords: Bool) -> some View {
        VStack(spacing: 4) {
            Image(systemName: icon)
                .font(.title3)
            if showWords {
                Text(text)
                    .font(.caption)
                    .lineLimit(1)
                    .minimumScaleFactor(0.9)        // a hair of give, so rounding never cuts the last letter
                    .padding(.horizontal, 4)        // room so a word never fills its button edge to edge
            }
        }
        .foregroundStyle(color)
        .frame(maxWidth: .infinity)
        .frame(minHeight: 52)
        .contentShape(Rectangle())
    }

    /// Learn (spec 6.1, 6.6): the label shows the verse's progress.
    private func learnButton(showWords: Bool) -> some View {
        let status = learnProgress.status(currentVerseId)
        return Button {
            audioService.stop()
            showLesson = true
        } label: {
            actionLabel(icon: status == .learned ? "graduationcap.fill" : "graduationcap", text: status == .learned ? "Learned" : status == .learning ? "Learning" : "Learn", color: theme.accentColor, showWords: showWords)
        }
        .accessibilityLabel("Learn to chant this verse")
        .accessibilityValue(status == .learned ? "Learned" : status == .learning ? "Learning" : "New")
    }

    /// The share card's translation: the same translator the verse screen starts on (breaker B11).
    private func currentTranslation(for verse: Verse) -> Translation? {
        let lang: Language = settings.defaultLanguage == "hindi" ? .hindi : .english
        let preferredAuthor = lang == .hindi ? settings.preferredHindiAuthor : settings.preferredEnglishAuthor
        let inLanguage = verse.translations.filter { $0.language == lang }
        let author = ReadingLogic.verseScreenAuthor(available: inLanguage.map(\.author), language: lang.rawValue,
                                                    preferred: preferredAuthor)
        return inLanguage.first { $0.author == author } ?? inLanguage.first
    }

    private func buildShareText(verse: Verse, translation: Translation?) -> String {
        var text = "Bhagavad Gita, Chapter \(verse.chapter), Verse \(verse.verse)\n\n"
        text += verse.slok + "\n"
        if settings.showTransliteration {
            text += "\n" + verse.transliteration + "\n"
        }
        if let translation {
            text += "\n\"\(translation.text)\"\n\(translation.author)\n"
        }
        text += "\nShared via GitaVani"
        return text
    }

    @MainActor
    private func renderShareCard(verse: Verse, translation: Translation?) -> UIImage? {
        let cardView = ShareCardView(
            verse: verse,
            translation: translation,
            showTransliteration: settings.showTransliteration,
            theme: theme
        )
        let renderer = ImageRenderer(content: cardView)
        renderer.scale = 3.0
        return renderer.uiImage
    }

    private func goToPrevious() {
        guard let index = currentIndex, index > 0 else { return }
        audioService.stop()
        withAnimation(.easeInOut(duration: 0.2)) {
            currentVerseId = allVerses[index - 1].id
        }
    }

    private func goToNext() {
        guard let index = currentIndex, index < allVerses.count - 1 else { return }
        audioService.stop()
        withAnimation(.easeInOut(duration: 0.2)) {
            currentVerseId = allVerses[index + 1].id
        }
    }
}
