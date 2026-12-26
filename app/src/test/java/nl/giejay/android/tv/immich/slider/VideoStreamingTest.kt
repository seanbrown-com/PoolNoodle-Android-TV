package nl.giejay.android.tv.immich.slider

import nl.giejay.android.tv.immich.api.ApiClientConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class VideoStreamingTest {
    private val server = ApiClientConfig("https://example.org/photos", "secret", false, false)
    private val root = server.hostName + "/api/assets/abc"

    @Test fun derivesStreamsWithoutCredentialsInManifestUrl() {
        val plan = checkNotNull(videoPlanFor(server, "abc", "$root/video/playback?apiKey=secret", false))
        assertEquals("$root/original", plan.original)
        assertEquals("$root/video/stream/main.m3u8", plan.adaptive)
    }

    @Test fun doesNotBypassTrimsOrForcedSource() {
        assertNull(videoPlanFor(server, "abc", "$root/video/playback", true))
        assertNull(videoPlanFor(server, "abc", "$root/original", false))
        assertNull(videoPlanFor(server, "other", "$root/video/playback", false))
    }
}
