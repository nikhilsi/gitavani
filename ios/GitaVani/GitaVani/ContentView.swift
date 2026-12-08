//
//  ContentView.swift
//  GitaVani
//
//  Created by Nikhil Singhal on 2/11/26.
//

import SwiftUI

struct ContentView: View {
    let dataService: GitaDataService
    let themeManager: ThemeManager
    let settings: AppSettings
    let readingProgress: ReadingProgress
    let audioService: AudioService
    let learnProgress: LearnProgress
    let chapterPlayer: ChapterPlayer

    @State private var navigationPath = NavigationPath()
    @AppStorage("hasSeenOnboarding") private var hasSeenOnboarding = false
    @State private var showOnboarding = false
    @ScaledMetric(relativeTo: .body) private var dynamicTypeBase: CGFloat = 16

    var theme: AppTheme { themeManager.currentTheme }

    /// Every screen opens and closes through this path, so the keyboard goes away first, in one place. With a
    /// search's keyboard still up as its screen went away, iOS brought the keyboard back on return: Home's
    /// search reopened empty, and a chapter's covered its results. AmritBani and ShirdiVani, whose Home came
    /// from GitaVani's, found it on Dec 5 (#728). Putting it away after the screen changed was too late there.
    private var path: Binding<NavigationPath> {
        Binding(
            get: { navigationPath },
            set: { newPath in
                UIApplication.shared.sendAction(#selector(UIResponder.resignFirstResponder), to: nil, from: nil, for: nil)
                navigationPath = newPath
            }
        )
    }

    var body: some View {
        NavigationStack(path: path) {
            if dataService.isLoaded {
                ChapterListView(
                    dataService: dataService,
                    themeManager: themeManager,
                    settings: settings,
                    readingProgress: readingProgress,
                    navigationPath: path
                )
                .navigationDestination(for: ChapterPlace.self) { place in
                    ChapterDetailView(
                        chapterNumber: place.chapter,
                        initialVerse: place.verse,
                        openVerse: place.openVerse,
                        dataService: dataService,
                        themeManager: themeManager,
                        settings: settings,
                        readingProgress: readingProgress,
                        chapterPlayer: chapterPlayer,
                        navigationPath: path
                    )
                }
                .navigationDestination(for: String.self) { route in
                    if route == "settings" {
                        SettingsView(
                            themeManager: themeManager,
                            settings: settings
                        )
                    } else if route == "help" {
                        HelpView(theme: theme)
                    } else if route == "about" {
                        AboutView(theme: theme)
                    } else if route == "favorites" {
                        FavoritesView(
                            dataService: dataService,
                            themeManager: themeManager,
                            settings: settings
                        )
                    } else {
                        VerseDetailView(
                            initialVerseId: route,
                            dataService: dataService,
                            themeManager: themeManager,
                            settings: settings,
                            readingProgress: readingProgress,
                            audioService: audioService,
                            learnProgress: learnProgress
                        )
                    }
                }
            } else if let error = dataService.loadError {
                VStack(spacing: 16) {
                    Image(systemName: "exclamationmark.triangle")
                        .font(.system(size: 48))
                        .foregroundStyle(theme.secondaryTextColor)
                    Text("Unable to Load")
                        .font(.title2)
                        .fontWeight(.semibold)
                    Text(error)
                        .font(.subheadline)
                        .foregroundStyle(theme.secondaryTextColor)
                        .multilineTextAlignment(.center)
                        .padding(.horizontal, 32)
                }
            } else {
                ProgressView {
                    Text("Loading...")
                        .foregroundStyle(theme.secondaryTextColor)     // not the system's light gray (#728)
                }
            }
        }
        .tint(theme.accentColor)
        .preferredColorScheme(themeManager.isDarkTheme ? .dark : .light)
        .fullScreenCover(isPresented: $showOnboarding) {
            OnboardingView {
                hasSeenOnboarding = true
                showOnboarding = false
            }
        }
        .onAppear {
            if !hasSeenOnboarding {
                showOnboarding = true
            }
            settings.dynamicTypeScale = dynamicTypeBase / 16.0
        }
        .onChange(of: dynamicTypeBase) { _, newValue in
            settings.dynamicTypeScale = newValue / 16.0
        }
        #if DEBUG
        .onChange(of: dataService.isLoaded) { _, loaded in
            // Screenshot aids for debug builds: "-GVOpenChapter 2" or "-GVOpenChapter 2.47" opens a chapter's
            // reading view, at that verse. "-GVOpenVerse BG2.47" opens a verse (on top of the chapter, if both).
            let args = ProcessInfo.processInfo.arguments
            if loaded, let i = args.firstIndex(of: "-GVOpenChapter"), i + 1 < args.count {
                let parts = args[i + 1].split(separator: ".").compactMap { Int($0) }
                if let chapter = parts.first {
                    navigationPath.append(ChapterPlace(chapter: chapter, verse: parts.count > 1 ? parts[1] : nil))
                }
            }
            if loaded, let i = args.firstIndex(of: "-GVOpenVerse"), i + 1 < args.count {
                navigationPath.append(args[i + 1])
            }
            // "-GVBackAfter 4": press Back once, that many seconds after launch.
            if loaded, let i = args.firstIndex(of: "-GVBackAfter"), i + 1 < args.count, let seconds = Double(args[i + 1]) {
                Task {
                    try? await Task.sleep(for: .seconds(seconds))
                    if !navigationPath.isEmpty { navigationPath.removeLast() }
                }
            }
        }
        .overlay {
            // Learn's listener check on a real phone: see ListenerSelfTest.swift.
            if ProcessInfo.processInfo.arguments.contains("-GVListenerSelfTest") {
                ListenerSelfTestView()
            }
        }
        #endif
    }
}
