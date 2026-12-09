import XCTest

/// Walk-through tests (#728, the ios-testing card): they drive the app the way a person does, on the Simulator
/// or a paired iPhone, and keep a screenshot of each step in the result bundle. They use the app's debug launch
/// arguments, so they run against the Debug build.
final class WalkThroughTests: XCTestCase {
    private var app: XCUIApplication!

    override func setUp() {
        continueAfterFailure = false
    }

    override func tearDown() {
        app?.terminate()            // nothing left playing on the Mac or the phone
    }

    // MARK: Helpers

    /// Launches past the welcome screens, with any extra launch arguments.
    private func launch(_ arguments: [String] = []) {
        app = XCUIApplication()
        app.launchArguments = ["-hasSeenOnboarding", "YES"] + arguments
        app.launch()
    }

    private func keep(_ name: String) {
        let shot = XCTAttachment(screenshot: app.screenshot())
        shot.name = name
        shot.lifetime = .keepAlways
        add(shot)
    }

    private func hasFocus(_ element: XCUIElement) -> Bool {
        (element.value(forKey: "hasKeyboardFocus") as? Bool) ?? false
    }

    private func waitForFocus(_ element: XCUIElement, _ focused: Bool) -> Bool {
        let deadline = Date().addingTimeInterval(5)
        while Date() < deadline {
            if hasFocus(element) == focused { return true }
            usleep(200_000)
        }
        return false
    }

    /// The search field on the screen in front. A screen further back can keep its field in the tree.
    private var search: XCUIElement {
        app.searchFields.allElementsBoundByIndex.first { $0.isHittable } ?? app.searchFields.firstMatch
    }

    /// Any search field that has the keyboard, on any screen.
    private var anySearchHasFocus: Bool {
        app.searchFields.allElementsBoundByIndex.contains { hasFocus($0) }
    }

    /// The bar's back button on the screen in front.
    private func goBack() {
        let back = app.navigationBars.buttons["BackButton"]
        if back.exists { back.tap() } else { app.navigationBars.buttons.element(boundBy: 0).tap() }
    }

    private var onHome: XCUIElement { app.buttons["chapter.row.1"] }

    private var isPad: Bool { UIDevice.current.userInterfaceIdiom == .pad }

    /// A search's own close button ("close" on Home, "Close" in a chapter, "Cancel" on older iOS) shows only
    /// while the search is open, on an iPhone. An iPad shows none: there an open, empty search looks like a closed
    /// one apart from the cursor, so the keyboard check is the one that counts.
    private var searchCloseButton: XCUIElement? {
        ["close", "Close", "Cancel"].map { app.buttons[$0] }.first { $0.exists && $0.isHittable }
    }

    private func closeSearch() { searchCloseButton?.tap() }

    /// Opens the search on the screen in front and waits for the keyboard to settle, so the next tap isn't lost
    /// while it slides in. On an iPhone, checks the close button shows, so the "search is closed" checks below
    /// mean something.
    private func openSearch(_ why: String) {
        if !search.isHittable { app.swipeDown() }      // Home's box can scroll away with the list
        search.tap()
        XCTAssertTrue(waitForFocus(search, true), "the search opens \(why)")
        _ = app.keyboards.firstMatch.waitForExistence(timeout: 3)
        sleep(1)
        if !isPad { XCTAssertNotNil(searchCloseButton, "the open search shows its close button \(why)") }
    }

    // MARK: 1. Leaving search, then coming back

    /// In AmritBani and ShirdiVani, whose Home came from GitaVani's, iOS turned Home's search back on, empty,
    /// with the keyboard up, when the keyboard was still up as Home went away (found Dec 5). GitaVani had it too:
    /// on an iPhone, open search, tap a chapter, Back (Dec 8). With nothing typed, the ways out are the rows a
    /// person can reach above the keyboard, and on an iPad the bar's buttons (an iPhone hides them while
    /// searching). Each must bring Home back with its search closed, no keyboard and its bar buttons. After a
    /// result, the search and its results stay, without the keyboard.
    func testHomeSearchClosesWhenLeaving() throws {
        launch(["-lastReadChapter", "2", "-lastReadVerse", "1", "-lastReadScreen", "chapter"])  // Continue Reading shows
        XCTAssertTrue(onHome.waitForExistence(timeout: 20), "Home shows the chapters")
        var doors: [(name: String, door: () -> XCUIElement, title: String)] = []
        if isPad {
            for name in ["Help", "Favorites", "Settings"] {
                doors.append((name, { self.app.navigationBars.buttons[name] }, name))
            }
        }
        doors.append(("Continue Reading", {
            self.app.buttons.matching(NSPredicate(format: "label BEGINSWITH 'Continue Reading'")).firstMatch
        }, "Chapter 2"))
        doors.append(("the chapter 1 row", { self.app.buttons["chapter.row.1"] }, "Chapter 1"))
        doors.append(("the chapter 2 row", { self.app.buttons["chapter.row.2"] }, "Chapter 2"))
        for (name, door, title) in doors {
            openSearch("before \(name)")
            keep("Home searching, before \(name)")
            XCTAssertTrue(door().waitForExistence(timeout: 5) && door().isHittable, "\(name) can be tapped while searching")
            door().tap()
            if isPad && !app.navigationBars[title].waitForExistence(timeout: 4) {
                // On an iPad, iOS sometimes spends the first tap on a bar button ending the search's typing, and
                // the screen doesn't open (seen Dec 8 with the fix in and with it taken out). A reader taps again.
                keep("iPad: the first tap on \(name) only ended the search")
                door().tap()
            }
            XCTAssertTrue(app.navigationBars[title].waitForExistence(timeout: 10), "\(name) opened")
            goBack()
            XCTAssertTrue(onHome.waitForExistence(timeout: 10), "back home from \(name)")
            sleep(1)
            keep("Home after \(name) and Back")
            XCTAssertFalse(anySearchHasFocus, "after \(name) and Back, Home's search has no keyboard")
            XCTAssertNil(searchCloseButton, "after \(name) and Back, Home's search is closed")
            let settings = app.navigationBars.buttons["Settings"]
            XCTAssertTrue(settings.exists && settings.isHittable, "after \(name) and Back, Home's bar buttons are back")
        }

        // A result: the search and its results stay for the reader coming back, without the keyboard.
        openSearch("before a result")
        search.typeText("dharma")
        let result = app.buttons.matching(NSPredicate(format: "label BEGINSWITH 'Chapter ' AND label CONTAINS 'Verse '")).firstMatch
        XCTAssertTrue(result.waitForExistence(timeout: 5), "the search lists a verse")
        keep("Home searching for dharma")
        result.tap()
        XCTAssertTrue(app.navigationBars.buttons["BackButton"].waitForExistence(timeout: 10), "the verse screen opened")
        goBack()
        XCTAssertTrue(result.waitForExistence(timeout: 10), "back on Home, the results are still there")
        sleep(1)
        keep("Home after a result and Back")
        XCTAssertFalse(anySearchHasFocus, "after a result and Back, Home's search has no keyboard")
    }

    /// A chapter's search stays at the top of the reading view. While it's open, the bar's Favorites and
    /// Settings and its back button are hidden on iPhone and iPad alike, so a verse (a result) is the way out to
    /// test here. Coming back, the search and its words stay and the keyboard doesn't. Without the fix, the
    /// keyboard came back in one run of two (Dec 8), so this test can pass without it: it guards the fix rather
    /// than proving the bug. A swipe back to Home with the search open is checked by hand on a phone: on the
    /// Simulator a drag from the left edge opened the verse under it instead.
    func testChapterSearchKeepsNoKeyboardAfterAVerse() throws {
        launch(["-GVOpenChapter", "2"])
        let chapter = app.navigationBars["Chapter 2"]
        XCTAssertTrue(chapter.waitForExistence(timeout: 20), "chapter 2 opened")
        openSearch("before a verse")
        search.typeText("arjuna")
        sleep(1)
        keep("Chapter 2 searching for arjuna")
        let verse = app.buttons.matching(NSPredicate(format: "label BEGINSWITH 'Verse '")).firstMatch
        XCTAssertTrue(verse.waitForExistence(timeout: 5), "the search lists a verse")
        verse.tap()
        XCTAssertTrue(app.navigationBars.buttons["BackButton"].waitForExistence(timeout: 10), "the verse screen opened")
        keep("Verse screen from the chapter's search")
        goBack()
        XCTAssertTrue(chapter.waitForExistence(timeout: 10), "back in chapter 2 from the verse")
        sleep(1)
        keep("Chapter 2 after a verse and Back")
        XCTAssertFalse(anySearchHasFocus, "after a verse and Back, the chapter's search has no keyboard")
        XCTAssertEqual(search.value as? String, "arjuna", "the chapter's search keeps its words")
    }

    // MARK: 2. Fixes from the Dec 8 inventory (docs/android-1.2-spec.md 14)

    /// The count line above Home's results ("12 results").
    private var resultCount: XCUIElement {
        app.staticTexts.matching(NSPredicate(format: "label ENDSWITH ' results' OR label ENDSWITH ' result'")).firstMatch
    }

    /// Home matched the query with its spaces, so "dharma " found only the places where a space followed. A
    /// trailing space must not change the results.
    func testHomeSearchIgnoresATrailingSpace() throws {
        launch()
        XCTAssertTrue(onHome.waitForExistence(timeout: 20), "Home shows the chapters")
        openSearch("for dharma")
        search.typeText("dharma")
        XCTAssertTrue(resultCount.waitForExistence(timeout: 5), "the search counts its results")
        sleep(2)                                        // past the 300 ms wait, so the count is for "dharma"
        let without = resultCount.label
        search.typeText(" ")
        sleep(2)                                        // past the 300 ms wait before searching
        keep("Home searching for 'dharma ' with a trailing space")
        XCTAssertTrue(resultCount.exists, "a trailing space still shows results")
        XCTAssertEqual(resultCount.label, without, "a trailing space doesn't change the results")
    }

    /// VoiceOver had no name for Settings' transliteration switch or its font size slider.
    func testSettingsControlsHaveNames() throws {
        launch(["-GVOpenVerse", "settings"])
        XCTAssertTrue(app.navigationBars["Settings"].waitForExistence(timeout: 20), "Settings opened")
        keep("Settings")
        let transliteration = app.switches.matching(NSPredicate(format: "label BEGINSWITH 'Transliteration'")).firstMatch
        XCTAssertTrue(transliteration.exists, "the transliteration switch is named")
        XCTAssertTrue(app.sliders["Font Size"].exists, "the font size slider is named")
    }

    /// A quick double tap on Continue Reading opens the screens once, so two Backs reach Home. On Android it
    /// stacked the chapter twice (found Dec 9); the ios-testing card checks a bug in every app the same day.
    func testDoubleTapOnContinueReadingOpensOnce() throws {
        launch(["-lastReadChapter", "2", "-lastReadVerse", "30", "-lastReadScreen", "verse"])
        XCTAssertTrue(onHome.waitForExistence(timeout: 20), "Home shows the chapters")
        let banner = app.buttons.matching(NSPredicate(format: "label BEGINSWITH 'Continue Reading'")).firstMatch
        XCTAssertTrue(banner.waitForExistence(timeout: 5), "Continue Reading shows")
        banner.doubleTap()
        XCTAssertTrue(app.staticTexts["Chapter 2, Verse 30"].waitForExistence(timeout: 10), "the verse opened")
        goBack()
        XCTAssertTrue(app.navigationBars["Chapter 2"].waitForExistence(timeout: 10), "Back lands in the chapter")
        goBack()
        XCTAssertTrue(onHome.waitForExistence(timeout: 10), "a second Back reaches Home")
        sleep(2)
        keep("Home after a double tap on Continue Reading and two Backs")
        XCTAssertTrue(onHome.isHittable, "Home stays in front: no second chapter opened the verse again")
    }
}
