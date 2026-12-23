package nl.giejay.android.tv.immich.ui.components

import com.google.common.truth.Truth.assertThat
import nl.giejay.android.tv.immich.api.ApiClientConfig
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Test

class TilePreviewTest {
    @Test
    fun previewUsesTheSessionCookieAndFallbackUsesBearerWithoutQueryCredentials() {
        MockWebServer().use { server ->
            val source = connection(server, token = "tv-session")
            val urls = source.sources("abc", original = false)
            assertThat(urls.map { it.encodedPath }).containsExactly(
                "/Home/api/home-videos/abc/preview", "/Home/api/assets/abc/video/playback",
            ).inOrder()
            urls.forEach { url ->
                assertThat(url.query).isNull()
                server.enqueue(MockResponse().setResponseCode(404))
                source.http.newCall(Request.Builder().url(url).build()).execute().close()
            }
            val preview = server.takeRequest()
            assertThat(preview.getHeader("Cookie")).isEqualTo("immich_access_token=tv-session")
            assertThat(preview.getHeader("Authorization")).isNull()
            val fallback = server.takeRequest()
            assertThat(fallback.getHeader("Cookie")).isNull()
            assertThat(fallback.getHeader("Authorization")).isEqualTo("Bearer tv-session")
        }
    }

    @Test
    fun keyOnlyHomesSkipTheSessionEndpointAndNeverForwardCredentialsOnRedirect() {
        MockWebServer().use { server ->
            val source = connection(server, key = "local-key")
            val video = source.sources("abc", original = false).single()
            assertThat(video.encodedPath).isEqualTo("/Home/api/assets/abc/video/playback")
            assertThat(video.query).isNull()
            server.enqueue(MockResponse().setResponseCode(302).setHeader("Location", "/other"))
            server.enqueue(MockResponse().setResponseCode(200))
            source.http.newCall(Request.Builder().url(video).build()).execute().use {
                assertThat(it.code).isEqualTo(302)
            }
            assertThat(server.takeRequest().getHeader("x-api-key")).isEqualTo("local-key")
            assertThat(server.requestCount).isEqualTo(1)
        }
    }

    @Test
    fun legacyOriginalSettingOnlyChangesTheFallback() {
        MockWebServer().use { server ->
            val urls = connection(server, token = "tv-session").sources("abc", original = true)
            assertThat(urls.map { it.encodedPath }).containsExactly(
                "/Home/api/home-videos/abc/preview", "/Home/api/assets/abc/original",
            ).inOrder()
        }
    }

    private fun connection(server: MockWebServer, token: String = "", key: String = "") =
        PreviewConnection(
            ApiClientConfig(
                hostName = server.url("/Home/").toString(),
                apiKey = key,
                sessionToken = token,
                debugMode = false,
                disableSslVerification = false,
            ),
        )
}
