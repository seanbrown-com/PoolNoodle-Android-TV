package nl.giejay.android.tv.immich.slider

import arrow.core.Either
import arrow.core.Some
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import nl.giejay.android.tv.immich.api.ApiClient
import nl.giejay.android.tv.immich.shared.prefs.AppPreferences
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

@Singleton
class ImmichPhotoDetailsRepository @Inject constructor(
    private val apiClientProvider: Provider<ApiClient>,
    private val preferences: AppPreferences,
) : PhotoDetailsRepository {

    override suspend fun loadDetails(assetId: String): Either<String, PhotoDetailsRaw> {
        if (!preferences.isLoggedIn()) return Either.Left(NOT_SIGNED_IN)
        val client = apiClientProvider.get()
        return coroutineScope {
            val assetDeferred = async { client.getAsset(assetId) }
            val albumsDeferred = async { client.listAlbums(assetId = Some(assetId)) }
            val albums = albumsDeferred.await().getOrNull().orEmpty()
            val result = assetDeferred.await()
            val heading = if (result.getOrNull()?.type == "VIDEO") videoHeading(assetId) else null
            result.map { asset -> PhotoDetailsRaw(asset = asset, albums = albums, heading = heading) }
        }
    }

    private companion object {
        const val NOT_SIGNED_IN = "Not signed in"
    }
}
