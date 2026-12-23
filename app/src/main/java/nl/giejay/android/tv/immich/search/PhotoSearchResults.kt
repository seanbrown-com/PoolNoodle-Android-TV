package nl.giejay.android.tv.immich.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.flow.first
import nl.giejay.android.tv.immich.album.details.gridItem
import nl.giejay.android.tv.immich.home.RecordingCard
import nl.giejay.android.tv.immich.timeline.TimelineVideoDuration
import nl.giejay.android.tv.immich.api.model.Asset
import nl.giejay.android.tv.immich.api.util.ApiUtil
import nl.giejay.android.tv.immich.ui.components.ImmichAsyncImage
import nl.giejay.android.tv.immich.ui.components.tvSelectable
import nl.giejay.android.tv.immich.ui.theme.ImmichTheme
import java.text.DateFormat

internal const val RESULT_COLUMNS = 4
private const val TILE_ASPECT_RATIO = 1.4f
@Composable
internal fun SearchResultRow(
    assets: List<Asset>,
    returningAssetId: String?,
    onFocusRestored: () -> Unit,
    onAsset: (Asset) -> Unit,
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    Row(horizontalArrangement = Arrangement.spacedBy(ImmichTheme.spacing.sm)) {
        assets.forEach { asset ->
            val focus = remember(asset.id) { FocusRequester() }
            val restoreFocus = asset.id == returningAssetId
            SearchResultTile(asset, onAsset, Modifier.weight(1f).focusRequester(focus))
            LaunchedEffect(restoreFocus) {
                if (restoreFocus) {
                    lifecycle.currentStateFlow.first { it.isAtLeast(Lifecycle.State.RESUMED) }
                    withFrameNanos { }
                    if (focus.requestFocus()) onFocusRestored()
                }
            }
        }
        repeat(RESULT_COLUMNS - assets.size) {
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun SearchResultTile(asset: Asset, onAsset: (Asset) -> Unit, modifier: Modifier) {
    val tagged = modifier.testTag("photo_search_result_${asset.id}")
    val url = ApiUtil.getThumbnailUrl(asset.id, "thumbnail")
    if (asset.type == "VIDEO") {
        RecordingCard(asset.gridItem(url), tagged) { onAsset(asset) }
    } else {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(ImmichTheme.spacing.xxs)) {
            Box(
                Modifier.fillMaxWidth().aspectRatio(TILE_ASPECT_RATIO)
                    .testTag("photo_search_result_${asset.id}")
                    .tvSelectable(shape = ImmichTheme.shapes.thumbnail) { onAsset(asset) }
                    .background(ImmichTheme.colors.surface),
            ) {
                ImmichAsyncImage(url, asset.originalFileName, Modifier.fillMaxSize())
            }
            TileCaption(asset)
        }
    }
}

@Composable
private fun TileCaption(asset: Asset) {
    val locale = LocalConfiguration.current.locales[0]
    val taken = (asset.exifInfo?.dateTimeOriginal ?: asset.fileCreatedAt)
        ?.let { DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(it) }
    val details = asset.speechExcerpt
        ?: listOfNotNull(taken, asset.exifInfo?.city?.takeIf(String::isNotBlank)).joinToString(" · ")
    asset.originalFileName?.let {
        Text(
            it, style = ImmichTheme.typography.caption, fontWeight = FontWeight.SemiBold,
            color = ImmichTheme.colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
    if (details.isNotEmpty()) {
        Text(
            details, style = ImmichTheme.typography.caption, color = ImmichTheme.colors.muted,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
    }
}

/** `0:00:24.000000` or `24000` → `0:24`; null for photos and unreadable values. */
internal fun videoDurationLabel(raw: String?): String? =
    TimelineVideoDuration.parseSeconds(raw)?.takeIf { it > 0 }?.let(TimelineVideoDuration::format)
