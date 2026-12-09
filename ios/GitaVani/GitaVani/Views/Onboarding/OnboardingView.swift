import SwiftUI

struct OnboardingPage {
    let icon: String
    let title: String
    let subtitle: String
    let description: String
}

/// Saffron for the welcome screens, which come before a theme is chosen. Darkened on Dec 8, 2026 (#728) from
/// (1.0, 0.42, 0.0), where the button's white text read at 2.85:1. White on it reads at 4.8:1.
private let onboardingSaffron = Color(red: 0.748, green: 0.314, blue: 0.0)

struct OnboardingView: View {
    let onComplete: () -> Void

    @State private var currentPage = 0

    private let pages: [OnboardingPage] = [
        OnboardingPage(
            icon: "book.fill",
            title: "Welcome to GitaVani",
            subtitle: "The Bhagavad Gita, beautifully presented",
            description: "Read all 701 verses across 18 chapters in Sanskrit, Hindi, and English. No ads, no clutter, just the sacred text."
        ),
        OnboardingPage(
            icon: "text.book.closed.fill",
            title: "Multiple Translations",
            subtitle: "11 scholars, 2 languages",
            description: "Switch between Hindi and English translations. Choose from renowned scholars like Swami Sivananda, Swami Gambirananda, and more."
        ),
        OnboardingPage(
            icon: "character.book.closed.fill",
            title: "Transliteration",
            subtitle: "Sanskrit in Roman script",
            description: "Can't read Devanagari? Toggle transliteration to see Sanskrit verses in Roman letters, making them accessible to everyone."
        ),
        OnboardingPage(
            icon: "paintpalette.fill",
            title: "Make It Yours",
            subtitle: "4 themes, adjustable font size",
            description: "Choose from Sattva (light), Parchment (warm), Dusk (dark), or Lotus (saffron). Adjust the font size to your comfort."
        )
    ]

    var body: some View {
        VStack(spacing: 0) {
            TabView(selection: $currentPage) {
                ForEach(Array(pages.enumerated()), id: \.offset) { index, page in
                    OnboardingPageView(page: page)
                        .tag(index)
                }
            }
            .tabViewStyle(.page(indexDisplayMode: .always))
            .indexViewStyle(.page(backgroundDisplayMode: .always))

            // Bottom button
            Button(action: {
                if currentPage < pages.count - 1 {
                    withAnimation { currentPage += 1 }
                } else {
                    onComplete()
                }
            }) {
                Text(currentPage < pages.count - 1 ? "Next" : "Get Started")
                    .font(.headline)
                    .frame(maxWidth: .infinity)
                    .padding()
                    .background(onboardingSaffron)
                    .foregroundStyle(.white)
                    .cornerRadius(14)
            }
            .padding(.horizontal, 24)
            .padding(.bottom, 40)

            if currentPage < pages.count - 1 {
                Button {
                    onComplete()
                } label: {
                    Text("Skip")
                        .font(.subheadline)
                        .frame(minWidth: 44, minHeight: 44)
                        .contentShape(Rectangle())
                }
                .foregroundStyle(.primary)
                .padding(.bottom, 20)
            } else {
                Spacer()
                    .frame(height: 64)      // Skip's place: 44 points plus its 20 below, so the last page doesn't jump
            }
        }
        .background(Color(.systemBackground))
    }
}

struct OnboardingPageView: View {
    let page: OnboardingPage

    /// The page scrolls when its words are taller than the screen, so nothing is cut short at large text sizes
    /// ("Welcome to Git..." at AX-XL, #728). When they fit, it stays centered as before.
    var body: some View {
        GeometryReader { geometry in
            ScrollView {
                content
                    .frame(minHeight: geometry.size.height)
            }
        }
    }

    private var content: some View {
        VStack(spacing: 20) {
            Spacer()

            Image(systemName: page.icon)
                .font(.system(size: 64))
                .foregroundStyle(onboardingSaffron)
                .padding(.bottom, 8)

            Text(page.title)
                .font(.title)
                .fontWeight(.bold)
                .multilineTextAlignment(.center)
                .fixedSize(horizontal: false, vertical: true)

            Text(page.subtitle)
                .font(.title3)
                .foregroundStyle(.primary)
                .multilineTextAlignment(.center)
                .fixedSize(horizontal: false, vertical: true)

            Text(page.description)
                .font(.body)
                .foregroundStyle(.primary)
                .multilineTextAlignment(.center)
                .padding(.horizontal, 32)
                .lineSpacing(4)
                .fixedSize(horizontal: false, vertical: true)

            Spacer()
            Spacer()
        }
        .padding()
        .padding(.bottom, 40)       // the page dots sit over the bottom of the page
    }
}
