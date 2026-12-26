package nl.giejay.android.tv.immich.api

import nl.giejay.android.tv.immich.api.interceptor.ResponseLoggingInterceptor
import nl.giejay.android.tv.immich.api.util.UnsafeOkHttpClient
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

object ApiClientFactory {
    fun getClient(config: ApiClientConfig): OkHttpClient {
        val session = config.sessionToken.isNotEmpty()
        val builder = if (!session && config.disableSslVerification) {
            UnsafeOkHttpClient.unsafeOkHttpClient()
        } else {
            OkHttpClient.Builder()
        }
        if (session) {
            builder.followRedirects(false).followSslRedirects(false)
        } else if (config.debugMode) {
            builder.addInterceptor(ResponseLoggingInterceptor())
        }
        val server = config.hostName.toHttpUrlOrNull()
        return builder.addInterceptor { chain ->
            val request = chain.request()
            chain.proceed(request.withCredentials(server, config))
        }.build()
    }

    private fun HttpUrl.sameOrigin(other: HttpUrl): Boolean =
        scheme == other.scheme && host == other.host && port == other.port

    private fun Request.withCredentials(server: HttpUrl?, config: ApiClientConfig): Request {
        val prefix = server?.takeIf { url.sameOrigin(it) }
            ?.let { it.encodedPath.trimEnd('/') + "/api/" }
            ?.takeIf { url.encodedPath.startsWith(it) } ?: return this
        val builder = newBuilder()
        // Reuse the server's opt-in video scope for counts, results and companion lookups.
        val endpoint = url.encodedPath.removePrefix(prefix).substringBefore('/')
        if (endpoint in setOf("timeline", "search", "gallery", "home-videos", "view")) {
            builder.header("X-PoolNoodle-Web", "1")
        }
        // The Home videos service accepts a session cookie for titles and captions.
        if (config.sessionToken.isNotEmpty() && url.encodedPath.startsWith(prefix + "home-videos/")) {
            builder.header("Cookie", "immich_access_token=" + config.sessionToken)
        } else {
            config.mediaHeaders().forEach { (name, value) -> builder.header(name, value) }
        }
        return builder.build()
    }
}

internal fun ApiClientConfig.mediaHeaders(): Map<String, String> = when {
    sessionToken.isNotEmpty() -> mapOf("Authorization" to "Bearer $sessionToken")
    apiKey.isNotBlank() -> mapOf("x-api-key" to apiKey.trim())
    else -> emptyMap()
}
