import XCTest
import UIKit

/// Rules the accessibility audits share (SweepTests). Copied from AmritBani's AuditRules.swift on Dec 8, 2026
/// (#728), where they were written Dec 5 and 6 (#714). The comments keep AmritBani's history.
extension XCUIApplication {
    /// Whether the element is page content passing under a bar, which the audit measures against the bar: most
    /// of its visible part lies under the top bar, or under the player or the search field at the bottom, or
    /// in the 16 points above them where iOS fades the page out. Only bars that can be tapped count, so the
    /// player behind an open panel doesn't hide the panel's rows (review, Dec 5), and only bars in the lower
    /// half count as bottom bars: on iPad the search field sits in the top bar (ShirdiVani's review, Dec 5).
    /// "Most" so a row fully drawn just above a bar, or a tall block that only touches one, is still checked.
    /// An element in a bar's own accessibility tree is never skipped.
    func isUnderABar(_ element: XCUIElement) -> Bool {
        let frame = element.frame
        let window = windows.firstMatch.frame
        let topBar = navigationBars.firstMatch
        let candidates = [descendants(matching: .any)["player.bar"], searchFields.firstMatch]
        // On a bar means inside its accessibility tree, not just within its frame: a page line scrolled under
        // the player lies within the player's frame but isn't part of it.
        // A bar itself, such as the search field at the bottom, is checked like anything else (GitaVani's review,
        // Dec 8: its own text was being skipped as if it were under itself).
        if ([topBar] + candidates).contains(where: { $0.exists && $0.elementType == element.elementType && $0.frame == frame }) {
            return false
        }
        let onABar = ([topBar] + candidates).contains { bar in
            bar.exists && (element.label.isEmpty
                ? bar.frame.contains(frame)
                : bar.descendants(matching: .any).matching(NSPredicate(format: "label == %@", element.label)).firstMatch.exists)
        }
        if onABar { return false }
        let visible = frame.intersection(window)
        guard !visible.isNull, visible.height > 0 else { return true }     // wholly off the screen
        // The covered bands, top to bottom, as spans of height (the bars cross the whole width).
        var bands: [ClosedRange<CGFloat>] = []
        if topBar.exists && topBar.isHittable { bands.append(window.minY...topBar.frame.maxY) }
        for bar in candidates where bar.exists && bar.isHittable && bar.frame.midY > window.midY {
            bands.append((bar.frame.minY - 16)...window.maxY)
        }
        // How much of the visible part the bands cover, counting overlaps once.
        var covered: CGFloat = 0
        var reached = visible.minY
        for band in bands.sorted(by: { $0.lowerBound < $1.lowerBound }) {
            let low = max(band.lowerBound, reached), high = min(band.upperBound, visible.maxY)
            if high > low { covered += high - low; reached = high }
        }
        return covered >= visible.height / 2
    }

    /// The contrast of the element's text as drawn, from the screenshot, or nil when it can't be measured.
    /// Apple's audit misreads text on iOS 26 see-through glass (the Options panel, Dec 5: flagged at what the
    /// pixels show as 5:1 to 14:1), so a contrast issue counts only when this agrees. On the strict side
    /// (review, Dec 5): only text is measured, never a whole row; for a button or row it's the faintest of
    /// the texts inside it. In each text's frame, the largest group of colors is what's behind the text, and the
    /// text's contrast is what the most different 0.5% of the pixels reach.
    func contrastOnScreen(of element: XCUIElement, in screenshot: XCUIScreenshot) -> Double? {
        var texts = element.elementType == .staticText ? [element] : element.staticTexts.allElementsBoundByIndex
        // A button whose label is one text has no text inside it to measure: measure the button.
        if texts.isEmpty && element.elementType == .button && !element.label.isEmpty { texts = [element] }
        let ratios = texts.map { textContrast($0.frame, in: screenshot) }
        guard !ratios.isEmpty, !ratios.contains(where: { $0 == nil }) else { return nil }
        return ratios.compactMap { $0 }.min()
    }

    private func textContrast(_ frame: CGRect, in screenshot: XCUIScreenshot) -> Double? {
        let image = screenshot.image
        guard let cg = image.cgImage, image.size.width > 0 else { return nil }
        let scale = CGFloat(cg.width) / image.size.width       // points to pixels, from the image itself
        let rect = CGRect(x: frame.minX * scale, y: frame.minY * scale, width: frame.width * scale, height: frame.height * scale)
            .integral.intersection(CGRect(x: 0, y: 0, width: cg.width, height: cg.height))
        guard !rect.isEmpty, let crop = cg.cropping(to: rect) else { return nil }
        let w = crop.width, h = crop.height
        var pixels = [UInt8](repeating: 0, count: w * h * 4)
        let drawn = pixels.withUnsafeMutableBytes { buffer -> Bool in
            guard let context = CGContext(data: buffer.baseAddress, width: w, height: h, bitsPerComponent: 8,
                                          bytesPerRow: w * 4, space: CGColorSpace(name: CGColorSpace.sRGB)!,
                                          bitmapInfo: CGImageAlphaInfo.noneSkipLast.rawValue) else { return false }
            context.draw(crop, in: CGRect(x: 0, y: 0, width: w, height: h))
            return true
        }
        guard drawn else { return nil }
        // What's behind the text: the largest group of colors (16 steps a channel), by its average.
        var groups: [Int: (count: Int, r: Int, g: Int, b: Int)] = [:]
        for i in stride(from: 0, to: pixels.count, by: 4) {
            let r = Int(pixels[i]), g = Int(pixels[i + 1]), b = Int(pixels[i + 2])
            let key = (r >> 4) << 8 | (g >> 4) << 4 | (b >> 4)
            let old = groups[key] ?? (0, 0, 0, 0)
            groups[key] = (old.count + 1, old.r + r, old.g + g, old.b + b)
        }
        guard let background = groups.values.max(by: { $0.count < $1.count }) else { return nil }
        func channel(_ value: Double) -> Double {
            let x = value / 255
            return x <= 0.03928 ? x / 12.92 : pow((x + 0.055) / 1.055, 2.4)
        }
        func luminance(_ r: Double, _ g: Double, _ b: Double) -> Double {
            0.2126 * channel(r) + 0.7152 * channel(g) + 0.0722 * channel(b)
        }
        let n = Double(background.count)
        let behind = luminance(Double(background.r) / n, Double(background.g) / n, Double(background.b) / n)
        // The text: the pixels that differ most from it. Take the contrast that the most different 0.5% of the
        // frame reach (at least 20 pixels), so the text's own core decides and a stray pixel doesn't. Grouping
        // the text's colors too misread glass and wide headings (second review and the run after, Dec 5).
        var ratios: [Double] = []
        ratios.reserveCapacity(w * h)
        for i in stride(from: 0, to: pixels.count, by: 4) {
            let l = luminance(Double(pixels[i]), Double(pixels[i + 1]), Double(pixels[i + 2]))
            ratios.append((max(l, behind) + 0.05) / (min(l, behind) + 0.05))
        }
        ratios.sort(by: >)
        let k = min(ratios.count - 1, max(20, ratios.count / 200))
        return ratios[k]
    }

    /// Whether the element sits inside any element with this test name.
    func isInside(_ element: XCUIElement, identifier: String) -> Bool {
        let frame = element.frame
        return descendants(matching: .any).matching(identifier: identifier).allElementsBoundByIndex
            .contains { $0.frame.insetBy(dx: -1, dy: -1).contains(frame) }
    }
}
