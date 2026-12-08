import SwiftUI

struct AppTheme {
    let name: String
    let displayName: String
    let backgroundColor: Color
    let primaryTextColor: Color
    let secondaryTextColor: Color
    let accentColor: Color
    let cardBackgroundColor: Color
    /// Learn's Slipped mark: warm, set apart from the accent, at least 4.5:1 on both backgrounds.
    let slippedColor: Color
    /// Behind the verse being recited (docs/reading-view-spec.md 5.3). Primary and secondary text both
    /// reach 4.5:1 on it.
    let highlightColor: Color
    /// The margin bar of the verse being recited, the reading view's verse labels and the player bar.
    /// At least 4.5:1 on the background and 3:1 against the highlight.
    let highlightBarColor: Color
}

extension AppTheme {
    static let sattva = AppTheme(
        name: "sattva",
        displayName: "Sattva",
        backgroundColor: Color(red: 1.0, green: 1.0, blue: 1.0),
        primaryTextColor: Color(red: 0.102, green: 0.102, blue: 0.102),
        secondaryTextColor: Color(red: 0.288, green: 0.288, blue: 0.288),
        accentColor: Color(red: 0.0, green: 0.434, blue: 0.434),
        cardBackgroundColor: Color(red: 0.96, green: 0.96, blue: 0.96),
        slippedColor: Color(red: 0.75, green: 0.2, blue: 0.13),
        highlightColor: Color(red: 0.851, green: 0.941, blue: 0.937),
        highlightBarColor: Color(red: 0.0, green: 0.434, blue: 0.434)
    )

    static let parchment = AppTheme(
        name: "parchment",
        displayName: "Parchment",
        backgroundColor: Color(red: 0.961, green: 0.941, blue: 0.91),
        primaryTextColor: Color(red: 0.243, green: 0.173, blue: 0.11),
        secondaryTextColor: Color(red: 0.325, green: 0.269, blue: 0.219),
        accentColor: Color(red: 0.539, green: 0.335, blue: 0.064),
        cardBackgroundColor: Color(red: 0.929, green: 0.906, blue: 0.867),
        slippedColor: Color(red: 0.69, green: 0.13, blue: 0.13),
        highlightColor: Color(red: 0.963, green: 0.908, blue: 0.814),
        highlightBarColor: Color(red: 0.539, green: 0.335, blue: 0.064)
    )

    static let dusk = AppTheme(
        name: "dusk",
        displayName: "Dusk",
        backgroundColor: Color(red: 0.11, green: 0.11, blue: 0.18),
        primaryTextColor: Color(red: 0.91, green: 0.894, blue: 0.863),
        secondaryTextColor: Color(red: 0.804, green: 0.767, blue: 0.713),
        accentColor: Color(red: 0.831, green: 0.659, blue: 0.263),
        cardBackgroundColor: Color(red: 0.157, green: 0.157, blue: 0.231),
        slippedColor: Color(red: 1.0, green: 0.54, blue: 0.48),
        highlightColor: Color(red: 0.198, green: 0.178, blue: 0.28),
        highlightBarColor: Color(red: 0.831, green: 0.659, blue: 0.263)
    )

    static let lotus = AppTheme(
        name: "lotus",
        displayName: "Lotus",
        backgroundColor: Color(red: 1.0, green: 0.961, blue: 0.902),
        primaryTextColor: Color(red: 0.29, green: 0.11, blue: 0.11),
        secondaryTextColor: Color(red: 0.32, green: 0.252, blue: 0.184),
        accentColor: Color(red: 0.632, green: 0.243, blue: 0.0),
        cardBackgroundColor: Color(red: 0.976, green: 0.929, blue: 0.863),
        slippedColor: Color(red: 0.62, green: 0.1, blue: 0.2),
        highlightColor: Color(red: 0.989, green: 0.862, blue: 0.711),
        highlightBarColor: Color(red: 0.632, green: 0.243, blue: 0.0)
    )

    static let all: [AppTheme] = [.sattva, .parchment, .dusk, .lotus]

    /// Text on an accent-filled control: the selected language, translator or sort order. The background color
    /// reads on the accent in every theme, since scripts/check_theme_contrast.py holds accent on background to
    /// 4.5:1. White did not in Dusk, whose gold accent is light: about 2:1 (Dec 8, 2026, #728).
    var textOnAccentColor: Color { backgroundColor }

    static func named(_ name: String) -> AppTheme {
        all.first { $0.name == name } ?? .sattva
    }
}
