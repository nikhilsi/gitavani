import AVFoundation

@Observable
class AudioService: NSObject, AVAudioPlayerDelegate {
    var isPlaying = false
    var currentVerseId: String?

    private var player: AVAudioPlayer?
    /// True while a Learn lesson holds the session for recording. Stopping the reciter then must not give
    /// the session up, or the next take couldn't record.
    private var lessonMode = false

    override init() {
        super.init()
        setupAudioSession()
        observeSession()
    }

    /// Sets the category only. Activating it here would stop other apps' audio the moment GitaVani opens,
    /// so it's activated when something plays (docs/reading-view-spec.md 5.7).
    private func setupAudioSession() {
        do {
            try AVAudioSession.sharedInstance().setCategory(.playback, mode: .default)
        } catch {
            #if DEBUG
            print("AudioService: Failed to set up audio session: \(error)")
            #endif
        }
    }

    private func activateSession() {
        try? AVAudioSession.sharedInstance().setActive(true)
    }

    /// Lets other apps' audio resume. Not while a lesson is recording.
    private func deactivateSession() {
        guard !lessonMode else { return }
        try? AVAudioSession.sharedInstance().setActive(false, options: .notifyOthersOnDeactivation)
    }

    /// A call, Siri or an alarm pauses the verse; headphones coming out pause it too. iOS has already
    /// stopped the sound; this keeps the Play button honest.
    private func observeSession() {
        let center = NotificationCenter.default
        center.addObserver(forName: AVAudioSession.interruptionNotification, object: nil, queue: .main) { [weak self] note in
            let type = (note.userInfo?[AVAudioSessionInterruptionTypeKey] as? UInt).flatMap(AVAudioSession.InterruptionType.init)
            MainActor.assumeIsolated {
                guard let self, type == .began, self.isPlaying else { return }
                self.player?.pause()
                self.isPlaying = false
            }
        }
        center.addObserver(forName: AVAudioSession.routeChangeNotification, object: nil, queue: .main) { [weak self] note in
            let reason = (note.userInfo?[AVAudioSessionRouteChangeReasonKey] as? UInt)
                .flatMap(AVAudioSession.RouteChangeReason.init)
            MainActor.assumeIsolated {
                guard let self, reason == .oldDeviceUnavailable, self.isPlaying, !self.lessonMode else { return }
                self.pause()
            }
        }
    }


    func play(verseId: String) {
        // If same verse is playing, pause it
        if currentVerseId == verseId && isPlaying {
            pause()
            return
        }

        // If same verse is paused, resume it
        if currentVerseId == verseId, let player, !player.isPlaying {
            activateSession()
            player.play()
            isPlaying = true
            return
        }

        // New verse — stop current and load new
        stop()

        guard let url = Bundle.main.url(forResource: verseId, withExtension: "mp3") else {
            #if DEBUG
            print("AudioService: Audio file not found for \(verseId)")
            #endif
            return
        }

        do {
            player = try AVAudioPlayer(contentsOf: url)
            player?.delegate = self
            activateSession()
            player?.play()
            currentVerseId = verseId
            isPlaying = true
        } catch {
            #if DEBUG
            print("AudioService: Failed to play \(verseId): \(error)")
            #endif
        }
    }

    func pause() {
        player?.pause()
        isPlaying = false
        deactivateSession()
    }

    func stop() {
        lineWatch?.cancel()
        lineWatch = nil
        let hadPlayer = player != nil
        player?.stop()
        player = nil
        isPlaying = false
        currentVerseId = nil
        if hadPlayer { deactivateSession() }
    }

    /// The verse screen's single verse pauses when the app leaves the screen: the lock screen's controls
    /// belong to the chapter player, so this audio couldn't be paused from there (breaker C5). A lesson
    /// handles this itself (LessonModel.appLeftForeground).
    func appWentToBackground() {
        guard !lessonMode, isPlaying else { return }
        pause()
    }

    // MARK: - Learn

    private var lineWatch: Task<Void, Never>?

    /// Plays one stretch of a verse's recording (a line in Learn) and returns when it ends or is stopped.
    func play(verseId: String, from start: Double, to end: Double) async {
        stop()
        guard let url = Bundle.main.url(forResource: verseId, withExtension: "mp3"),
              let player = try? AVAudioPlayer(contentsOf: url) else { return }
        player.delegate = self
        player.currentTime = start
        activateSession()
        guard player.play() else { return }
        self.player = player
        currentVerseId = verseId
        isPlaying = true
        let watch = Task { [weak self] in
            while !Task.isCancelled, player.isPlaying, player.currentTime < end {
                try? await Task.sleep(for: .milliseconds(30))
            }
            guard !Task.isCancelled, let self, self.player === player else { return }
            self.stop()
        }
        lineWatch = watch
        await watch.value
    }

    /// The lesson records the learner. That needs play-and-record. Playback stays on the speaker or
    /// AirPods (A2DP) while the phone's own mic records (spec 7.1). Off restores the reading app's session.
    func setLessonMode(_ on: Bool) {
        stop()
        let session = AVAudioSession.sharedInstance()
        do {
            if on {
                lessonMode = true
                try session.setCategory(.playAndRecord, mode: .default, options: [.defaultToSpeaker, .allowBluetoothA2DP])
                try session.setActive(true)
            } else {
                lessonMode = false
                try session.setCategory(.playback, mode: .default)
                deactivateSession()
            }
        } catch {
            #if DEBUG
            print("AudioService: Failed to switch lesson mode: \(error)")
            #endif
        }
    }

    // MARK: - AVAudioPlayerDelegate

    func audioPlayerDidFinishPlaying(_ player: AVAudioPlayer, successfully flag: Bool) {
        isPlaying = false
        currentVerseId = nil
        // Learn's line playback is stopped by its own watch, which keeps the session for the next take.
        if lineWatch == nil { deactivateSession() }
    }
}
