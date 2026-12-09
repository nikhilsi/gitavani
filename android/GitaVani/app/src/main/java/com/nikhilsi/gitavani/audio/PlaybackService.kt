package com.nikhilsi.gitavani.audio

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.ForwardingSimpleBasePlayer
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.nikhilsi.gitavani.R
import com.nikhilsi.gitavani.logic.ReadingLogic
import com.nikhilsi.gitavani.state.ReadingProgress
import kotlinx.coroutines.flow.MutableStateFlow

/** What the chapter player keeps for the screens, beyond what the player itself reports. */
object ChapterPlayback {
    /** The chapter that last played to its end. Its next Play starts at verse 1 (PT 2.1.2). */
    val endedChapter = MutableStateFlow<Int?>(null)

    /** "BG2.47" to (2, 47). */
    fun place(verseId: String?): Pair<Int, Int>? {
        val match = verseId?.let { Regex("""BG(\d+)\.(\d+)""").matchEntire(it) } ?: return null
        return match.groupValues[1].toInt() to match.groupValues[2].toInt()
    }
}

/**
 * The chapter player (docs/android-1.2-spec.md 6.3; PT 2.1.2, 2.1.5, 2.1.6). A media session service, so a chapter
 * keeps playing with the phone locked or another app in front, with Android's media controls on the lock screen and
 * in the notification. The app's screens drive it through ChapterPlayerConnection.
 *
 * - The playlist is one item per verse. The app sends verse ids; this service fills in the audio and the titles.
 * - Previous follows ReadingLogic's rule, for the app, the lock screen and headset buttons alike.
 * - Outside controllers (the notification, the lock screen, other apps) get no seeking, so the scrubber can't be
 *   dragged, as on iOS.
 * - While a verse is loaded it is saved as the reader's place, with the screen "chapter".
 * - At the end of the chapter it unloads and remembers the chapter ended.
 * - Swiping the app away stops it, as on iOS.
 */
@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {

    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val exo = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true)
            // A chapter plays on with the screen off: hold a CPU wake lock while it plays, as Media3 advises for local
            // files in the background. Released when paused or stopped.
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        exo.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                ChapterPlayback.place(mediaItem?.mediaId)?.let { (chapter, verse) ->
                    ReadingProgress.get(this@PlaybackService).update(chapter, verse, "chapter")
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    ChapterPlayback.endedChapter.value = ChapterPlayback.place(exo.currentMediaItem?.mediaId)?.first
                    exo.stop()
                    exo.clearMediaItems()
                }
            }
        })

        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this).build().apply { setSmallIcon(R.drawable.ic_notification) }
        )
        // Tapping the notification brings the app back as it was, on the chapter screen. MainActivity is singleTop,
        // so this never makes a second copy of it.
        val open = packageManager.getLaunchIntentForPackage(packageName)!!
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        session = MediaSession.Builder(this, PreviousRule(exo))
            .setSessionActivity(PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            .setCallback(Callback())
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) = pauseAllPlayersAndStopSelf()

    override fun onDestroy() {
        session?.run {
            player.release()
            release()
        }
        session = null
        super.onDestroy()
    }

    private inner class Callback : MediaSession.Callback {
        override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo): MediaSession.ConnectionResult {
            val ownScreens = controller.packageName == packageName && !session.isMediaNotificationController(controller)
            if (ownScreens) return MediaSession.ConnectionResult.AcceptedResultBuilder(session).build()
            // The notification, the lock screen and other apps: play, pause, next, previous and stop, and what's
            // playing. No seeking (the scrubber can't be dragged, as on iOS), no queue changes, repeat, shuffle or
            // speed, which would break the chapter's end and the Previous rule.
            val commands = Player.Commands.Builder().addAll(
                Player.COMMAND_PLAY_PAUSE, Player.COMMAND_PREPARE, Player.COMMAND_STOP,
                Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
                Player.COMMAND_GET_CURRENT_MEDIA_ITEM, Player.COMMAND_GET_TIMELINE, Player.COMMAND_GET_METADATA,
                Player.COMMAND_GET_AUDIO_ATTRIBUTES, Player.COMMAND_RELEASE,
            ).build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session).setAvailablePlayerCommands(commands).build()
        }

        /** Verse ids come in; the audio and the lock screen's titles are filled in here. Anything else is refused. */
        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
        ): ListenableFuture<MutableList<MediaItem>> {
            val items = mediaItems.map { verseItem(it) ?: return Futures.immediateFailedFuture(IllegalArgumentException(it.mediaId)) }
            return Futures.immediateFuture(items.toMutableList())
        }
    }

    /** The verse ids that have a recording in the app ("BG2.47"). */
    private val recorded: Set<String> by lazy { assets.list("audio").orEmpty().map { it.removeSuffix(".mp3") }.toSet() }

    private fun verseItem(item: MediaItem): MediaItem? {
        if (item.mediaId !in recorded) return null
        val (chapter, verse) = ChapterPlayback.place(item.mediaId) ?: return null
        return item.buildUpon()
            .setUri("asset:///audio/${item.mediaId}.mp3")
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle("Chapter $chapter, Verse $verse")
                    .setAlbumTitle("Bhagavad Gita")
                    .setArtist("GitaVani")
                    // An address, not the bytes: the bytes would travel with every verse of the playlist to each
                    // controller, about 20 MB for a long chapter.
                    .setArtworkUri(Uri.parse("asset:///now_playing.png"))
                    .build()
            )
            .build()
    }
}

/**
 * Previous by ReadingLogic's rule (spec 6.3.3): after more than 2 seconds of listening the verse starts over, else the
 * verse before plays. Listening time is media time divided by the speed, so 0.25x and 2x mean the same. ExoPlayer's own
 * cutoff is in media time.
 */
@OptIn(UnstableApi::class)
private class PreviousRule(player: ExoPlayer) : ForwardingSimpleBasePlayer(player) {
    /**
     * The same cutoff for controllers: the app's MediaController moves its own bar at once by this number before the
     * service answers, and ExoPlayer's 3 seconds of media time would show the wrong verse for a moment.
     */
    override fun getState(): State {
        val state = super.getState()
        return state.buildUpon()
            .setMaxSeekToPreviousPositionMs((2000 * state.playbackParameters.speed).toLong())
            .build()
    }

    override fun handleSeek(mediaItemIndex: Int, positionMs: Long, seekCommand: Int): ListenableFuture<*> {
        if (seekCommand == Player.COMMAND_SEEK_TO_PREVIOUS || seekCommand == Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM) {
            val inner = player
            val listened = inner.currentPosition / 1000.0 / inner.playbackParameters.speed
            inner.seekTo(ReadingLogic.previousIndex(inner.currentMediaItemIndex, listened), 0)
            return Futures.immediateVoidFuture()
        }
        return super.handleSeek(mediaItemIndex, positionMs, seekCommand)
    }
}
