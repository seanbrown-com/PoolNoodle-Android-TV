package nl.giejay.android.tv.immich.slider

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import nl.giejay.android.tv.immich.api.ApiClientConfig
import nl.giejay.android.tv.immich.api.ApiClientFactory
import nl.giejay.android.tv.immich.shared.prefs.PreferenceManager
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit

private const val TITLE_LIMIT = 8192L
private const val TIMEOUT = 8L

@Serializable
data class VideoHeading(val id: String, val title: String, val name: String, val date: String) {
    val subtitle: String get() = "($name) $date".trim()
}

/** Fetch only the selected recording. Never send the key to a media URL or redirect. */
internal suspend fun videoHeading(id: String): VideoHeading? = withContext(Dispatchers.IO) {
    val host = PreferenceManager.hostName.trimEnd('/').toHttpUrlOrNull()
    if (host == null || !PreferenceManager.isLoggedId()) return@withContext null
    try {
        val asset = UUID.fromString(id).toString()
        val client = ApiClientFactory.getClient(ApiClientConfig.fromPrefs().copy(debugMode = false))
            .newBuilder().followRedirects(false).followSslRedirects(false)
            .callTimeout(TIMEOUT, TimeUnit.SECONDS).build()
        val url = host.newBuilder().addPathSegments("api/home-videos/$asset/title").build()
        client.newCall(Request.Builder().url(url).build()).execute().use { response ->
            if (!response.isSuccessful) return@use null
            val body = response.peekBody(TITLE_LIMIT + 1)
            if (body.contentLength() > TITLE_LIMIT) return@use null
            Json.decodeFromString<VideoHeading>(body.string()).takeIf { it.id == id && it.title.isNotBlank() }
        }
    } catch (_: IOException) {
        null
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }
}
