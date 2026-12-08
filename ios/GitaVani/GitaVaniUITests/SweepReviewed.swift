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
