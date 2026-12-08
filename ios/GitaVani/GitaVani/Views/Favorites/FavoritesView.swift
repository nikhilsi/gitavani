import SwiftUI

enum FavoritesSortOrder: String, CaseIterable {
    case recent = "Recent"
    case chapter = "Chapter Order"
}

struct FavoritesView: View {
    let dataService: GitaDataService
    let themeManager: ThemeManager
    let settings: AppSettings

    @State private var sortOrder: FavoritesSortOrder = .recent

    var theme: AppTheme { themeManager.currentTheme }

    private var favoriteVerses: [Verse] {
        let verses = settings.favoriteVerseIds.compactMap { dataService.verse(id: $0) }
        switch sortOrder {
        case .recent:
            return verses
        case .chapter:
            return verses.sorted { ($0.chapter, $0.verse) < ($1.chapter, $1.verse) }
        }
    }

    /// The reading view's translation for the verse (the chosen translator or the default, without the
    /// verse's own number), cut to 120 characters. Before 1.2 it took the first translation in the data.
    private func translationSnippet(for verse: Verse) -> String {
        let lang = ReadingLogic.normalized(settings.defaultLanguage)
        let preferred = lang == "hindi" ? settings.preferredHindiAuthor : settings.preferredEnglishAuthor
        let entries = verse.translations.map {
            ReadingLogic.Entry(author: $0.author, language: $0.language.rawValue, text: $0.text)
        }
        guard let text = ReadingLogic.shown(entries, chapter: verse.chapter, verse: verse.verse, language: lang,
                                            preferred: preferred)?.text else { return "" }
        return text.count > 120 ? String(text.prefix(120)) + "..." : text
    }

    var body: some View {
        Group {
            if settings.favoriteVerseIds.isEmpty {
                VStack(spacing: 16) {
                    Image(systemName: "heart")
                        .font(.system(size: 48))
                        .foregroundStyle(theme.secondaryTextColor)

                    Text("No Favorites Yet")
                        .font(.headline)
                        .foregroundStyle(theme.primaryTextColor)

                    Text("Tap the heart icon on any verse to save it here.")
                        .font(.subheadline)
                        .foregroundStyle(theme.secondaryTextColor)
                        .multilineTextAlignment(.center)
                        .padding(.horizontal, 40)
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
            } else {
                List {
                    // Sort toggle
                    Section {
                        HStack(spacing: 0) {
                            ForEach(FavoritesSortOrder.allCases, id: \.self) { order in
                                Button {
                                    withAnimation(.easeInOut(duration: 0.2)) {
                                        sortOrder = order
                                    }
                                } label: {
                                    Text(order.rawValue)
                                        .font(.subheadline)
                                        .fontWeight(sortOrder == order ? .semibold : .regular)
                                        .frame(maxWidth: .infinity, minHeight: 44)   // a 44-point target (#728)
                                        .contentShape(Rectangle())
                                        .background(sortOrder == order ? theme.accentColor : Color.clear)
                                        .foregroundStyle(sortOrder == order ? theme.textOnAccentColor : theme.secondaryTextColor)
                                }
                                .buttonStyle(.plain)
                            }
                        }
                        .background(theme.cardBackgroundColor)
                        .cornerRadius(8)
                        .listRowBackground(Color.clear)
                        .listRowSeparator(.hidden)
                    }

                    // Verse list
                    Section {
                        ForEach(favoriteVerses) { verse in
                            NavigationLink(value: verse.id) {
                                VStack(alignment: .leading, spacing: 6) {
                                    HStack {
                                        Text("Chapter \(verse.chapter), Verse \(verse.verse)")
                                            .font(.caption)
                                            .foregroundStyle(theme.accentColor)

                                        Spacer()

                                        Button {
                                            settings.toggleFavorite(verse.id)
                                        } label: {
                                            // The theme's red, which the contrast check covers (the system red read
                                            // 3.0:1 on Parchment), on a 44-point target with a spoken label (#728).
                                            Image(systemName: "heart.fill")
                                                .foregroundStyle(theme.slippedColor)
                                                .font(.body)
                                                .frame(minWidth: 44, minHeight: 44)
                                                .contentShape(Rectangle())
                                        }
                                        .buttonStyle(.plain)
                                        .accessibilityLabel("Remove from favorites")
                                    }

                                    Text(verse.slok.components(separatedBy: "\n").first ?? "")
                                        .font(.system(size: settings.scaledFontSize - 2))
                                        .foregroundStyle(theme.primaryTextColor)
                                        .lineLimit(1)
                                        .accessibilityIdentifier("favorite.preview")     // a preview, cut short on purpose (UI tests)

                                    Text(translationSnippet(for: verse))
                                        .font(.system(size: settings.scaledFontSize - 4))
                                        .foregroundStyle(theme.secondaryTextColor)
                                        .lineLimit(2)
                                        .accessibilityIdentifier("favorite.preview")     // a preview, cut short on purpose (UI tests)
                                        .lineSpacing(2)
                                }
                                .padding(.vertical, 4)
                            }
                            .listRowBackground(theme.backgroundColor)
                        }
                    }
                }
                .listStyle(.plain)
                .scrollContentBackground(.hidden)
            }
        }
        .background(theme.backgroundColor)
        .navigationTitle("Favorites")
        .navigationBarTitleDisplayMode(.inline)
        .toolbarBackground(theme.backgroundColor, for: .navigationBar)
        .toolbarBackground(.visible, for: .navigationBar)
    }
}
