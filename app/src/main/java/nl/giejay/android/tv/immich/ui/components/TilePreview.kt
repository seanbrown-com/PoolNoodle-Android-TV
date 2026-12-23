package nl.giejay.android.tv.immich.ui.components

import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import kotlinx.coroutines.delay
import nl.giejay.android.tv.immich.api.ApiClientConfig
import nl.giejay.android.tv.immich.shared.prefs.PreferenceManager

private const val SETTLE_MS = 300L

// Pointer hover takes precedence over the last D-pad focus on the same screen.
internal class TilePreviews {
    var pointer by mutableStateOf<InteractionSource?>(null)
    private var connection: PreviewConnection? = null

    fun connection(): PreviewConnection? {
        if (!PreferenceManager.isInitialized() || PreferenceManager.hostName.isBlank()) return null
        val config = ApiClientConfig.fromPrefs()
        return connection?.takeIf { it.config == config }
            ?: PreviewConnection(config).also { connection = it }
    }
}

internal val LocalTilePreviews = staticCompositionLocalOf<TilePreviews> { error("Missing preview scope") }

/** Composed over the still thumbnail. The poster stays visible until a video frame arrives. */
@Composable
internal fun TilePreview(
    id: String,
    interactions: InteractionSource,
    forceOriginal: Boolean = false,
) {
    if (LocalInspectionMode.current || id.isBlank()) return
    val previews = LocalTilePreviews.current
    val focused by interactions.collectIsFocusedAsState()
    val hovered by interactions.collectIsHoveredAsState()
    if (hovered) {
        DisposableEffect(interactions) {
            previews.pointer = interactions
            onDispose { if (previews.pointer === interactions) previews.pointer = null }
        }
    }
    val active = previews.pointer?.let { it === interactions } ?: focused
    if (active) ActivePreview(id, forceOriginal, previews)
}

@Composable
private fun ActivePreview(id: String, forceOriginal: Boolean, previews: TilePreviews) {
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    if (lifecycle != Lifecycle.State.RESUMED || !LocalWindowInfo.current.isWindowFocused) return
    key(id, forceOriginal) {
        var connection by remember { mutableStateOf<PreviewConnection?>(null) }
        LaunchedEffect(Unit) {
            delay(SETTLE_MS)
            connection = previews.connection()
        }
        connection?.let { source ->
            var visible by remember { mutableStateOf(false) }
            AndroidView(
                factory = { context -> PreviewTexture(context, source, id, forceOriginal) { visible = it } },
                modifier = Modifier.fillMaxSize().then(
                    if (visible) Modifier.testTag("video_preview_$id") else Modifier,
                ),
                onReset = null,
                onRelease = { it.release() },
            )
        }
    }
}
