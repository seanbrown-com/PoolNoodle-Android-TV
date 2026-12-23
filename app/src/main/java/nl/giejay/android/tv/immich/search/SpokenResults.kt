package nl.giejay.android.tv.immich.search

import arrow.core.Either
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import nl.giejay.android.tv.immich.api.ApiClient
import nl.giejay.android.tv.immich.api.model.PhotoSearchRequest
import nl.giejay.android.tv.immich.api.model.SearchAssetResponseDto
import nl.giejay.android.tv.immich.home.VideoApi
import nl.giejay.android.tv.immich.home.selectedVideos

internal suspend fun ApiClient.spokenResults(request: PhotoSearchRequest): Either<String, SearchAssetResponseDto> =
    Either.catch {
        check(hasSession)
        videos.speechPage(request)
    }.mapLeft { "" }

internal suspend fun VideoApi.speechPage(request: PhotoSearchRequest): SearchAssetResponseDto {
    val phrase = request.spoken?.trim().orEmpty()
    if (phrase.isEmpty() || request.type == "IMAGE") return SearchAssetResponseDto(items = emptyList())
    val response = index("speech", buildJsonObject {
        put("phrase", phrase)
        request.before?.let { put("before", it) }
    })
    val hits = response.items.distinctBy { it.id }
    val assets = selectedVideos(hits.map { it.id }, request).associateBy { it.id }
    val matches = hits.mapNotNull { hit -> assets[hit.id]?.copy(speechExcerpt = hit.text) }
    return SearchAssetResponseDto(
        count = matches.size,
        items = matches,
        before = response.before,
        nextPage = response.before?.let { (request.page + 1).toString() },
    )
}

// Keep exact manual tags and indexed keywords alongside the smart matches. The two sources
// have independent cursors. Stop querying each source as soon as it runs out of matches.
internal suspend fun ApiClient.anythingResults(request: PhotoSearchRequest): Either<String, SearchAssetResponseDto> {
    val visual = if (request.visualComplete) Either.Right(SearchAssetResponseDto(items = emptyList()))
        else searchPhotos(request).map { it.assets }
    val keywords = if (request.page == 1 || request.before != null) {
        Either.catch {
            videos.index("scenes", buildJsonObject {
                put("phrase", request.query)
                request.before?.let { put("before", it) }
            })
        }.getOrNull()
    } else null
    val exact = Either.catch {
        videos.selectedVideos(keywords?.items.orEmpty().map { it.id }, request)
    }.getOrNull().orEmpty()
    if (visual.isLeft() && exact.isEmpty()) return visual
    val assets = visual.getOrNull()
    val combined = (exact + assets?.items.orEmpty()).distinctBy { it.id }
    val more = assets?.nextPage != null || keywords?.before != null
    return Either.Right(SearchAssetResponseDto(
        count = combined.size,
        items = combined,
        nextPage = (request.page + 1).toString().takeIf { more },
        before = keywords?.before,
        visualComplete = assets?.nextPage == null,
    ))
}
