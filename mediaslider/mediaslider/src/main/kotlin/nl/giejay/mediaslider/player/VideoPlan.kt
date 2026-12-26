package nl.giejay.mediaslider.player

import androidx.media3.datasource.DataSource

/** Alternate sources for the same unedited movie. Never log playback URLs. */
class VideoPlan(val original: String, val adaptive: String, val factory: DataSource.Factory)

internal enum class Route { ORIGINAL, ADAPTIVE, PLAYBACK }

internal class PlaybackRoutes(hasAlternatives: Boolean) {
    var current = if (hasAlternatives) Route.ORIGINAL else Route.PLAYBACK
        private set

    fun advance(accessDenied: Boolean = false): Boolean {
        current = when (current) {
            Route.ORIGINAL -> if (accessDenied) Route.PLAYBACK else Route.ADAPTIVE
            Route.ADAPTIVE -> Route.PLAYBACK
            Route.PLAYBACK -> return false
        }
        return true
    }

    val timeoutMs: Long?
        get() = when (current) {
            Route.ORIGINAL -> DIRECT_TIMEOUT_MS
            Route.ADAPTIVE -> STREAM_TIMEOUT_MS
            Route.PLAYBACK -> null
        }

    private companion object {
        const val DIRECT_TIMEOUT_MS = 8_000L
        const val STREAM_TIMEOUT_MS = 25_000L
    }
}
