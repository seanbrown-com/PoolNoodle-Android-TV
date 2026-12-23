package nl.giejay.android.tv.immich.home

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import nl.giejay.android.tv.immich.api.ApiClient
import nl.giejay.android.tv.immich.api.ApiClientConfig
import nl.giejay.android.tv.immich.api.model.PhotoSearchRequest
import nl.giejay.android.tv.immich.search.speechPage
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Test

class VideoApiTest {
    @Test
    fun theTitleRequestUsesTheSessionAndAnIdList() = runTest {
        MockWebServer().use { server ->
            server.start()
            val config = ApiClientConfig(
                hostName = server.url("").toString().removeSuffix("/"),
                apiKey = "",
                sessionToken = "mock-session",
                debugMode = false,
                disableSslVerification = false,
            )
            val api = ApiClient(config).videos
            server.enqueue(MockResponse().setBody("""[{"id":"a","title":"Lake trip","name":"1.mov"}]"""))
            assertThat(api.names(VideoIds(listOf("a"))).single().title).isEqualTo("Lake trip")
            val request = server.takeRequest()
            assertThat(request.path).isEqualTo("/api/home-videos/titles")
            assertThat(request.body.readUtf8()).isEqualTo("""{"ids":["a"]}""")
            assertThat(request.getHeader("Cookie")).isEqualTo("immich_access_token=mock-session")
            assertThat(request.getHeader("Authorization")).isNull()
        }
    }

    @Test
    fun mapUsesVideoMarkersAndNeverFallsBackToTheWholeLibrary() = runTest {
        MockWebServer().use { server ->
            server.start()
            val api = testApi(server)
            server.enqueue(MockResponse().setBody(
                """{"map":{"enabled":true,"darkStyle":"https://example.org/style"}}"""
            ))
            server.enqueue(MockResponse().setBody("""[{"id":"a","lat":5.1,"lon":3.2}]"""))
            val map = api.loadMap()
            assertThat(map.markers.single().lon).isEqualTo(3.2)
            assertThat(server.takeRequest().path).isEqualTo("/api/public/config")
            assertThat(server.takeRequest().path).isEqualTo("/api/gallery/map/markers?type=VIDEO&withSharedSpaces=true")
            assertThat(api.mapPage(emptyList(), 0).assets).isEmpty()
            assertThat(server.requestCount).isEqualTo(2)
            server.enqueue(MockResponse().setBody(
                """{"assets":{"items":[{"id":"a","type":"VIDEO"},{"id":"b","type":"VIDEO"}]}}"""
            ))
            assertThat(api.mapPage(listOf("a"), 0).assets.map { it.id }).containsExactly("a")
            assertThat(server.takeRequest().body.readUtf8()).contains(""""id":{"eq":"a"}""")
        }
    }

    @Test
    fun speechPassesCursorAndIntersectsFiltersBeforeShowingExcerpts() = runTest {
        MockWebServer().use { server ->
            server.start()
            val api = testApi(server)
            server.enqueue(MockResponse().setBody(
                """{"items":[{"id":"a","name":"a.mov","text":"hello!"}],"before":8}"""
            ))
            server.enqueue(MockResponse().setBody("""{"assets":{"items":[{"id":"a","type":"VIDEO"}]}}"""))
            val page = api.speechPage(PhotoSearchRequest(spoken = "hello", before = 42, city = "Denver"))
            val speech = server.takeRequest()
            assertThat(speech.path).isEqualTo("/api/home-videos/speech")
            assertThat(speech.body.readUtf8()).isEqualTo("""{"phrase":"hello","before":42}""")
            assertThat(server.takeRequest().body.readUtf8()).contains(""""city":{"eq":"Denver"}""")
            assertThat(page.items.single().speechExcerpt).isEqualTo("hello!")
            assertThat(page.before).isEqualTo(8L)
            assertThat(page.nextPage).isEqualTo("2")
        }
    }

    @Test
    fun cloudHitsKeepIndexOrderAndResolveDurationsOnlyForVisibleVideos() = runTest {
        MockWebServer().use { server ->
            server.start()
            val api = testApi(server)
            server.enqueue(MockResponse().setBody(
                """{"assets":{"items":[{"id":"b","type":"VIDEO","duration":9000},{"id":"a","type":"VIDEO"}]}}"""
            ))
            val results = api.indexedVideos(listOf(VideoHit("a", "A"), VideoHit("hidden", "H"), VideoHit("b", "B")))
            assertThat(results.map { it.id }).containsExactly("a", "b").inOrder()
            assertThat(results.last().duration).isEqualTo("9000")
            assertThat(api.indexedVideos(emptyList())).isEmpty()
            assertThat(server.requestCount).isEqualTo(1)
        }
    }

    @Test
    fun hideArchivesOnlyTheRequestedVideoWithoutChangingItsFavorite() = runTest {
        MockWebServer().use { server ->
            server.start()
            val client = testClient(server)
            server.enqueue(MockResponse().setBody("""{"id":"a","type":"VIDEO","isFavorite":true}"""))
            assertThat(client.archiveVideo("a").getOrNull()?.isFavorite).isTrue()
            val request = server.takeRequest()
            assertThat(request.method).isEqualTo("PUT")
            assertThat(request.path).isEqualTo("/api/assets/a")
            assertThat(request.body.readUtf8()).isEqualTo("""{"visibility":"archive"}""")
            assertThat(request.getHeader("Authorization")).isEqualTo("Bearer mock-session")
            server.enqueue(MockResponse().setResponseCode(403).setBody("""{"message":"Forbidden"}"""))
            assertThat(client.archiveVideo("b").isLeft()).isTrue()
        }
    }

    private fun testApi(server: MockWebServer) = testClient(server).videos

    private fun testClient(server: MockWebServer) = ApiClient(
        ApiClientConfig(
            hostName = server.url("").toString().removeSuffix("/"),
            apiKey = "",
            sessionToken = "mock-session",
            debugMode = false,
            disableSslVerification = false,
        ),
    )
}
