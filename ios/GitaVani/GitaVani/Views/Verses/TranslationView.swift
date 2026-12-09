import SwiftUI

struct TranslationView: View {
    let translations: [Translation]
    let theme: AppTheme
    let fontSize: Double
    let settings: AppSettings

    @State private var selectedLanguage: Language = .english
    @State private var selectedAuthor: String = ""

    private var filteredTranslations: [Translation] {
        translations.filter { $0.language == selectedLanguage }
    }

    private var availableAuthors: [String] {
        Array(Set(filteredTranslations.map(\.author))).sorted()
    }

    private var currentTranslation: Translation? {
        filteredTranslations.first { $0.author == selectedAuthor }
            ?? filteredTranslations.first
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            // Language toggle
            HStack(spacing: 0) {
                languageButton(.english, label: "English")
                languageButton(.hindi, label: "Hindi")
            }
            .background(theme.cardBackgroundColor)
            .cornerRadius(8)

            // Author picker
            if availableAuthors.count > 1 {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        ForEach(availableAuthors, id: \.self) { author in
                            Button {
                                selectedAuthor = author
                                saveAuthorPreference()
                            } label: {
                                Text(author)
                                    .font(.caption)
                                    .padding(.horizontal, 10)
                                    .padding(.vertical, 6)
                                    .background(selectedAuthor == author ? theme.accentColor : theme.cardBackgroundColor)
                                    .foregroundStyle(selectedAuthor == author ? theme.textOnAccentColor : theme.secondaryTextColor)
                                    .cornerRadius(16)
                                    .frame(minHeight: 44)            // a 44-point target; the chip itself looks the same (#728)
                                    .contentShape(Rectangle())
                            }
                            .buttonStyle(.plain)
                        }
                    }
                }
            }

            // Translation text
            if let translation = currentTranslation {
                Text(translation.text)
                    .font(.system(size: fontSize))
                    .foregroundStyle(theme.primaryTextColor)
                    .lineSpacing(4)

                Text(translation.author)
                    .font(.caption)
                    .foregroundStyle(theme.secondaryTextColor)
            }
        }
        .onAppear { setupDefaults() }
        .onChange(of: selectedLanguage) { _, _ in pickPreferredAuthor() }
    }

    private func languageButton(_ language: Language, label: String) -> some View {
        Button {
            withAnimation(.easeInOut(duration: 0.2)) {
                selectedLanguage = language
            }
        } label: {
            Text(label)
                .font(.subheadline)
                .fontWeight(selectedLanguage == language ? .semibold : .regular)
                .frame(maxWidth: .infinity, minHeight: 44)   // a 44-point target (#728)
                .contentShape(Rectangle())
                .background(selectedLanguage == language ? theme.accentColor : Color.clear)
                .foregroundStyle(selectedLanguage == language ? theme.textOnAccentColor : theme.secondaryTextColor)
        }
        .buttonStyle(.plain)
        .accessibilityIdentifier("translation.language.\(language.rawValue)")   // for the UI tests (SweepReviewed.swift)
    }

    private func setupDefaults() {
        selectedLanguage = settings.defaultLanguage == "hindi" ? .hindi : .english
        pickPreferredAuthor()
    }

    /// The saved translator, else the default (Prabhupada, Tejomayananda), else the first alphabetically.
    /// Before 1.2 an empty key took the first alphabetically, which in Hindi was Sri Shankaracharya's
    /// commentary-length text (docs/reading-view-spec.md 4.2).
    private func pickPreferredAuthor() {
        let preferred = selectedLanguage == .hindi ? settings.preferredHindiAuthor : settings.preferredEnglishAuthor
        selectedAuthor = ReadingLogic.verseScreenAuthor(available: availableAuthors, language: selectedLanguage.rawValue,
                                                        preferred: preferred)
    }

    private func saveAuthorPreference() {
        if selectedLanguage == .hindi {
            settings.preferredHindiAuthor = selectedAuthor
        } else {
            settings.preferredEnglishAuthor = selectedAuthor
        }
    }
}
