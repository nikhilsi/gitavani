package com.nikhilsi.gitavani.audio

import android.content.ComponentName
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The screens' handle on the chapter player (spec 6.3, "who owns what"). MainActivity connects it in onStart and
 * releases it in onStop; the service keeps playing in between. Until it connects, the player bar's controls are off.
 * Call it on the main thread.
 */
class ChapterPlayerConnection(private val context: Context) {

    /** What the player bar shows. [chapter] is null when nothing is loaded. */
    data class State(
        val connected: Boolean = false,
        val chapter: Int? = null,
        val index: Int = 0,
        val count: Int = 0,
        val playing: Boolean = false,
        val speed: Float = 1f,
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state

    private var future: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null

    /**
     * Set by the debug hook that opens a chapter and plays it (spec 4.2.7). Compose state, so the chapter screen sees
     * it whether it is set before or after the player connects.
     */
    var playWhenConnected by mutableStateOf(false)

    /** An unload asked for before the controller connected, done once it does (breaker steps 5-6, finding 9). */
    private var unloadOnConnect = false

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = publish()
    }

    fun connect() {
        if (future != null) return
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val pending = MediaController.Builder(context, token).buildAsync()
        future = pending
        pending.addListener({
            if (future !== pending) return@addListener
            controller = runCatching { pending.get() }.getOrNull()?.also { it.addListener(listener) }
            if (unloadOnConnect) {
                unloadOnConnect = false
                unload()
            }
            publish()
        }, ContextCompat.getMainExecutor(context))
    }

    fun disconnect() {
        controller?.removeListener(listener)
        future?.let { MediaController.releaseFuture(it) }
        future = null
        controller = null
        _state.value = State()
    }

    /** Play or Pause for [chapter]. Not loaded: loads [verseIds] at [startIndex] and plays at the saved [speed]. */
    fun playPause(chapter: Int, verseIds: List<String>, startIndex: Int, speed: Float) {
        val c = controller ?: return
        if (_state.value.chapter == chapter) {
            if (c.playWhenReady) c.pause() else c.play()
        } else {
            load(c, verseIds, startIndex, speed)
        }
    }

    /** Play from This Verse: loads at [index] and plays, whatever was loaded. */
    fun playFrom(verseIds: List<String>, index: Int, speed: Float) {
        load(controller ?: return, verseIds, index, speed)
    }

    /** Where the loaded verse is, in milliseconds of its own recording, for word follow (spec 6.4). */
    fun position(): Long? = controller?.takeIf { it.mediaItemCount > 0 }?.currentPosition

    /** Next and Previous for the loaded chapter; moving keeps playing or paused (PT 2.1.2). */
    fun next() { controller?.seekToNext() }
    fun previous() { controller?.seekToPrevious() }

    /** Applies at once, playing or not, with natural pitch. */
    fun setSpeed(speed: Float) { controller?.playbackParameters = PlaybackParameters(speed, 1f) }

    /**
     * Stops and empties the player, which also takes down the notification (spec 6.3.4). It also forgets a chapter
     * that ended, so a later visit starts where the reader is, as on iOS (ChapterPlayer.swift, breaker B6).
     */
    fun unload() {
        ChapterPlayback.endedChapter.value = null
        val c = controller
        if (c == null) {
            unloadOnConnect = true
            return
        }
        if (c.mediaItemCount == 0) return
        c.stop()
        c.clearMediaItems()
    }

    private fun load(c: MediaController, verseIds: List<String>, index: Int, speed: Float) {
        ChapterPlayback.endedChapter.value = null
        // The saved speed is the one source: a service that outlived the screens may still hold an older one.
        c.playbackParameters = PlaybackParameters(speed, 1f)
        c.setMediaItems(verseIds.map { MediaItem.Builder().setMediaId(it).build() }, index, 0)
        c.prepare()
        c.play()
    }

    private fun publish() {
        val c = controller
        if (c == null) {
            _state.value = State()
            return
        }
        _state.value = State(
            connected = true,
            chapter = ChapterPlayback.place(c.currentMediaItem?.mediaId)?.first,
            index = c.currentMediaItemIndex,
            count = c.mediaItemCount,
            // Not while a call's ring or the assistant holds the audio for a moment: the bar shows Play then, as on iOS.
            playing = c.playWhenReady && c.playbackSuppressionReason == Player.PLAYBACK_SUPPRESSION_REASON_NONE &&
                (c.playbackState == Player.STATE_READY || c.playbackState == Player.STATE_BUFFERING),
            speed = c.playbackParameters.speed,
        )
    }
}

/** The connection MainActivity owns, for the screens that need it. */
val LocalChapterPlayer = staticCompositionLocalOf<ChapterPlayerConnection> { error("no chapter player") }
