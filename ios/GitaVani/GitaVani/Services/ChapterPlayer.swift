import AVFoundation
import UIKit

/// Listen and read along (docs/reading-view-spec.md 5): plays a chapter's verses back to back from the
/// bundled recordings. The verses are a plain array with an index. The queue player holds only the verse
/// playing and the next one, always as fresh items (AmritBani's pattern). One instance, owned by the app;
/// the reading view loads it and unloads it when it goes away.
@Observable
final class ChapterPlayer {
    /// The chapter loaded, while a verse is playing or paused.
    private(set) var chapter: Int?
    /// The verse playing or paused.
    private(set) var verseId: String?
    private(set) var isPlaying = false
    /// The chapter that last played to its end, so Play starts again from verse 1 (spec 5.2).
    private(set) var endedChapter: Int?

    var speed: Float {
        didSet {
            UserDefaults.standard.set(speed, forKey: "playbackSpeed")
            player?.defaultRate = speed
            if isPlaying { player?.rate = speed }
        }
    }

    @ObservationIgnored private var verseIds: [String] = []
    @ObservationIgnored private var index = 0
    @ObservationIgnored private var player: AVQueuePlayer?
    @ObservationIgnored private var currentItem: AVPlayerItem?
    @ObservationIgnored private var queuedItem: AVPlayerItem?
    @ObservationIgnored private var itemObservers: [NSObjectProtocol] = []
    @ObservationIgnored private var sessionObservers: [NSObjectProtocol] = []
    @ObservationIgnored private var wasPlayingBeforeInterruption = false

    /// No audio work here (review S10): the player and its observers are made on first use.
    init() {
        speed = ReadingLogic.savedSpeed(UserDefaults.standard.float(forKey: "playbackSpeed"))
    }

    func isLoaded(chapter: Int) -> Bool { self.chapter == chapter && verseId != nil }

    // MARK: - Controls

    /// Play: resume this chapter if it's paused, else start it at `index`.
    func play(chapter: Int, verseIds: [String], from index: Int) {
        if isLoaded(chapter: chapter) {
            resume()
        } else {
            load(chapter: chapter, verseIds: verseIds, at: index)
            resume()
        }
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
    }

    /// Next and Previous work before the first Play and while paused: they move the place and keep it
    /// paused (spec 5.2). `start` is where Play would start when nothing is loaded.
    func next(chapter: Int, verseIds: [String], start: Int) {
        let from = isLoaded(chapter: chapter) ? index : start
        guard let target = ReadingLogic.nextIndex(current: from, count: verseIds.count) else { return }
        move(chapter: chapter, verseIds: verseIds, to: target)
    }

    /// The verse playing or paused, as an index into the chapter, while loaded.
    var position: Int? { verseId == nil ? nil : index }

    func previous(chapter: Int, verseIds: [String], start: Int) {
        if isLoaded(chapter: chapter) {
            let elapsed = player?.currentTime().seconds ?? 0
            move(chapter: chapter, verseIds: verseIds, to: ReadingLogic.previousIndex(current: index, elapsed: elapsed))
        } else {
            move(chapter: chapter, verseIds: verseIds, to: ReadingLogic.previousIndex(current: start, elapsed: 0))
        }
    }

    /// Leaving the reading view, opening search, or the app going away (spec 5.8).
    func unload() {
        player?.pause()
        player?.removeAllItems()
        clearItems()
        chapter = nil
        verseId = nil
        setPlaying(false)
        wasPlayingBeforeInterruption = false
        deactivateSession()
    }

    /// iOS stops the sound when an app with no background audio mode leaves the screen. Pause, and forget
    /// whether it was playing, so a call that ends later can't restart it (spec 5.7).
    func appWentToBackground() {
        pause()
        wasPlayingBeforeInterruption = false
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
        guard let item = makeItem(verseIds[target]) else { return }
        currentItem = item
        observeEnd(of: item)
        player.insert(item, after: nil)
        queueNext()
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
        player.defaultRate = speed          // play() starts at defaultRate (iOS 16 and later)
        player.play()
        setPlaying(true)
    }

    /// A verse ended. AVQueuePlayer has already moved on to the queued verse, if any.
    private func itemEnded(_ item: AVPlayerItem) {
        guard item === currentItem else { return }
        guard let next = queuedItem else {
            reachedEnd()
            return
        }
        index += 1
        verseId = verseIds[index]
        currentItem = next
        queuedItem = nil
        queueNext()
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
        itemObservers.append(observer)
    }

    private func clearItems() {
        itemObservers.forEach(NotificationCenter.default.removeObserver)
        itemObservers = []
        currentItem = nil
        queuedItem = nil
    }

    private func setPlaying(_ playing: Bool) {
        isPlaying = playing
        // Keep the screen on while reading along. A paused reader can let it sleep (spec 5.7).
        UIApplication.shared.isIdleTimerDisabled = playing
    }

    // MARK: - Audio session, calls and headphones (spec 5.7)

    private func activateSession() {
        try? AVAudioSession.sharedInstance().setActive(true)
    }

    /// Lets other apps' audio resume.
    private func deactivateSession() {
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
                    if self.isPlaying { self.setPlaying(false) }
                case .ended:
                    if options.contains(.shouldResume) && self.wasPlayingBeforeInterruption { self.resume() }
                    self.wasPlayingBeforeInterruption = false
                @unknown default:
                    break
                }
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
}
