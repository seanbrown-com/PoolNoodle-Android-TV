package nl.giejay.android.tv.immich.auth

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import nl.giejay.android.tv.immich.api.ApiClientConfig
import nl.giejay.android.tv.immich.api.ApiClientFactory
import nl.giejay.android.tv.immich.api.mediaHeaders
import nl.giejay.android.tv.immich.api.util.ApiUtil
import nl.giejay.android.tv.immich.shared.prefs.API_KEY
import nl.giejay.android.tv.immich.shared.prefs.FakeAppPreferences
import nl.giejay.android.tv.immich.shared.prefs.HOST_NAME
import nl.giejay.android.tv.immich.shared.prefs.SESSION_TOKEN
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Before
import org.junit.Test

class PasswordSessionsTest {
    private val server = MockWebServer()
    private val sessions = PasswordSessions()
    private val host get() = server.url("/").toString().trimEnd('/')

    @Before fun start() = server.start()
    @After fun stop() = server.shutdown()

    @Test fun usesEmailAndExactPasswordWithoutPersistingCredentialsInTheUrl() = runTest {
        server.enqueue(MockResponse().setResponseCode(201).setBody("""{"accessToken":"test123","extra":true}"""))
        val result = sessions.login("$host/auth/login?continue=1", " user@example.org ", " a b ")
        assertThat(result.getOrNull()).isEqualTo("test123")
        val request = server.takeRequest()
        assertThat(request.method).isEqualTo("POST")
        assertThat(request.path).isEqualTo("/api/auth/login")
        assertThat(request.getHeader("x-api-key")).isNull()
        assertThat(request.body.readUtf8()).isEqualTo("""{"email":"user@example.org","password":" a b "}""")
    }

    @Test fun rejectsInvalidCredentialsAndMalformedOrRedirectedResponses() = runTest {
        server.enqueue(MockResponse().setResponseCode(401))
        server.enqueue(MockResponse().setBody("""{"accessToken":""}"""))
        server.enqueue(MockResponse().setResponseCode(307).setHeader("Location", "$host/elsewhere"))
        for (error in listOf(LoginError.REJECTED, LoginError.RESPONSE, LoginError.RESPONSE)) {
            val result = sessions.login(host, "me@example.org", "test")
            assertThat(result.leftOrNull()).isEqualTo(error)
        }
        assertThat(server.requestCount).isEqualTo(3)
        assertThat(loginHost("http://name:pass@server")).isNull()
        assertThat(loginHost("https://server/subpath/api/")).isEqualTo("https://server/subpath")
    }

    @Test fun revocationButNotServerFailureExpiresSessionAndLogoutUsesSameToken() = runTest {
        server.enqueue(MockResponse().setResponseCode(503))
        server.enqueue(MockResponse().setResponseCode(401))
        server.enqueue(MockResponse().setResponseCode(200))
        assertThat(sessions.expired(host, "session")).isFalse()
        assertThat(sessions.expired(host, "session")).isTrue()
        sessions.logout(host, "session")
        for (method in listOf("validateToken", "validateToken", "logout")) {
            val request = server.takeRequest()
            assertThat(request.path).isEqualTo("/api/auth/$method")
            assertThat(request.getHeader("Authorization")).isEqualTo("Bearer session")
        }
    }

    @Test fun sessionsStayOutOfUrlsAndOnlyReachTheirOwnApi() {
        val config = ApiClientConfig(host, "", false, false, "session")
        val client = ApiClientFactory.getClient(config)
        val video = requireNotNull(ApiUtil.getFileUrl(host, "id", "VIDEO", apiKey = ""))
        assertThat(video).isEqualTo("$host/api/assets/id/video/playback")
        assertThat(config.mediaHeaders()).containsExactly("Authorization", "Bearer session")
        for (url in listOf(video, "$host/api/home-videos/id/cues", "$host/public")) {
            server.enqueue(MockResponse())
            client.newCall(Request.Builder().url(url).build()).execute().close()
            val request = server.takeRequest()
            assertThat(request.getHeader("x-api-key")).isNull()
            assertThat(request.getHeader("Authorization")).isEqualTo(if (url == video) "Bearer session" else null)
            val cookie = if ("home-videos" in url) "immich_access_token=session" else null
            assertThat(request.getHeader("Cookie")).isEqualTo(cookie)
        }
    }

    @Test fun videoScopeFollowsTheConfiguredServerAndApiPrefix() {
        for (token in listOf("session", "")) {
            val client = ApiClientFactory.getClient(ApiClientConfig("$host/gallery", "key", false, false, token))
            val browse = listOf("timeline/buckets", "search/metadata", "search/smart", "home-videos/tags",
                "gallery/map/markers", "view/folder").map { "/gallery/api/$it" }
            for (path in browse + listOf("/api/search/metadata", "/gallery/api/assets/id/video/playback")) {
                server.enqueue(MockResponse())
                client.newCall(Request.Builder().url(host + path).build()).execute().close()
                val expected = if (path in browse) "1" else null
                assertThat(server.takeRequest().getHeader("X-PoolNoodle-Web")).isEqualTo(expected)
            }
        }
    }

    @Test fun existingKeyRemainsValidAndPlaintextSessionIsIgnored() {
        val preferences = FakeAppPreferences(mapOf(HOST_NAME.key() to host, API_KEY.key() to "oldKey"))
        assertThat(preferences.get(SESSION_TOKEN)).isEmpty()
        assertThat(preferences.isLoggedIn()).isTrue()
        preferences.save(API_KEY, "")
        assertThat(preferences.isLoggedIn()).isFalse()
        preferences.save(SESSION_TOKEN, "testToken")
        assertThat(preferences.isLoggedIn()).isTrue()
        assertThat(SESSION_TOKEN.fromPrefValue("plain:testToken")).isEmpty()
    }
}
