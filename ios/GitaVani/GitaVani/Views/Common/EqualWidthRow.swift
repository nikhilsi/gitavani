import SwiftUI

/// A row whose items all get the same width. Its ideal width is the widest item's times the number of items,
/// so a ViewThatFits around it picks the row only when every item fits whole in its equal share, and falls
/// back otherwise (#728). An HStack of flexible items says it fits when their widths add up, then splits the
/// room equally and cuts the longest: "Romanize" became "Rom..." and "Sanskrit" broke into "San-skrit".
/// Given more room, the items share it equally. Used by the verse screen's action bar and commentary's
/// language switch.
struct EqualWidthRow: Layout {
    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        guard !subviews.isEmpty else { return .zero }
        let ideal = subviews.map { $0.sizeThatFits(.unspecified) }
        let widest = ideal.map(\.width).max() ?? 0
        let tallest = ideal.map(\.height).max() ?? 0
        let width = proposal.width ?? widest * CGFloat(subviews.count)
        return CGSize(width: max(width, widest * CGFloat(subviews.count)), height: tallest)
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        guard !subviews.isEmpty else { return }
        let share = bounds.width / CGFloat(subviews.count)
        for (index, subview) in subviews.enumerated() {
            let point = CGPoint(x: bounds.minX + share * CGFloat(index) + share / 2, y: bounds.midY)
            subview.place(at: point, anchor: .center, proposal: ProposedViewSize(width: share, height: bounds.height))
        }
    }
}
