import SwiftUI

/// One verse in the reading view (docs/reading-view-spec.md 4.1, 5.3): its number, the Sanskrit, the Roman
/// letters when they're on, and one translation. The verse being recited gets the highlight and a bar in the
/// margin, so it never relies on color alone, and the word being recited is lit inside it (#688). It takes
/// plain values, never the player.
struct ReadingVerseView: View {
    let verse: Verse
    let shown: ReadingLogic.Shown?
    let showTransliteration: Bool
    let isCurrent: Bool
    /// The word being recited, on the verse being recited only.
    var litWord: ReadingLogic.WordPosition? = nil
    /// How many words each line has (chant_data.json), to find the lit word in the text shown.
    var lineWordCounts: [Int] = []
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

            Text(withLitWord(verse.slok))
                .font(.system(size: fontSize + 2))
                .foregroundStyle(theme.primaryTextColor)
                .lineSpacing(6)

            if showTransliteration {
                Text(withLitWord(verse.transliteration))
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

    /// The text with the word being recited drawn in the page's color on the bar's color, at least 4.5:1 in
    /// every theme (scripts/check_theme_contrast.py, as in AmritBani #673). When this text's words don't
    /// line up with the timed words, it's shown plain and the verse's highlight carries the place.
    private func withLitWord(_ text: String) -> AttributedString {
        guard let litWord, lineWordCounts.indices.contains(litWord.line),
              let hit = ReadingLogic.litRange(in: text, line: litWord.line, word: litWord.word,
                                              wordCount: lineWordCounts[litWord.line], lineCount: lineWordCounts.count)
        else { return AttributedString(text) }
        let lines = text.components(separatedBy: "\n")
        var out = AttributedString()
        for (i, line) in lines.enumerated() {
            if i > 0 { out += AttributedString("\n") }
            guard i == hit.line else {
                out += AttributedString(line)
                continue
            }
            var word = AttributedString(String(line[hit.range]))
            word.foregroundColor = theme.backgroundColor
            word.backgroundColor = theme.highlightBarColor
            out += AttributedString(String(line[..<hit.range.lowerBound])) + word
                + AttributedString(String(line[hit.range.upperBound...]))
        }
        return out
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
