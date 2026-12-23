package nl.giejay.android.tv.immich.home

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import nl.giejay.android.tv.immich.api.model.PhotoSearchRequest

@Serializable
internal data class VideoMarker(
    val id: String,
    val lat: Double,
    val lon: Double,
    val city: String? = null,
    val state: String? = null,
    val country: String? = null,
)

@Serializable
internal data class MapConfig(val map: MapStyles)

@Serializable
internal data class MapStyles(val enabled: Boolean, val darkStyle: String)

internal data class VideoMapData(val style: String, val markers: List<VideoMarker>)

internal suspend fun VideoApi.loadMap(): VideoMapData {
    val style = config().map
    check(style.enabled)
    return VideoMapData(style.darkStyle, markers().distinctBy { it.id })
}

private const val LOCATION_BATCH = 100

internal suspend fun VideoApi.mapPage(ids: List<String>, start: Int): VideoPage {
    val batch = ids.drop(start).take(LOCATION_BATCH)
    if (batch.isEmpty()) return VideoPage()
    val next = start + batch.size
    return VideoPage(
        assets = selectedVideos(batch),
        cursor = VideoCursor(before = next.toLong().takeIf { next < ids.size }),
    )
}

// Recheck visibility for every selected marker or subtitle hit. A blank OR would mean all videos.
internal suspend fun VideoApi.selectedVideos(ids: List<String>, filters: PhotoSearchRequest? = null) =
    if (ids.isEmpty()) emptyList() else browse(selectionBody(ids, filters)).assets.items.filter {
        it.id in ids && it.type == "VIDEO"
    }

internal fun selectionBody(ids: List<String>, filters: PhotoSearchRequest?) = buildJsonObject {
    require(ids.isNotEmpty())
    put("size", ids.size)
    putJsonObject("filter") {
        putJsonObject("type") { put("eq", "VIDEO") }
        putJsonObject("visibility") { put("eq", "timeline") }
        putJsonObject("isOffline") { put("eq", false) }
        putJsonArray("or") {
            ids.forEach { id -> addJsonObject { putJsonObject("id") { put("eq", id) } } }
        }
        filters?.let { search ->
            search.city?.let { putJsonObject("city") { put("eq", it) } }
            search.state?.let { putJsonObject("state") { put("eq", it) } }
            search.country?.let { putJsonObject("country") { put("eq", it) } }
            search.personIds?.let { people ->
                putJsonObject("personIds") {
                    putJsonArray("all") { people.forEach { add(kotlinx.serialization.json.JsonPrimitive(it)) } }
                }
            }
            if (search.takenAfter != null || search.takenBefore != null) putJsonObject("takenAt") {
                search.takenAfter?.let { put("gte", it) }
                search.takenBefore?.let { put("lte", it) }
            }
        }
    }
    putJsonObject("orderBy") {
        put("field", "localDateTime")
        put("direction", "desc")
    }
}
