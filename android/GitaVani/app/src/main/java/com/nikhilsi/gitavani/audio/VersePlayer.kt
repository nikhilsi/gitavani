package com.nikhilsi.gitavani.audio

import android.content.Context
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The verse player (docs/android-1.2-spec.md 6.2, PT 2.1.1): the verse screen's Play and Learn's reciter. An in-app
 * ExoPlayer with no media session and no notification; the chapter player in step 6 owns those. Always 1x.
 *
 * - Play on the loaded verse pauses or resumes it. Play on another verse starts that one from the top.
 * - At the end of the verse, or on an error, it unloads, which also gives up audio focus. The next Play starts over.
 * - It pauses when the app goes to the background and when headphones come out. A call pauses it for good:
 *   ExoPlayer would resume after a short focus loss, and iOS doesn't.
 * - A notification sound ducks it for a moment (content type music), as on iOS.
 *
 * Create it and call it on the main thread.
 */
class VersePlayer(context: Context) : DefaultLifecycleObserver {

    private val player: ExoPlayer = ExoPlayer.Builder(context.applicationContext)
        .setAudioAttributes(
            AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
            /* handleAudioFocus = */ true,
        )
        .setHandleAudioBecomingNoisy(true)
        .build()

    private val _isPlaying = MutableStateFlow(false)
    /** True while the loaded verse plays or is about to: Play shows Pause. */
    val isPlaying: StateFlow<Boolean> = _isPlaying

    private val _currentVerseId = MutableStateFlow<String?>(null)
    /** The verse loaded in the player, playing or paused; null when nothing is loaded. */
    val currentVerseId: StateFlow<String?> = _currentVerseId

    /** Counts loads, so a stretch that ended knows whether the player still holds it. */
    private var load = 0

    init {
        player.addListener(object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                _isPlaying.value = player.playWhenReady &&
                    (player.playbackState == Player.STATE_READY || player.playbackState == Player.STATE_BUFFERING)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) unload()
            }

            override fun onPlayerError(error: PlaybackException) = unload()

            override fun onPlaybackSuppressionReasonChanged(reason: Int) {
                if (reason == Player.PLAYBACK_SUPPRESSION_REASON_TRANSIENT_AUDIO_FOCUS_LOSS) player.pause()
            }
        })
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
    }

    /** The verse screen's Play button for [verseId]. */
    fun play(verseId: String) {
        if (_currentVerseId.value == verseId && player.mediaItemCount > 0) {
            if (player.playWhenReady) player.pause() else player.play()
            return
        }
        start(MediaItem.fromUri(uri(verseId)), verseId, headphonesPause = true)
    }

    fun pause() = player.pause()

    /** Stops and unloads whatever plays. */
    fun stop() = unload()

    /**
     * Learn's reciter: plays [fromSec] to [toSec] of a verse's recording and returns when the stretch ends, is
     * stopped, or pauses for any reason. Headphones coming out don't pause it, as on iOS: Learn has its own rules
     * for a take. Cancelling the caller stops it.
     */
    suspend fun playLine(verseId: String, fromSec: Double, toSec: Double) {
        val item = MediaItem.Builder()
            .setUri(uri(verseId))
            .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs((fromSec * 1000).toLong())
                    .setEndPositionMs((toSec * 1000).toLong())
                    .build()
            )
            .build()
        val mine = start(item, verseId, headphonesPause = false)
        val over = CompletableDeferred<Unit>()
        val watcher = object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                if (load != mine || !player.playWhenReady || player.playbackState == Player.STATE_ENDED ||
                    player.playbackState == Player.STATE_IDLE
                ) over.complete(Unit)
            }
        }
        player.addListener(watcher)
        try {
            over.await()
        } finally {
            player.removeListener(watcher)
            if (load == mine) unload()
        }
    }

    /** Loads [item] and plays it. Returns its load number. */
    private fun start(item: MediaItem, verseId: String, headphonesPause: Boolean): Int {
        unload()
        player.setHandleAudioBecomingNoisy(headphonesPause)
        player.setMediaItem(item)
        player.prepare()
        player.play()
        _currentVerseId.value = verseId
        return ++load
    }

    private fun unload() {
        load++
        player.stop()
        player.clearMediaItems()
        _currentVerseId.value = null
        _isPlaying.value = false
    }

    /** The app went to the background (spec 6.1.3). The process lifecycle doesn't count a rotation as that. */
    override fun onStop(owner: LifecycleOwner) = player.pause()

    fun release() {
        ProcessLifecycleOwner.get().lifecycle.removeObserver(this)
        unload()
        player.release()
    }

    private fun uri(verseId: String) = "asset:///audio/$verseId.mp3"
}
