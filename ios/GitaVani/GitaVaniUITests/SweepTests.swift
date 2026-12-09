import XCTest

/// Sweeps (#728, the ios-testing card), modeled on AmritBani's SweepTests. Debug build only: they use the
/// launch arguments. Run them on an iPhone and an iPad.
/// - testSweep: the main screens at the default text size, the largest standard size and a large
///   accessibility size, with a screenshot of each and Apple's audit for cut-off text, missing labels and small
///   tap areas. At the default size it also lists what the audit says doesn't grow with the text size, for a
///   look by eye: most of GitaVani's reading text grows through the app's own scale, which the audit can't see.
/// - testThemes: the same screens in all four themes, with the audit for contrast.
final class SweepTests: XCTestCase {
    private var app: XCUIApplication!

    override func setUp() {
        continueAfterFailure = true
    }

    override func tearDown() {
        app?.terminate()
    }

    private let screens: [(name: String, arguments: [String])] = [
        ("Onboarding", ["-hasSeenOnboarding", "NO"]),
        ("Home", []),
        ("Chapter 2", ["-GVOpenChapter", "2"]),
        ("Chapter 2 in Hindi", ["-GVOpenChapter", "2", "-defaultLanguage", "hindi"]),
        ("Chapter search", ["-GVOpenChapter", "2", "-GVSearch", "arjuna", "-GVSearchHideKeyboard"]),
        ("Chapter 2, playing", ["-GVOpenChapter", "2", "-GVPlay"]),      // the verse being recited, lit
        ("Verse 2.47", ["-GVOpenVerse", "BG2.47"]),
        ("Verse 2.47 in Hindi", ["-GVOpenVerse", "BG2.47", "-defaultLanguage", "hindi"]),
        ("Verse 2.47 word by word", ["-GVOpenVerse", "BG2.47", "-showWordByWord", "YES"]),
        ("Commentary", ["-GVOpenVerse", "BG2.47", "-GVScrollToCommentary"]),
        // Learn's lesson doesn't open on the Simulator (no on-device speech model there), so it waits for the
        // device run.
        ("Settings", ["-GVOpenVerse", "settings"]),
        ("Favorites", ["-GVFavorites", "BG2.47,BG4.7", "-GVOpenVerse", "favorites"]),
        ("Favorites, none yet", ["-GVFavorites", "", "-GVOpenVerse", "favorites"]),
        ("Help", ["-GVOpenVerse", "help"]),
        ("About", ["-GVOpenVerse", "about"]),
    ]

    private let sizes: [(name: String, category: String)] = [
        ("default", "UICTContentSizeCategoryL"),
        ("XXXL", "UICTContentSizeCategoryXXXL"),
        ("AX-XL", "UICTContentSizeCategoryAccessibilityXL"),
    ]

    /// Every screen but onboarding starts past onboarding, with the same reading place, so Home's Continue
    /// Reading shows the same way every run.
    private func arguments(_ screen: (name: String, arguments: [String])) -> [String] {
        (screen.arguments.contains("-hasSeenOnboarding") ? [] : ["-hasSeenOnboarding", "YES"])
            + ["-lastReadChapter", "2", "-lastReadVerse", "1", "-lastReadScreen", "chapter"]
            + screen.arguments
    }

    private var device: String { UIDevice.current.userInterfaceIdiom == .pad ? "iPad" : "iPhone" }

    func testSweep() throws {
        var issues: [String] = []
        var byEye: [String] = []
        var fixedSize: [String] = []
        for size in sizes {
            for screen in screens {
                app = XCUIApplication()
                app.launchArguments = arguments(screen) + ["-UIPreferredContentSizeCategoryName", size.category]
                app.launch()
                sleep(4)
                // At the largest size, the lower half too: a second look after one swipe up (AmritBani, Dec 5:
                // the first screenful hid the rows lower down, where layouts break first).
                let views = size.name == "AX-XL" ? ["", " (scrolled)"] : [""]
                for view in views {
                    if !view.isEmpty {
                        app.swipeUp()
                        sleep(3)                                    // until the page stops moving
                    }
                    let label = "\(size.name) \(screen.name)\(view)"
                    let shot = XCTAttachment(screenshot: app.screenshot())
                    shot.name = label
                    shot.lifetime = .keepAlways
                    add(shot)
                    try audit(label: label, issues: &issues, byEye: &byEye)
                    if size.name == "default" && view.isEmpty {
                        try app.performAccessibilityAudit(for: .dynamicType) { issue in
                            let what = issue.element.map { "\($0.elementType) \"\($0.label.prefix(60))\" [\($0.identifier)]" } ?? "no element"
                            fixedSize.append("\(self.device) \(screen.name): \(what)")
                            return true
                        }
                    }
                }
                app.terminate()
            }
        }
        report("Sweep issues", issues, empty: "No issues.")
        report("Sweep, looked at before", byEye, empty: "Nothing.")
        report("Doesn't grow with the text size, per the audit (look by eye)", fixedSize, empty: "Nothing.")
        XCTAssertTrue(issues.isEmpty, "\(issues.count) sweep issues:\n" + issues.joined(separator: "\n"))
    }

    /// The audit for cut-off text, labels and tap areas on what's on screen now. Cut-off flags a person has
    /// looked at and found whole (SweepReviewed.swift) are listed again; new ones fail.
    private func audit(label: String, issues: inout [String], byEye: inout [String]) throws {
        var found: [String] = [], seen: [String] = []
        try app.performAccessibilityAudit(for: [.textClipped, .sufficientElementDescription, .hitRegion]) { issue in
            if let element = issue.element, issue.auditType == .textClipped {
                // Cut short on purpose: Favorites' previews (a tap opens the verse in full) and a chapter's
                // summary before Read more.
                if ["favorite.preview", "chapter.summary"].contains(element.identifier) { return true }
                // An empty search field's placeholder ends in "..." itself ("Search this chapter..."), which the
                // audit reads as cut off. Whole on screen at every size, checked by eye on Dec 8. Typed words in
                // the field are still checked.
                let typed = (element.value as? String) ?? ""
                if element.elementType == .searchField && (typed.isEmpty || typed == element.placeholderValue) { return true }
            }
            let what = issue.element.map { "\($0.elementType) \"\($0.label.prefix(80))\" [\($0.identifier)] at \($0.frame.integral)" } ?? "no element"
            let line = "\(self.device) \(label): \(issue.auditType) \(issue.compactDescription). \(what)"
            let key = "\(self.device) \(label): \(issue.element?.label ?? "no element")"
            // The flagged element's own picture, taken now: a crop of the screenshot taken before the audit can
            // show the wrong spot, since the audit may move the page (AmritBani, Dec 6).
            if issue.auditType == .textClipped, let element = issue.element, element.exists {
                let picture = XCTAttachment(screenshot: element.screenshot())
                picture.name = "Flagged: \(label): \(element.label.prefix(60))"
                picture.lifetime = .keepAlways
                self.add(picture)
            }
            // A scrolled look cuts rows at the screen's edge and under the search field; the audit flags them
            // without naming one (AmritBani saw the same on its readers, Dec 5 and 6). Listed, not failed.
            let edge = issue.element == nil && label.hasSuffix("(scrolled)")
            let reviewed = issue.auditType == .textClipped && (reviewedClipping.contains(key) || edge)
                || issue.auditType == .hitRegion && reviewedHitRegion.contains(key)
            if reviewed {
                seen.append(line)
            } else {
                found.append(line)
            }
            return true
        }
        issues += found
        byEye += seen
    }

    func testThemes() throws {
        var issues: [String] = []
        var overruled: [String] = []
        for theme in ["sattva", "parchment", "dusk", "lotus"] {
            for screen in screens {
                app = XCUIApplication()
                app.launchArguments = arguments(screen) + ["-selectedTheme", theme,
                                                           "-UIPreferredContentSizeCategoryName", "UICTContentSizeCategoryL"]
                app.launch()
                sleep(4)
                let label = "\(theme) \(screen.name)"
                let screenshot = app.screenshot()
                let shot = XCTAttachment(screenshot: screenshot)
                shot.name = label
                shot.lifetime = .keepAlways
                add(shot)
                try app.performAccessibilityAudit(for: .contrast) { issue in
                    // Page content passing under a bar is measured against the bar (AuditRules). A button that
                    // can't be used yet keeps its dimmed look on purpose; contrast rules (WCAG 1.4.3) leave out
                    // controls that are switched off.
                    if let element = issue.element, self.app.isUnderABar(element) || !element.isEnabled { return true }
                    // The audit misreads glass; the pixels decide (AuditRules), and what they overrule is listed.
                    if let element = issue.element, let ratio = self.app.contrastOnScreen(of: element, in: screenshot), ratio >= 4.5 {
                        overruled.append("\(self.device) \(label): \"\(element.label.prefix(60))\" measures \(String(format: "%.1f", ratio)):1 on screen")
                        return true
                    }
                    // Measured by hand where the screenshot check misreads the control (SweepReviewed.swift), as long
                    // as the screenshot still reads at least 4.0:1.
                    if let element = issue.element, let byHand = reviewedContrast["\(self.device) \(label): \(element.identifier)"],
                       let ratio = self.app.contrastOnScreen(of: element, in: screenshot), ratio >= 4.0 {
                        overruled.append("\(self.device) \(label): \"\(element.label.prefix(60))\" [\(element.identifier)] at \(element.frame.integral) measures \(byHand) (screenshot \(String(format: "%.1f", ratio)):1)")
                        return true
                    }
                    let what = issue.element.map { "\($0.elementType) \"\($0.label.prefix(80))\" [\($0.identifier)] at \($0.frame.integral)" } ?? "no element"
                    issues.append("\(self.device) \(label): \(issue.compactDescription). \(what)")
                    return true
                }
                app.terminate()
            }
        }
        report("Theme issues", issues, empty: "No issues.")
        report("Contrast the screenshot overruled", overruled, empty: "None.")
        XCTAssertTrue(issues.isEmpty, "\(issues.count) theme issues:\n" + issues.joined(separator: "\n"))
    }

    private func report(_ name: String, _ lines: [String], empty: String) {
        let attachment = XCTAttachment(string: lines.isEmpty ? empty : lines.joined(separator: "\n"))
        attachment.name = name
        attachment.lifetime = .keepAlways
        add(attachment)
    }
}
