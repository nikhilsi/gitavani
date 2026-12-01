// swift-tools-version: 6.0
// Test harness for the reading view's rules (docs/reading-view-spec.md). The source is the app's own file,
// linked in at Sources/ReadingLogic/ReadingLogic.swift. The app and the tests compile the same code.
// Run: cd ios/ReadingLogicTests && swift test
import PackageDescription

let package = Package(
    name: "ReadingLogicTests",
    platforms: [.macOS(.v14)],
    targets: [
        .target(name: "ReadingLogic", path: "Sources/ReadingLogic"),
        .testTarget(name: "ReadingLogicTests", dependencies: ["ReadingLogic"], path: "Tests/ReadingLogicTests"),
    ]
)
