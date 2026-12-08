import SwiftUI

/// The player at the bottom of the reading view (docs/reading-view-spec.md 5.1): where Play starts or the
/// verse playing, then speed, previous, play or pause, next, and Follow. On the background color with a
/// divider on top. Controls are in the theme's bar color, which passes 4.5:1 on the background in all four
/// themes; the accent on the card color would not (review S3).
struct PlayerBarView: View {
    @Bindable var player: ChapterPlayer
    let positionText: String
    let isPlaying: Bool
    let canGoNext: Bool
    let theme: AppTheme
    @Binding var follow: Bool
    let onPlay: () -> Void
    let onPrevious: () -> Void
    let onNext: () -> Void

    @ScaledMetric(relativeTo: .title2) private var playSize: CGFloat = 48
    @Environment(\.dynamicTypeSize) private var typeSize
    @Environment(\.verticalSizeClass) private var verticalSize

    private var compactHeight: Bool { verticalSize == .compact }

    var body: some View {
        VStack(spacing: 0) {
            Divider()
                .background(theme.secondaryTextColor.opacity(0.3))
            VStack(spacing: 2) {
                if !compactHeight {
                    position
                }
                HStack(spacing: 0) {
                    speedMenu
                    Spacer(minLength: 8)
                    if compactHeight {
                        position
                        Spacer(minLength: 8)
                    }
                    controlButton("backward.end.fill", label: "Previous verse", action: onPrevious)
                    playButton
                    controlButton("forward.end.fill", label: "Next verse", action: onNext)
                        .disabled(!canGoNext)
                        .opacity(canGoNext ? 1 : 0.4)
                    Spacer(minLength: 8)
                    followButton
                }
            }
            .padding(.horizontal, 16)
            .padding(.top, 6)
            .padding(.bottom, 4)
        }
        .background(theme.backgroundColor.ignoresSafeArea(edges: .bottom))
        .accessibilityElement(children: .contain)
        .accessibilityIdentifier("player.bar")     // for the UI tests' audit rules
    }

    private var position: some View {
        Text(positionText)
            .font(.caption)
            .monospacedDigit()
            .foregroundStyle(theme.secondaryTextColor)
            .lineLimit(1)
    }

    private var speedMenu: some View {
        Menu {
            Picker("Speed", selection: $player.speed) {
                ForEach(ReadingLogic.speeds, id: \.self) { speed in
                    Text(ReadingLogic.speedLabel(speed)).tag(speed)
                }
            }
        } label: {
            Text(ReadingLogic.speedLabel(player.speed))
                .font(.subheadline.weight(.semibold))
                .monospacedDigit()
                .lineLimit(1)
                .fixedSize()            // "0.25x" never wraps at the largest text sizes (breaker B13)
                .dynamicTypeSize(...DynamicTypeSize.accessibility1)   // nor runs into Previous (breaker C4)
                .foregroundStyle(theme.highlightBarColor)
                .frame(minWidth: 44, minHeight: 44)
                .contentShape(Rectangle())
        }
        .accessibilityLabel("Speed")
        .accessibilityValue(ReadingLogic.speedSpoken(player.speed))
    }

    private func controlButton(_ symbol: String, label: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: symbol)
                .font(.title2)
                .foregroundStyle(theme.highlightBarColor)
                .frame(minWidth: 44, minHeight: 44)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
    }

    private var playButton: some View {
        Button(action: onPlay) {
            Image(systemName: isPlaying ? "pause.circle.fill" : "play.circle.fill")
                .resizable()
                .scaledToFit()
                .frame(width: min(playSize, 64), height: min(playSize, 64))
                .frame(minHeight: 44)   // a 44-point target even at the smallest text size (breaker B14)
                .foregroundStyle(theme.highlightBarColor)
                .padding(.horizontal, 14)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(isPlaying ? "Pause" : "Play")
        .accessibilityValue(positionText)
    }

    private var followButton: some View {
        Button {
            follow.toggle()
        } label: {
            Label("Follow", systemImage: follow ? "checkmark.circle.fill" : "circle")
                .font(.caption)
                .labelStyle(FollowLabelStyle(iconOnly: typeSize.isAccessibilitySize))
                .foregroundStyle(theme.highlightBarColor)
                .frame(minWidth: 44, minHeight: 44)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel("Follow along")
        .accessibilityValue(follow ? "On" : "Off")
        .accessibilityAddTraits(.isToggle)
    }
}

/// Icon and title, or the icon alone at accessibility text sizes so the bar never truncates.
private struct FollowLabelStyle: LabelStyle {
    let iconOnly: Bool

    func makeBody(configuration: Configuration) -> some View {
        if iconOnly {
            configuration.icon
        } else {
            HStack(spacing: 4) {
                configuration.icon
                configuration.title
            }
        }
    }
}
