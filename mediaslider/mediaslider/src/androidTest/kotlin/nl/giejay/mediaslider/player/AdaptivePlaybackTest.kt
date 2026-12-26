package nl.giejay.mediaslider.player

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.FileDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Exercise the actual Android progressive and HLS extractors using a synthetic muted clip. */
@OptIn(UnstableApi::class)
class AdaptivePlaybackTest {
    @Test fun missingOriginalOpensHls() = play("missing.mov", "stream.m3u8", "stream.m3u8")
    @Test fun missingStreamReturnsToSavedCopy() = play("missing.mov", "missing.m3u8", "copy.mp4")
    @Test fun playableOriginalNeverStartsStream() = play("copy.mp4", "stream.m3u8", "copy.mp4")

    private fun play(first: String, adaptive: String, expected: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.context
        val folder = context.cacheDir
        fun url(name: String) = Uri.fromFile(File(folder, name)).toString()
        for (file in listOf("copy.mp4", "stream.m3u8")) {
            context.assets.open(file).use { File(folder, file).writeBytes(it.readBytes()) }
        }
        val ready = CountDownLatch(1)
        lateinit var player: ExoPlayer
        lateinit var session: AdaptivePlayback
        instrumentation.runOnMainSync {
            player = ExoPlayer.Builder(context).build()
            val factory = FileDataSource.Factory()
            session = AdaptivePlayback(player, url("copy.mp4"), factory, VideoPlan(url(first), url(adaptive), factory))
            player.addListener(object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    if (!session.recover(error)) ready.countDown()
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (isPlaying) ready.countDown()
                }
            })
            session.start()
            player.play()
        }
        try {
            assertTrue(ready.await(30, TimeUnit.SECONDS))
            instrumentation.runOnMainSync {
                assertEquals(null, player.playerError)
                assertEquals(url(expected), player.currentMediaItem?.localConfiguration?.uri.toString())
            }
        } finally {
            instrumentation.runOnMainSync {
                session.close()
                player.release()
            }
        }
    }
}
