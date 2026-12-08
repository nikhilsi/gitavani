import SwiftUI

struct VerseNavigationView: View {
    let hasPrevious: Bool
    let hasNext: Bool
    let theme: AppTheme
    let onPrevious: () -> Void
    let onNext: () -> Void

    var body: some View {
        HStack {
            Button(action: onPrevious) {
                HStack(spacing: 4) {
                    Image(systemName: "chevron.left")
                    Text("Previous")
                }
                .font(.subheadline)
                .foregroundStyle(hasPrevious ? theme.accentColor : theme.secondaryTextColor.opacity(0.4))
                .frame(minWidth: 44, minHeight: 44)     // a 44-point target (#728)
                .contentShape(Rectangle())
            }
            .disabled(!hasPrevious)
            .accessibilityLabel("Previous verse")

            Spacer()

            Button(action: onNext) {
                HStack(spacing: 4) {
                    Text("Next")
                    Image(systemName: "chevron.right")
                }
                .font(.subheadline)
                .foregroundStyle(hasNext ? theme.accentColor : theme.secondaryTextColor.opacity(0.4))
                .frame(minWidth: 44, minHeight: 44)     // a 44-point target (#728)
                .contentShape(Rectangle())
            }
            .disabled(!hasNext)
            .accessibilityLabel("Next verse")
        }
        // The buttons are 44 points tall themselves now (#728), so the bar keeps its old height with less padding.
        .padding(.horizontal)
        .padding(.vertical, 4)
    }
}
