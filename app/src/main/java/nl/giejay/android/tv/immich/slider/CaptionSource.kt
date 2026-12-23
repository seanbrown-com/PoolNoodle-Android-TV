package nl.giejay.android.tv.immich.slider

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import nl.giejay.android.tv.immich.api.ApiClientConfig
import nl.giejay.android.tv.immich.api.ApiClientFactory
import nl.giejay.android.tv.immich.shared.prefs.PreferenceManager
import nl.giejay.mediaslider.plugin.CaptionCue
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit

private const val MAX_TRACK_BYTES = 4L * 1024 * 1024
private const val CAPTION_TIMEOUT_SECONDS = 15L

@Serializable
private data class PlayerCue(val startMs: Long, val endMs: Long, val text: String)

/** Created once per slider. Read only from the configured host, never from the media URL. */
internal fun captionSource(): suspend (String) -> List<CaptionCue> {
    val host = PreferenceManager.hostName.trimEnd('/').toHttpUrlOrNull()
    val client = ApiClientFactory.getClient(ApiClientConfig.fromPrefs().copy(debugMode = false))
        .newBuilder()
        .followRedirects(false)
        .followSslRedirects(false)
        .callTimeout(CAPTION_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build()
    return load@{ id ->
        if (host == null || !PreferenceManager.isLoggedId()) return@load emptyList()
        try {
            val asset = UUID.fromString(id).toString()
            val url = host.newBuilder().addPathSegments("api/home-videos/$asset/cues").build()
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@load emptyList()
                val data = response.peekBody(MAX_TRACK_BYTES + 1)
                if (data.contentLength() > MAX_TRACK_BYTES) return@load emptyList()
                Json.decodeFromString<List<PlayerCue>>(data.string())
                    .filter { it.startMs >= 0 && it.endMs > it.startMs && it.text.isNotBlank() }
                    .sortedBy { it.startMs }
                    .map { CaptionCue(it.startMs, it.endMs, it.text) }
            }
        } catch (_: IOException) {
            emptyList()
        } catch (_: SerializationException) {
            emptyList()
        } catch (_: IllegalArgumentException) {
            emptyList()
        }
    }
}
