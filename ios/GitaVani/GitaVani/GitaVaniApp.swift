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
            // No background audio mode: iOS stops the sound when the app leaves the screen. Pause both
            // players so their buttons never say Pause over silence (docs/reading-view-spec.md 5.7).
            if phase == .background {
                chapterPlayer.appWentToBackground()
                audioService.appWentToBackground()
            }
        }
    }
}
