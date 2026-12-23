package nl.giejay.android.tv.immich.home

import arrow.core.Either
import arrow.core.getOrElse
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import nl.giejay.android.tv.immich.R
import nl.giejay.android.tv.immich.api.ApiClient
import nl.giejay.android.tv.immich.api.model.Asset
import nl.giejay.android.tv.immich.shared.prefs.AppPreferences
import nl.giejay.android.tv.immich.shared.prefs.RECENT_ASSETS_MONTHS_BACK
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Provider

internal data class VideoPage(
    val assets: List<Asset> = emptyList(),
    val hits: Map<String, VideoHit> = emptyMap(),
    val names: Map<String, String> = emptyMap(),
    val cursor: VideoCursor = VideoCursor(),
)

internal data class VideoCursor(val dates: String? = null, val scene: String? = null, val before: Long? = null) {
    val more get() = dates != null || scene != null || before != null
}

internal data class VideoResult(
    val days: List<RecordingDay> = emptyList(),
    val terms: List<VideoTerm> = emptyList(),
    val page: VideoPage = VideoPage(),
    val map: VideoMapData? = null,
)

private const val TITLE_BATCH = 40

class VideoLibraryRepository @Inject constructor(
    private val clients: Provider<ApiClient>,
    private val settings: AppPreferences,
) {
    internal suspend fun seasonalPreview(): List<Asset> = Either.catch {
        val api = clients.get().videos
        val query = VideoQuery(HomeSection.SEASONAL)
        val dates = query.matching(api.days())
        if (dates.isEmpty()) emptyList() else browse(api, query, dates, null).assets
    }.getOrNull().orEmpty()

    internal suspend fun load(
        query: VideoQuery,
        current: VideoResult,
        more: Boolean,
    ): Either<Int, VideoResult> {
        val client = clients.get()
        if (query.indexed && !client.hasSession) return Either.Left(R.string.video_index_login)
        return Either.catch {
            val api = client.videos
            val needsDays = query.section == HomeSection.TIMELINE || query.calendar
            val days = if (needsDays && current.days.isEmpty()) {
                api.days().filter { it.count > 0 }.sortedBy { it.date }
            } else current.days
            if (query.section == HomeSection.MAP && query.locationIds == null) {
                VideoResult(map = current.map ?: api.loadMap())
            } else if (query.cloud && query.term.isEmpty()) {
                val kind = if (query.section == HomeSection.TAGS) "tags" else "words"
                VideoResult(days, current.terms.ifEmpty { api.cloud(kind) })
            } else {
                val previous = if (more) current.page else VideoPage()
                val cursor = previous.cursor.takeIf { more }
                val batch = page(api, query, days, cursor, client.hasSession)
                val names = if (client.hasSession) names(api, batch.assets) else emptyMap()
                VideoResult(
                    days, current.terms,
                    VideoPage(
                        (previous.assets + batch.assets).distinctBy { it.id },
                        batch.hits + previous.hits,
                        previous.names + names,
                        batch.cursor,
                    ),
                    map = current.map,
                )
            }
        }.mapLeft { R.string.video_unavailable }
    }

    private suspend fun names(api: VideoApi, assets: List<Asset>) =
        assets.map { it.id }.distinct().chunked(TITLE_BATCH).flatMap { ids ->
            Either.catch { api.names(VideoIds(ids)) }.getOrNull().orEmpty()
        }.associate { it.id to it.title }

    private suspend fun page(
        api: VideoApi,
        query: VideoQuery,
        days: List<RecordingDay>,
        cursor: VideoCursor?,
        hasSession: Boolean,
    ): VideoPage {
        return when {
            query.locationIds != null -> api.mapPage(query.locationIds, cursor?.before?.toInt() ?: 0)
            query.indexed -> index(api, query, cursor?.before)
            else -> datesPage(api, query, days, cursor, hasSession)
        }
    }

    private suspend fun datesPage(
        api: VideoApi,
        query: VideoQuery,
        days: List<RecordingDay>,
        cursor: VideoCursor?,
        hasSession: Boolean,
    ): VideoPage {
        val dates = query.matching(days)
        val calendar = if (cursor?.dates != null || cursor == null) {
            browse(api, query, dates, cursor?.dates)
        } else VideoPage()
        return if (query.event == null) calendar else eventPage(api, query, cursor, hasSession, calendar)
    }

    private suspend fun eventPage(
        api: VideoApi,
        query: VideoQuery,
        cursor: VideoCursor?,
        hasSession: Boolean,
        calendar: VideoPage,
    ): VideoPage {
        val scene = if (cursor == null || cursor.scene != null) {
            Either.catch { api.scenes(query.request(cursor?.scene, emptyList(), 0)).assets }
                .getOrElse { if (calendar.assets.isEmpty()) throw it else null }
        } else null
        val birthday = query.event == VideoEvent.BIRTHDAYS && hasSession
        val speech = if (birthday && (cursor == null || cursor.before != null)) {
            Either.catch { index(api, query.copy(term = "birthday"), cursor?.before) }.getOrNull()
        } else null
        return VideoPage(
            assets = calendar.assets + scene?.items.orEmpty() + speech?.assets.orEmpty(),
            cursor = VideoCursor(calendar.cursor.dates, scene?.nextCursor, speech?.cursor?.before),
        )
    }

    private suspend fun browse(
        api: VideoApi,
        query: VideoQuery,
        dates: Set<LocalDate>,
        cursor: String?,
    ): VideoPage {
        // A missing holiday or seasonal window must never turn into a request for all assets.
        val needsDates = query.calendar || query.event != null || query.year != null
        if (needsDates && dates.isEmpty()) return VideoPage()
        val body = query.request(cursor, query.windows(dates), settings.get(RECENT_ASSETS_MONTHS_BACK))
        val response = api.browse(body).assets
        val local = dates.map { it.toString() }.toSet()
        return VideoPage(
            assets = response.items.filter {
                it.type == "VIDEO" && (local.isEmpty() || it.localDateTime?.substringBefore('T') in local)
            },
            cursor = VideoCursor(dates = response.nextCursor),
        )
    }

    private suspend fun index(api: VideoApi, query: VideoQuery, before: Long?): VideoPage {
        val tags = query.section == HomeSection.TAGS
        val body = buildJsonObject {
            put("phrase", query.term)
            if (tags) put("tag", true) else put("word", true)
            before?.let { put("before", it) }
        }
        val response = api.index(if (tags) "scenes" else "speech", body)
        val hits = response.items.distinctBy { it.id }
        return VideoPage(
            api.indexedVideos(hits),
            hits.associateBy { it.id },
            cursor = VideoCursor(before = response.before),
        )
    }
}

// Cloud hits contain snippets, not full media metadata. Preserve hit order and recheck visibility.
internal suspend fun VideoApi.indexedVideos(hits: List<VideoHit>): List<Asset> {
    val videos = selectedVideos(hits.map { it.id }).associateBy { it.id }
    return hits.mapNotNull { videos[it.id] }
}
