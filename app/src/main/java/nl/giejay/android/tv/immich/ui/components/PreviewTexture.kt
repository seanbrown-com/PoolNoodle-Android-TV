package nl.giejay.android.tv.immich.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Matrix
import android.view.TextureView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import nl.giejay.android.tv.immich.api.ApiClientConfig
import nl.giejay.android.tv.immich.api.ApiClientFactory
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

private const val LOOP_MS = 6_000L

internal class PreviewConnection(val config: ApiClientConfig) {
    // Reuse the session cookie for the companion and the bearer/API key for ordinary playback.
    // Binary responses must not pass through the debug text interceptor.
    val http = ApiClientFactory.getClient(config.copy(debugMode = false)).newBuilder()
        .followRedirects(false).followSslRedirects(false).build()

    fun sources(id: String, original: Boolean): List<HttpUrl> {
        val server = config.hostName.trimEnd('/').toHttpUrlOrNull() ?: return emptyList()
        val base = server.newBuilder().addPathSegment("api")
        val result = mutableListOf<HttpUrl>()
        if (config.sessionToken.isNotEmpty()) {
            result += base.build().newBuilder().addPathSegment("home-videos")
                .addPathSegment(id).addPathSegment("preview").build()
        }
        result += base.addPathSegment("assets").addPathSegment(id)
            .addPathSegments(if (original) "original" else "video/playback").build()
        return result
    }
}

/** A TextureView follows the tile's rounded clipping, focus scale and scroll position. */
@SuppressLint("UnsafeOptInUsageError")
internal class PreviewTexture(
    context: Context,
    source: PreviewConnection,
    id: String,
    original: Boolean,
    private val show: (Boolean) -> Unit,
) : TextureView(context), Player.Listener {
    private val sources = source.sources(id, original).iterator()
    private var ratio = 0f
    private var player: ExoPlayer? = null

    init {
        alpha = 0f
        isFocusable = false
        isClickable = false
        val factory = DefaultMediaSourceFactory(OkHttpDataSource.Factory(source.http))
            .setLoadErrorHandlingPolicy(DefaultLoadErrorHandlingPolicy(0))
        val engine = ExoPlayer.Builder(context.applicationContext).setMediaSourceFactory(factory).build()
        player = engine
        engine.volume = 0f
        engine.trackSelectionParameters = engine.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).build()
        engine.repeatMode = Player.REPEAT_MODE_ONE
        engine.addListener(this)
        engine.setVideoTextureView(this)
        playNextSource()
    }

    private fun playNextSource() {
        val engine = player ?: return
        if (!sources.hasNext()) {
            release()
            return
        }
        val item = MediaItem.Builder().setUri(sources.next().toString()).setMimeType(MimeTypes.VIDEO_MP4)
            .setClippingConfiguration(MediaItem.ClippingConfiguration.Builder().setEndPositionMs(LOOP_MS).build())
            .build()
        engine.setMediaItem(item)
        engine.prepare()
        engine.play()
    }

    override fun onPlayerError(error: PlaybackException) {
        alpha = 0f
        show(false)
        playNextSource()
    }

    override fun onRenderedFirstFrame() {
        if (player != null) {
            alpha = 1f
            show(true)
        }
    }

    override fun onVideoSizeChanged(videoSize: VideoSize) {
        if (videoSize.height > 0) {
            ratio = videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
            crop()
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        crop()
    }

    private fun crop() {
        if (ratio <= 0f || width == 0 || height == 0) return
        val scale = ratio * height / width
        setTransform(Matrix().apply {
            setScale(maxOf(1f, scale), maxOf(1f, 1f / scale), width / 2f, height / 2f)
        })
    }

    fun release() {
        val engine = player ?: return
        player = null
        engine.removeListener(this)
        engine.clearVideoTextureView(this)
        engine.release()
    }
}
