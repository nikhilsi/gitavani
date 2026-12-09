import SwiftUI

struct HelpItem {
    let icon: String
    let title: String
    let description: String
}

struct HelpView: View {
    let theme: AppTheme

    private let items: [HelpItem] = [
        HelpItem(
            icon: "book.pages",
            title: "Read a Chapter",
            description: "Open a chapter to read it top to bottom, each verse with one translation. Tap the translator's name at the top to choose another. Tap a verse for its word meanings, commentary and Learn (iOS 27)."
        ),
        HelpItem(
            icon: "play.circle",
            title: "Listen and Read Along",
            description: "Tap Play at the bottom of a chapter to hear it from the verse named in the player. The verse being recited is highlighted word by word. Follow keeps it on screen and the speed button sets the pace. Playback keeps going when you lock the phone and stops when you open a verse, search or leave the chapter."
        ),
        HelpItem(
            icon: "hand.draw.fill",
            title: "Navigate Verses",
            description: "Swipe left or right on the verse screen to move between verses. You can also use the Previous/Next buttons at the bottom."
        ),
        HelpItem(
            icon: "globe",
            title: "Switch Language",
            description: "On the verse screen, tap English or Hindi to switch the translation language. Tap an author's name to see their translation."
        ),
        HelpItem(
            icon: "character.book.closed.fill",
            title: "Transliteration",
            description: "Tap the book icon on the verse screen to show Sanskrit verses in Roman script. You can also toggle this in Settings."
        ),
        HelpItem(
            icon: "list.bullet.rectangle",
            title: "Word by Word",
            description: "Tap Word by word on the verse screen to see each word of the verse in Devanagari and Roman letters, with its meaning. Meanings are from Swami Sivananda."
        ),
        HelpItem(
            icon: "graduationcap",
            title: "Learn to Chant",
            description: "Tap Learn on a verse to practice chanting it, one line at a time. The reciter chants a line, then you chant it back. GitaVani listens on the device and marks each word Right or Slipped, with one tip for the next try. The lesson ends when you chant the whole verse from memory. Headphones help. Audio stays on your device. Learn needs iOS 27 and a one-time download from Apple. The lesson is called Abhyāsa, practice, after verse 6.35: the restless mind is steadied by practice and letting go."
        ),
        HelpItem(
            icon: "text.book.closed.fill",
            title: "Commentaries",
            description: "Scroll below the translation on any verse to find commentaries from 17 scholars in English, Hindi, and Sanskrit. Use the language and author tabs to switch between them."
        ),
        HelpItem(
            icon: "magnifyingglass",
            title: "Search Verses",
            description: "Search from the home screen to find any verse by its Sanskrit, Roman letters or translation. Search inside a chapter to look in that chapter only."
        ),
        HelpItem(
            icon: "heart.fill",
            title: "Favorites",
            description: "Tap the heart icon on the verse screen to save a verse as a favorite. Access your saved verses from the heart icon in the toolbar. Sort by recent or chapter order."
        ),
        HelpItem(
            icon: "square.and.arrow.up",
            title: "Share Verses",
            description: "Tap the share icon on the verse screen to share a verse as a themed image card. The card has the Sanskrit and the translation. It adds the Roman letters when they're on."
        ),
        HelpItem(
            icon: "paintpalette.fill",
            title: "Change Theme",
            description: "Go to Settings (gear icon) to choose between 4 themes: Sattva (light), Parchment (warm), Dusk (dark), or Lotus (saffron)."
        ),
        HelpItem(
            icon: "textformat.size",
            title: "Adjust Font Size",
            description: "In Settings, use the font size slider to make text larger or smaller (14–28pt). The app also responds to your system Dynamic Type setting."
        ),
        HelpItem(
            icon: "bookmark.fill",
            title: "Resume Reading",
            description: "GitaVani remembers where you left off. Tap Continue Reading on the home screen to go back there. It opens the screen you were on: the chapter or the verse."
        ),
        HelpItem(
            icon: "text.alignleft",
            title: "Chapter Summary",
            description: "Tap Read more at the top of a chapter to see the whole summary. Tap Show less to fold it again."
        )
    ]

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 20) {
                Text("How to use GitaVani")
                    .font(.title2)
                    .fontWeight(.bold)
                    .foregroundStyle(theme.primaryTextColor)
                    .padding(.bottom, 4)

                ForEach(Array(items.enumerated()), id: \.offset) { _, item in
                    HStack(alignment: .top, spacing: 14) {
                        Image(systemName: item.icon)
                            .font(.title3)
                            .foregroundStyle(theme.accentColor)
                            .frame(width: 32, alignment: .center)
                            .accessibilityHidden(true)      // decoration: VoiceOver read the symbol names ("book.pages")

                        VStack(alignment: .leading, spacing: 4) {
                            Text(item.title)
                                .font(.headline)
                                .foregroundStyle(theme.primaryTextColor)

                            Text(item.description)
                                .font(.subheadline)
                                .foregroundStyle(theme.secondaryTextColor)
                                .lineSpacing(3)
                        }
                    }
                    .padding(.vertical, 4)
                }
            }
            .padding()
        }
        .background(theme.backgroundColor)
        .navigationTitle("Help")
        .navigationBarTitleDisplayMode(.inline)
        .toolbarBackground(theme.backgroundColor, for: .navigationBar)
        .toolbarBackground(.visible, for: .navigationBar)
    }
}
