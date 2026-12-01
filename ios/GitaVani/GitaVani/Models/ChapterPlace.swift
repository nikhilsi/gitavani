import Foundation

/// Opens a chapter's reading view (docs/reading-view-spec.md 6): at its top when `verse` is nil, or at that
/// verse (Continue Reading). With `openVerse`, the reading view then opens that verse on top of itself.
struct ChapterPlace: Hashable {
    let chapter: Int
    let verse: Int?
    var openVerse = false
}
