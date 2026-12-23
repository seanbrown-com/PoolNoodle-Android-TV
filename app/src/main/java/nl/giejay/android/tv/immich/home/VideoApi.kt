package nl.giejay.android.tv.immich.home

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import nl.giejay.android.tv.immich.api.model.SearchResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import java.time.LocalDate

@Serializable
internal data class RecordingDay(val timeBucket: String, val count: Int) {
    val date: LocalDate get() = LocalDate.parse(timeBucket.substringBefore('T'))
}

@Serializable
internal data class VideoTerm(val label: String, val count: Int)

@Serializable
internal data class VideoHit(
    val id: String,
    val name: String,
    val date: String? = null,
    val text: String? = null,
    val startMs: Long? = null,
)

@Serializable
internal data class VideoHits(val items: List<VideoHit>, val before: Long? = null)

@Serializable
internal data class VideoName(val id: String, val title: String)

@Serializable
internal data class VideoIds(val ids: List<String>)

internal interface VideoApi {
    @GET("gallery/map/markers?type=VIDEO&withSharedSpaces=true")
    suspend fun markers(): List<VideoMarker>

    @GET("public/config")
    suspend fun config(): MapConfig

    @GET("timeline/buckets?bucketSize=day&type=VIDEO&visibility=timeline&withStacked=false" +
        "&withSharedSpaces=true&withPartners=true")
    suspend fun days(): List<RecordingDay>

    @POST("search/metadata")
    suspend fun browse(@Body body: JsonObject): SearchResponse

    @POST("search/smart")
    suspend fun scenes(@Body body: JsonObject): SearchResponse

    @GET("home-videos/{kind}")
    suspend fun cloud(@Path("kind") kind: String): List<VideoTerm>

    @POST("home-videos/{kind}")
    suspend fun index(@Path("kind") kind: String, @Body body: JsonObject): VideoHits

    @POST("home-videos/titles")
    suspend fun names(@Body body: VideoIds): List<VideoName>
}
