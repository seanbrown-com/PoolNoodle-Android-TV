package nl.giejay.android.tv.immich.timeline

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import nl.giejay.android.tv.immich.api.model.TimelineAsset
import nl.giejay.android.tv.immich.api.util.ApiUtil
import nl.giejay.android.tv.immich.ui.components.ImmichAsyncImage
import nl.giejay.android.tv.immich.ui.components.TilePreview
import nl.giejay.android.tv.immich.ui.theme.ImmichTheme

@Composable
internal fun TimelineVideoPreviewTile(
    asset: TimelineAsset,
    hostName: String,
    loadEdited: Boolean,
    forceOriginalVideo: Boolean,
    interactions: InteractionSource,
    modifier: Modifier = Modifier,
) {
    val spacing = ImmichTheme.spacing
    Box(modifier) {
        ImmichAsyncImage(
            url = ApiUtil.getThumbnailUrl(hostName, asset.id, "thumbnail", loadEdited),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
        )
        TilePreview(asset.id, interactions, forceOriginalVideo)
        TimelineVideoDuration.parseSeconds(asset.duration)?.takeIf { it > 0 }?.let { duration ->
            Text(
                TimelineVideoDuration.format(duration),
                Modifier.align(Alignment.BottomEnd).padding(spacing.xs)
                    .background(ImmichTheme.colors.scrim, ImmichTheme.shapes.pill)
                    .padding(horizontal = spacing.xs, vertical = spacing.xxs),
                style = ImmichTheme.typography.caption, color = ImmichTheme.colors.onSurface,
            )
        }
    }
}
