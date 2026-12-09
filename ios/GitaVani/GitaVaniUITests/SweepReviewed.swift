/// Cut-off text flags from SweepTests that a person has looked at and found whole on screen, by device, text
/// size, screen and label ("iPhone AX-XL Verse 2.47: <label>"), so they're listed for another look instead of
/// failing. Any flag not here fails the sweep until someone crops it from the results, and adds it only if the
/// text is whole. Devanagari vowel marks that reach past the line are the usual case (AmritBani, Dec 5).
///
/// Looked at on Dec 8, 2026 (#728), from the iPhone 17 runs, by cropping each flagged element: "Romanize" under
/// the verse is whole at the default size and at XXXL. It sits flush with its own frame in its equal-width
/// button, which the audit reads as cut off. At the accessibility sizes on iPhone the bar shows icons only.
let reviewedClipping: Set<String> = [
    "iPhone default Verse 2.47: Romanize",
    "iPhone default Verse 2.47 in Hindi: Romanize",
    "iPhone default Verse 2.47 word by word: Romanize",
    "iPhone XXXL Verse 2.47: Romanize",
    "iPhone XXXL Verse 2.47 in Hindi: Romanize",
    "iPhone XXXL Verse 2.47 word by word: Romanize",
]

/// Tap-area flags on controls the app doesn't draw. Looked at on Dec 9, 2026, from the iPad Pro 11 run: the
/// chapter search field's "Clear text" button is the system search field's own 21-point button. On iPad the
/// field sits in the top bar with text typed, so the audit sees it there.
let reviewedHitRegion: Set<String> = [
    "iPad default Chapter search: Clear text",
]

/// Contrast flags the screenshot check misreads, measured by hand, keyed by device, theme, screen and the
/// control's identifier. Looked at on Dec 9, 2026, from the iPad Pro 11 run: the unselected "Hindi" half of a
/// two-part language switch, 401 points wide. Its text measures 8.0:1 in Sattva and 7.3:1 in Parchment (its
/// darkest pixels on the segment's own gray). The screenshot check reads it at 4.4:1: the word fills a small
/// share of the wide button, so the 0.5% of the frame that differ most reach into the word's soft edges. The
/// same switch passes on iPhone, where the button is narrower. The exception holds only while the screenshot
/// still reads at least 4.0:1, so a real drop in contrast fails.
let reviewedContrast: [String: String] = [
    "iPad sattva Commentary: translation.language.hindi": "8.0:1 by hand",
    "iPad parchment Commentary: translation.language.hindi": "7.3:1 by hand",
]
