package nl.giejay.android.tv.immich.slider

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import nl.giejay.android.tv.immich.api.ApiClientConfig
import nl.giejay.android.tv.immich.api.ApiClientFactory
import nl.giejay.mediaslider.model.SliderItem
import nl.giejay.mediaslider.player.VideoPlan
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Keep force-original, trims and external links on the single source the user selected. */
@OptIn(UnstableApi::class)
internal fun videoPlan(item: SliderItem): VideoPlan? =
    videoPlanFor(ApiClientConfig.fromPrefs(), item.id, item.url, item.isEdited)

@OptIn(UnstableApi::class)
internal fun videoPlanFor(config: ApiClientConfig, id: String, url: String?, edited: Boolean): VideoPlan? {
    val root = config.hostName.trimEnd('/') + "/api/assets/$id"
    val asset = root.toHttpUrlOrNull()
    if (asset == null || edited || url?.substringBefore('?') != "$root/video/playback") return null
    // Every child playlist and segment gets the same scoped session headers as the API.
    val client = ApiClientFactory.getClient(config.copy(debugMode = false)).newBuilder()
        .readTimeout(STREAM_READ_SECONDS, TimeUnit.SECONDS)
        .followRedirects(false).followSslRedirects(false)
        .addInterceptor { chain ->
            val target = chain.request().url
            val sameServer = target.scheme == asset.scheme && target.host == asset.host && target.port == asset.port
            if (!sameServer || !target.encodedPath.startsWith(asset.encodedPath + "/")) {
                throw IOException("Unexpected media origin or path")
            }
            chain.proceed(chain.request())
        }.build()
    return VideoPlan("$root/original", "$root/video/stream/main.m3u8", OkHttpDataSource.Factory(client))
}

private const val STREAM_READ_SECONDS = 30L
