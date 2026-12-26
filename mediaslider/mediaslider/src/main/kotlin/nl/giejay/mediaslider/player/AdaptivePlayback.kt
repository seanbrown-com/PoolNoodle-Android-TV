package nl.giejay.mediaslider.player

import android.os.Handler
import java.net.HttpURLConnection
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource

/** Owned by one pager page. Reuse the player so captions, controls and mute survive a switch. */
@OptIn(UnstableApi::class)
internal class AdaptivePlayback(
    private val player: ExoPlayer,
    private val playback: String,
    private val factory: DataSource.Factory,
    private val plan: VideoPlan?,
) : Player.Listener {
    private val handler = Handler(player.applicationLooper)
    private val routes = PlaybackRoutes(plan != null)
    private var switching = false
    private val stalled = Runnable {
        if (player.playWhenReady && player.playbackState == Player.STATE_BUFFERING) switchSource()
    }

    fun start() {
        player.addListener(this)
        prepare(0L)
    }

    fun close() {
        handler.removeCallbacksAndMessages(null)
        player.removeListener(this)
    }

    private fun prepare(position: Long) {
        val source = when (routes.current) {
            Route.ORIGINAL -> ProgressiveMediaSource.Factory(checkNotNull(plan).factory)
                .createMediaSource(MediaItem.fromUri(plan.original))
            Route.ADAPTIVE -> HlsMediaSource.Factory(checkNotNull(plan).factory)
                .createMediaSource(MediaItem.fromUri(plan.adaptive))
            Route.PLAYBACK -> ProgressiveMediaSource.Factory(factory)
                .createMediaSource(MediaItem.fromUri(playback))
        }
        player.setMediaSource(source, position)
        player.prepare()
    }

    override fun onEvents(player: Player, events: Player.Events) {
        if (switching || !events.containsAny(
                Player.EVENT_PLAYBACK_STATE_CHANGED, Player.EVENT_PLAY_WHEN_READY_CHANGED,
                Player.EVENT_POSITION_DISCONTINUITY, Player.EVENT_TRACKS_CHANGED
            )) return
        handler.removeCallbacks(stalled)
        if (player.playbackState == Player.STATE_READY && missingDecoder(player)) {
            switchSource()
        } else if (player.playWhenReady && player.playbackState == Player.STATE_BUFFERING) {
            routes.timeoutMs?.let { handler.postDelayed(stalled, it) }
        }
    }

    private fun missingDecoder(player: Player): Boolean {
        val tracks = player.currentTracks
        return listOf(C.TRACK_TYPE_VIDEO, C.TRACK_TYPE_AUDIO).any {
            tracks.containsType(it) && !tracks.isTypeSupported(it)
        }
    }

    fun recover(error: PlaybackException): Boolean {
        val status = (error.cause as? HttpDataSource.InvalidResponseCodeException)?.responseCode
        return switchSource(status == HttpURLConnection.HTTP_UNAUTHORIZED || status == HttpURLConnection.HTTP_FORBIDDEN)
    }

    private fun switchSource(accessDenied: Boolean = false): Boolean {
        if (switching || !routes.advance(accessDenied)) return switching
        switching = true
        handler.removeCallbacks(stalled)
        val position = player.currentPosition.coerceAtLeast(0L)
        // Finish Media3's error -> IDLE event before preparing the next source.
        handler.post {
            switching = false
            prepare(position)
        }
        return true
    }
}
