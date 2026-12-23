package nl.giejay.android.tv.immich.home

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import nl.giejay.android.tv.immich.album.details.AssetGridItem
import nl.giejay.android.tv.immich.ui.components.FavoriteBadge
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import nl.giejay.android.tv.immich.search.videoDurationLabel
import nl.giejay.android.tv.immich.ui.components.ImmichAsyncImage
import nl.giejay.android.tv.immich.ui.components.TilePreview
import nl.giejay.android.tv.immich.ui.components.tvSelectable
import nl.giejay.android.tv.immich.ui.theme.ImmichTheme

internal val recordingMinWidth = 180.dp
private const val RECORDING_RATIO = 16f / 9f

@Composable
internal fun RecordingCard(item: AssetGridItem, modifier: Modifier, play: () -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    val colors = ImmichTheme.tokens.videos
    val space = ImmichTheme.spacing
    val type = ImmichTheme.typography
    val title = item.contentDescription
    val filename = item.filename?.takeIf { it.isNotBlank() && it != title }
    val detail = listOfNotNull(filename?.let { "($it)" }, item.date).joinToString(" ")
    Column(
        modifier
            .tvSelectable(focusBorderColor = colors.highlight, interactions = interactions, onClick = play)
            .background(colors.card).padding(bottom = space.xs),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(RECORDING_RATIO).testTag("video_frame_${item.id}")) {
            ImmichAsyncImage(item.thumbnailUrl, title, Modifier.fillMaxSize(), fallbackLabel = title)
            TilePreview(item.id, interactions)
            if (item.isFavorite) FavoriteBadge(Modifier.align(Alignment.TopEnd).padding(space.xs))
            videoDurationLabel(item.duration)?.let { duration ->
                Text(
                    duration,
                    Modifier.align(Alignment.BottomEnd).padding(space.xs)
                        .background(ImmichTheme.colors.scrim, ImmichTheme.shapes.thumbnail)
                        .padding(horizontal = space.xs, vertical = space.xxs),
                    style = type.caption, color = colors.label,
                )
            }
        }
        Text(
            title, Modifier.padding(horizontal = space.sm, vertical = space.xs),
            color = colors.label, style = type.body, fontWeight = FontWeight.Bold,
            minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        Text(
            detail, Modifier.padding(horizontal = space.sm),
            color = colors.scale, style = type.caption, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        item.excerpt?.takeIf { it.isNotBlank() }?.let { quote ->
            Text(
                quote, Modifier.padding(horizontal = space.sm), color = colors.label,
                style = type.caption, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
