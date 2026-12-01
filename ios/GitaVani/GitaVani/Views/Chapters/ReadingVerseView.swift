import SwiftUI

/// One verse in the reading view (docs/reading-view-spec.md 4.1, 5.3): its number, the Sanskrit, the Roman
/// letters when they're on, and one translation. The verse being recited gets the highlight and a bar in the
/// margin, so it never relies on color alone. It takes plain values, never the player.
struct ReadingVerseView: View {
    let verse: Verse
    let shown: ReadingLogic.Shown?
    let showTransliteration: Bool
    let isCurrent: Bool
    let theme: AppTheme
    let fontSize: Double

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack(spacing: 4) {
                Text("Verse \(verse.verse)")
                    .font(.system(size: fontSize - 2, weight: .semibold))
                Image(systemName: "chevron.right")
                    .font(.system(size: max(fontSize - 6, 10), weight: .semibold))
            }
            // Bar color on the background, primary on the highlight: both pass 4.5:1 (spec 5.3).
            .foregroundStyle(isCurrent ? theme.primaryTextColor : theme.highlightBarColor)

            Text(verse.slok)
                .font(.system(size: fontSize + 2))
                .foregroundStyle(theme.primaryTextColor)
                .lineSpacing(6)

            if showTransliteration {
                Text(verse.transliteration)
                    .font(.system(size: fontSize - 2))
                    .italic()
                    .foregroundStyle(theme.secondaryTextColor)
                    .lineSpacing(4)
            }

            if let shown {
                Text(shown.text)
                    .font(.system(size: fontSize))
                    .foregroundStyle(theme.primaryTextColor)
                    .lineSpacing(4)
                if let caption {
                    Text(caption)
                        .font(.system(size: max(fontSize - 5, 11)))
                        .foregroundStyle(theme.secondaryTextColor)
                }
            }
        }
        .multilineTextAlignment(.leading)
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal, 14)
        .padding(.vertical, 14)
        .background(RoundedRectangle(cornerRadius: 10).fill(isCurrent ? theme.highlightColor : Color.clear))
        .overlay(alignment: .leading) {
            if isCurrent {
                RoundedRectangle(cornerRadius: 2)
                    .fill(theme.highlightBarColor)
                    .frame(width: 4)
                    .padding(.vertical, 8)
            }
        }
        .contentShape(Rectangle())
    }

    /// Names the author when the verse shows someone other than the translator in the header (spec 4.2).
    var caption: String? {
        switch shown?.caption {
        case .translator(let author): "Translation: \(author)"
        case .english(let author): "English: \(author)"
        case .inHeader, nil: nil
        }
    }

    /// VoiceOver (spec 9): the number, the translation, then the Sanskrit. The Roman letters are left out,
    /// since an English voice garbles them.
    var spokenText: String {
        ["Verse \(verse.verse)", shown?.text, caption, verse.slok].compactMap { $0 }.joined(separator: ". ")
    }
}
