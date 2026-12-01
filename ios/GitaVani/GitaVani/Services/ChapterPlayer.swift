import AVFoundation
import MediaPlayer
import UIKit

/// Listen and read along (docs/reading-view-spec.md 5): plays a chapter's verses back to back from the
/// bundled recordings. The verses are a plain array with an index. The queue player holds only the verse
/// playing and the next one, always as fresh items (AmritBani's pattern). One instance, owned by the app;
/// the reading view loads it and unloads it when it goes away. It keeps playing with the phone locked or
/// another app in front, with play, pause, next and previous on the lock screen.
@Observable
final class ChapterPlayer {
    /// The chapter loaded, while a verse is playing or paused.
    private(set) var chapter: Int?
    /// The verse playing or paused.
    private(set) var verseId: String?
    private(set) var isPlaying = false
    /// The chapter that last played to its end, so Play starts again from verse 1 (spec 5.2).
    private(set) var endedChapter: Int?
    /// The word being recited in the current verse (#688). Only the highlighted verse reads it, so a new
    /// word redraws that one verse.
    private(set) var litWord: ReadingLogic.WordPosition?

    var speed: Float {
        didSet {
            UserDefaults.standard.set(speed, forKey: "playbackSpeed")
            player?.defaultRate = speed
            if isPlaying { player?.rate = speed }
            updateNowPlaying()
        }
    }

    /// Each verse's line starts and word starts, set by the reading view for its chapter (#688).
    @ObservationIgnored var timings: [String: (lineStarts: [Double], lineEnds: [Double], words: [[Double]?])] = [:]

    @ObservationIgnored private var verseIds: [String] = []
    @ObservationIgnored private var index = 0
    @ObservationIgnored private var player: AVQueuePlayer?
    @ObservationIgnored private var currentItem: AVPlayerItem?
    @ObservationIgnored private var queuedItem: AVPlayerItem?
    @ObservationIgnored private var itemObservers: [ObjectIdentifier: NSObjectProtocol] = [:]
    @ObservationIgnored private var sessionObservers: [NSObjectProtocol] = []
    @ObservationIgnored private var timeObserver: Any?
    @ObservationIgnored private var wasPlayingBeforeInterruption = false
    /// True once this player activated the audio session, so it never gives up a session it didn't take
    /// (breaker B15).
    @ObservationIgnored private var ownsSession = false
    @ObservationIgnored private var remoteConfigured = false
    /// The current verse's length once its file is read, for the lock screen (breaker C3).
    @ObservationIgnored private var currentDuration: Double?

    /// No audio work here (review S10): the player and its observers are made on first use.
    init() {
        speed = ReadingLogic.savedSpeed(UserDefaults.standard.float(forKey: "playbackSpeed"))
    }

    func isLoaded(chapter: Int) -> Bool { self.chapter == chapter && verseId != nil }

    /// The verse playing or paused, as an index into the chapter, while loaded.
    var position: Int? { verseId == nil ? nil : index }

    // MARK: - Controls

    /// Play: resume this chapter if it's paused, else start it at `index`.
    func play(chapter: Int, verseIds: [String], from index: Int) {
        if !isLoaded(chapter: chapter) {
            load(chapter: chapter, verseIds: verseIds, at: index)
        }
        resume()
    }

    /// Play from a given verse, loaded or not ("Play from This Verse").
    func start(chapter: Int, verseIds: [String], at index: Int) {
        load(chapter: chapter, verseIds: verseIds, at: index)
        resume()
    }

    func pause() {
        guard isPlaying else { return }
        player?.pause()
        setPlaying(false)
        deactivateSession()
        updateNowPlaying()              // the lock screen's clock stops and its button turns to Play (breaker C2)
    }

    /// Next and Previous work before the first Play and while paused: they move the place and keep it
    /// paused (spec 5.2). `start` is where Play would start when nothing is loaded.
    func next(chapter: Int, verseIds: [String], start: Int) {
        let from = isLoaded(chapter: chapter) ? index : start
        guard let target = ReadingLogic.nextIndex(current: from, count: verseIds.count) else { return }
        move(chapter: chapter, verseIds: verseIds, to: target)
    }

    func previous(chapter: Int, verseIds: [String], start: Int) {
        if isLoaded(chapter: chapter) {
            move(chapter: chapter, verseIds: verseIds, to: ReadingLogic.previousIndex(current: index, elapsed: listened))
        } else {
            move(chapter: chapter, verseIds: verseIds, to: ReadingLogic.previousIndex(current: start, elapsed: 0))
        }
    }

    /// Seconds of listening into the current verse: media time over the speed, so the 2-second rule for
    /// Previous means the same at 0.25x as at 1x (breaker B16).
    private var listened: Double {
        let media = player?.currentTime().seconds ?? 0
        return media.isFinite ? media / Double(max(speed, 0.25)) : 0
    }

    /// Leaving the reading view or opening search (spec 5.8).
    func unload() {
        player?.pause()
        player?.removeAllItems()
        clearItems()
        removeTimeObserver()
        chapter = nil
        verseId = nil
        litWord = nil
        endedChapter = nil          // a later visit starts where the reader is (breaker B6)
        setPlaying(false)
        wasPlayingBeforeInterruption = false
        deactivateSession()
        updateNowPlaying()
    }

    // MARK: - Queue

    private func move(chapter: Int, verseIds: [String], to target: Int) {
        let keepPlaying = isPlaying && isLoaded(chapter: chapter)
        load(chapter: chapter, verseIds: verseIds, at: target)
        if keepPlaying { resume() }
    }

    private func load(chapter: Int, verseIds: [String], at target: Int) {
        guard verseIds.indices.contains(target) else { return }
        let player = makePlayerIfNeeded()
        player.pause()
        player.removeAllItems()
        clearItems()
        self.chapter = chapter
        self.verseIds = verseIds
        endedChapter = nil
        index = target
        verseId = verseIds[target]
        litWord = nil
        guard let item = makeItem(verseIds[target]) else { return }
        currentItem = item
        observeEnd(of: item)
        player.insert(item, after: nil)
        queueNext()
        addTimeObserver()
        loadDuration(of: item)
        updateNowPlaying()
    }

    /// Reads the verse's length, then tells the lock screen. A new item doesn't know it yet (breaker C3).
    private func loadDuration(of item: AVPlayerItem) {
        currentDuration = nil
        Task { @MainActor [weak self, weak item] in
            guard let item, let duration = try? await item.asset.load(.duration) else { return }
            guard let self, item === self.currentItem, duration.seconds.isFinite else { return }
            self.currentDuration = duration.seconds
            self.updateNowPlaying()
        }
    }

    /// Queues the verse after the current one, if there is one.
    private func queueNext() {
        guard let player, verseIds.indices.contains(index + 1), let item = makeItem(verseIds[index + 1]) else {
            queuedItem = nil
            return
        }
        queuedItem = item
        observeEnd(of: item)
        player.insert(item, after: currentItem)
    }

    private func resume() {
        guard let player, currentItem != nil else { return }
        activateSession()
        configureRemoteCommandsIfNeeded()
        player.defaultRate = speed          // play() starts at defaultRate (iOS 16 and later)
        player.play()
        setPlaying(true)
        updateNowPlaying()
    }

    /// A verse ended. AVQueuePlayer has already moved on to the queued verse, if any.
    private func itemEnded(_ item: AVPlayerItem) {
        guard item === currentItem else { return }
        stopObserving(item)                 // one observer per verse in the queue, not one per verse played (B17)
        guard let next = queuedItem else {
            reachedEnd()
            return
        }
        index += 1
        verseId = verseIds[index]
        litWord = nil
        currentItem = next
        queuedItem = nil
        queueNext()
        loadDuration(of: next)
        updateNowPlaying()
    }

    /// The chapter's last verse ended. AVQueuePlayer keeps its rate when the queue empties, so pause it
    /// first (AmritBani re-review finding 1).
    private func reachedEnd() {
        let finished = chapter
        unload()
        endedChapter = finished
    }

    private func makePlayerIfNeeded() -> AVQueuePlayer {
        if let player { return player }
        let player = AVQueuePlayer()
        player.actionAtItemEnd = .advance
        player.defaultRate = speed
        self.player = player
        observeSession()
        return player
    }

    private func makeItem(_ verseId: String) -> AVPlayerItem? {
        guard let url = Bundle.main.url(forResource: verseId, withExtension: "mp3") else { return nil }
        let item = AVPlayerItem(url: url)
        item.audioTimePitchAlgorithm = .timeDomain      // natural pitch at every speed (the default since iOS 15)
        return item
    }

    private func observeEnd(of item: AVPlayerItem) {
        let observer = NotificationCenter.default.addObserver(
            forName: AVPlayerItem.didPlayToEndTimeNotification, object: item, queue: .main
        ) { [weak self, weak item] _ in
            MainActor.assumeIsolated {
                guard let self, let item else { return }
                self.itemEnded(item)
            }
        }
        itemObservers[ObjectIdentifier(item)] = observer
    }

    private func stopObserving(_ item: AVPlayerItem) {
        if let observer = itemObservers.removeValue(forKey: ObjectIdentifier(item)) {
            NotificationCenter.default.removeObserver(observer)
        }
    }

    private func clearItems() {
        itemObservers.values.forEach(NotificationCenter.default.removeObserver)
        itemObservers = [:]
        currentItem = nil
        queuedItem = nil
    }

    private func setPlaying(_ playing: Bool) {
        isPlaying = playing
        // Keep the screen on while reading along. A paused reader can let it sleep (spec 5.7).
        UIApplication.shared.isIdleTimerDisabled = playing
    }

    // MARK: - The word being recited (#688)

    /// Ten times a second while loaded. It publishes only when the word changes.
    private func addTimeObserver() {
        guard let player, timeObserver == nil else { return }
        timeObserver = player.addPeriodicTimeObserver(forInterval: CMTime(value: 1, timescale: 10), queue: .main) {
            [weak self] time in
            MainActor.assumeIsolated { self?.tick(time.seconds) }
        }
    }

    private func removeTimeObserver() {
        if let timeObserver { player?.removeTimeObserver(timeObserver) }
        timeObserver = nil
    }

    private func tick(_ seconds: Double) {
        // The clock belongs to our verse only (AmritBani sets-review finding 1). Nobody sees the word with
        // the phone locked, so it isn't worked out then (breaker C12).
        guard let player, player.currentItem === currentItem, let verseId, seconds.isFinite,
              UIApplication.shared.applicationState != .background else { return }
        let word = timings[verseId].flatMap {
            ReadingLogic.litWord(at: seconds, lineStarts: $0.lineStarts, lineEnds: $0.lineEnds, words: $0.words)
        }
        if word != litWord { litWord = word }
    }

    // MARK: - Audio session, calls and headphones (spec 5.7)

    private func activateSession() {
        do {
            try AVAudioSession.sharedInstance().setActive(true)
            ownsSession = true          // only once it worked (breaker C14)
        } catch {
            #if DEBUG
            print("ChapterPlayer: session not activated: \(error)")
            #endif
        }
    }

    /// Lets other apps' audio resume.
    private func deactivateSession() {
        guard ownsSession else { return }
        ownsSession = false
        try? AVAudioSession.sharedInstance().setActive(false, options: .notifyOthersOnDeactivation)
    }

    private func observeSession() {
        let center = NotificationCenter.default
        sessionObservers.append(center.addObserver(forName: AVAudioSession.interruptionNotification, object: nil,
                                                   queue: .main) { [weak self] note in
            let type = (note.userInfo?[AVAudioSessionInterruptionTypeKey] as? UInt).flatMap(AVAudioSession.InterruptionType.init)
            let options = AVAudioSession.InterruptionOptions(
                rawValue: note.userInfo?[AVAudioSessionInterruptionOptionKey] as? UInt ?? 0)
            MainActor.assumeIsolated {
                guard let self, let type else { return }
                switch type {
                case .began:
                    // iOS has paused the player. Resume later only what was playing (AmritBani player-review 3).
                    self.wasPlayingBeforeInterruption = self.isPlaying
                    if self.isPlaying {
                        self.setPlaying(false)
                        self.updateNowPlaying()
                    }
                case .ended:
                    if options.contains(.shouldResume) && self.wasPlayingBeforeInterruption { self.resume() }
                    self.wasPlayingBeforeInterruption = false
                @unknown default:
                    break
                }
            }
        })
        // Media services reset (rare): every player object is dead. Start clean; the next Play builds anew.
        sessionObservers.append(center.addObserver(forName: AVAudioSession.mediaServicesWereResetNotification,
                                                   object: nil, queue: .main) { [weak self] _ in
            MainActor.assumeIsolated {
                guard let self else { return }
                self.unload()
                self.removeTimeObserver()
                self.player = nil
                self.ownsSession = false
            }
        })
        sessionObservers.append(center.addObserver(forName: AVAudioSession.routeChangeNotification, object: nil,
                                                   queue: .main) { [weak self] note in
            let reason = (note.userInfo?[AVAudioSessionRouteChangeReasonKey] as? UInt)
                .flatMap(AVAudioSession.RouteChangeReason.init)
            MainActor.assumeIsolated {
                if reason == .oldDeviceUnavailable { self?.pause() }      // headphones out: stop, don't blare
            }
        })
    }

    // MARK: - Lock screen and Control Center (AmritBani spec 5)

    private func configureRemoteCommandsIfNeeded() {
        guard !remoteConfigured else { return }
        remoteConfigured = true
        let c = MPRemoteCommandCenter.shared()
        // Disabled whenever no chapter is loaded (updateNowPlaying), so they never claim success for doing
        // nothing (breaker C5). The work hops to the main actor, as in AmritBani.
        c.playCommand.addTarget { [weak self] _ in
            Task { @MainActor in self?.resume() }
            return .success
        }
        c.pauseCommand.addTarget { [weak self] _ in
            Task { @MainActor in self?.pause() }
            return .success
        }
        c.togglePlayPauseCommand.addTarget { [weak self] _ in
            Task { @MainActor in
                guard let self else { return }
                if self.isPlaying { self.pause() } else { self.resume() }
            }
            return .success
        }
        c.nextTrackCommand.addTarget { [weak self] _ in
            Task { @MainActor in self?.stepFromRemote(by: 1) }
            return .success
        }
        c.previousTrackCommand.addTarget { [weak self] _ in
            Task { @MainActor in self?.stepFromRemote(by: -1) }
            return .success
        }
    }

    /// Next or previous verse from the lock screen, headphones or Control Center.
    private func stepFromRemote(by step: Int) {
        guard let chapter, verseId != nil else { return }
        if step > 0 {
            next(chapter: chapter, verseIds: verseIds, start: index)
        } else {
            previous(chapter: chapter, verseIds: verseIds, start: index)
        }
    }

    /// The app icon on the lock screen.
    private static let artwork: MPMediaItemArtwork? = UIImage(named: "NowPlayingArt").map { image in
        MPMediaItemArtwork(boundsSize: image.size) { _ in image }
    }

    /// "Chapter 2, Verse 47", with the verse's length and place. Set on every change of verse, state or
    /// speed, so the lock screen's clock stays right: iOS moves it by the rate, which is 0 while paused.
    private func updateNowPlaying() {
        let c = MPRemoteCommandCenter.shared()
        guard let chapter, let verseId, player != nil, let currentItem else {
            MPNowPlayingInfoCenter.default().nowPlayingInfo = nil
            for command in [c.playCommand, c.pauseCommand, c.togglePlayPauseCommand, c.nextTrackCommand,
                            c.previousTrackCommand] {
                command.isEnabled = false
            }
            return
        }
        for command in [c.playCommand, c.pauseCommand, c.togglePlayPauseCommand] { command.isEnabled = true }
        let verse = verseId.split(separator: ".").last.map(String.init) ?? ""
        var info: [String: Any] = [
            MPMediaItemPropertyTitle: "Chapter \(chapter), Verse \(verse)",
            MPMediaItemPropertyAlbumTitle: "Bhagavad Gita",
            MPMediaItemPropertyArtist: "GitaVani",
            MPNowPlayingInfoPropertyPlaybackRate: isPlaying ? Double(speed) : 0.0,
            MPNowPlayingInfoPropertyDefaultPlaybackRate: Double(speed),
        ]
        // The verse's own clock: right after a verse ends, the player's clock is still on the old one (C1).
        let elapsed = currentItem.currentTime().seconds
        info[MPNowPlayingInfoPropertyElapsedPlaybackTime] = elapsed.isFinite ? elapsed : 0
        if let duration = currentDuration ?? Optional(currentItem.duration.seconds), duration.isFinite {
            info[MPMediaItemPropertyPlaybackDuration] = duration
        }
        if let artwork = Self.artwork { info[MPMediaItemPropertyArtwork] = artwork }
        MPNowPlayingInfoCenter.default().nowPlayingInfo = info
        c.nextTrackCommand.isEnabled = index + 1 < verseIds.count
        c.previousTrackCommand.isEnabled = true
    }
}
