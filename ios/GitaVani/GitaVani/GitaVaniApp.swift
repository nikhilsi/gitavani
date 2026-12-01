//
//  GitaVaniApp.swift
//  GitaVani
//
//  Created by Nikhil Singhal on 2/11/26.
//

import SwiftUI

@main
struct GitaVaniApp: App {
    @State private var dataService = GitaDataService()
    @State private var themeManager = ThemeManager()
    @State private var settings = AppSettings()
    @State private var readingProgress = ReadingProgress()
    @State private var audioService = AudioService()
    @State private var learnProgress = LearnProgress()
    @State private var chapterPlayer = ChapterPlayer()
    @Environment(\.scenePhase) private var scenePhase

    var body: some Scene {
        WindowGroup {
            ContentView(
                dataService: dataService,
                themeManager: themeManager,
                settings: settings,
                readingProgress: readingProgress,
                audioService: audioService,
                learnProgress: learnProgress,
                chapterPlayer: chapterPlayer
            )
        }
        .onChange(of: scenePhase) { _, phase in
            // The chapter keeps playing in the background (lock-screen controls). The verse screen's single
            // verse doesn't (docs/reading-view-spec.md 5.7).
            if phase == .background { audioService.appWentToBackground() }
        }
    }
}
