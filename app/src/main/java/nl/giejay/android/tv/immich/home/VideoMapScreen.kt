package nl.giejay.android.tv.immich.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import nl.giejay.android.tv.immich.R
import nl.giejay.android.tv.immich.ui.theme.ImmichTheme

private const val GROUP_RADIUS = 18

@Composable
internal fun VideoMapScreen(data: VideoMapData, model: VideoLibraryViewModel, open: (List<String>) -> Unit) {
    val colors = ImmichTheme.tokens.videos
    if (data.markers.isEmpty()) {
        Text(stringResource(R.string.map_no_locations), color = colors.label)
        return
    }
    val focus = remember { FocusRequester() }
    var saved by remember(data) { mutableStateOf(model.mapPosition) }
    var failed by remember { mutableStateOf(false) }
    BoxWithConstraints(
        Modifier.fillMaxSize().clip(ImmichTheme.shapes.tile).background(colors.mapPanel).testTag("video_map"),
    ) {
        val width = maxWidth.value.toInt()
        val height = maxHeight.value.toInt()
        val nav = remember(data, width, height) { MapNavigation(data.markers, width, height) }
        val groups = remember(nav, saved?.zoom) { nav.groups(saved?.zoom ?: nav.initialZoom) }
        val position = saved ?: nav.initial(groups)
        val index = remember(groups, position.selected) {
            groups.indexOfFirst { group -> group.markers.any { it.id == position.selected } }.coerceAtLeast(0)
        }
        val selected = groups[index]
        val summary = groupDescription(selected, index, groups.size)
        VideoMapSurface(data.style, position) { failed = true }
        Box(
            Modifier.fillMaxSize().focusRequester(focus)
                .semantics { contentDescription = summary }
                .onPreviewKeyEvent { event ->
                    val move = when (event.key) {
                        Key.DirectionLeft -> MapMove.LEFT
                        Key.DirectionRight -> MapMove.RIGHT
                        Key.DirectionUp -> MapMove.OUT
                        Key.DirectionDown -> MapMove.IN
                        else -> return@onPreviewKeyEvent false
                    }
                    if (event.type == KeyEventType.KeyDown) {
                        saved = nav.move(position, groups, index, move)
                    }
                    true
                }
                .clickable {
                    model.mapPosition = position
                    open(selected.markers.map { it.id })
                },
        ) {
            groups.forEachIndexed { i, group ->
                val pixel = nav.offset(position, group)
                if (pixel.x in 0.0..width.toDouble() && pixel.y in 0.0..height.toDouble()) {
                    PinCount(pixel, group.markers.size, i == index)
                }
            }
            MapLegend(summary, failed)
        }
        LaunchedEffect(data) {
            withFrameNanos { }
            focus.requestFocus()
        }
    }
}

@Composable
private fun groupDescription(group: MapGroup, index: Int, count: Int): String {
    val first = group.markers.first()
    val area = listOfNotNull(first.city, first.state, first.country).distinct().joinToString(", ")
    val label = if (area.isEmpty() || group.markers.any { it.city != first.city }) {
        stringResource(R.string.map_group, index + 1, count)
    } else area
    return stringResource(R.string.map_location, label, group.markers.size)
}

@Composable
private fun PinCount(point: MapPoint, count: Int, selected: Boolean) {
    val colors = ImmichTheme.tokens.videos
    val size = if (selected) GROUP_RADIUS + 3 else GROUP_RADIUS
    Box(
        Modifier.offset((point.x - size).dp, (point.y - size).dp)
            .size((2 * size).dp).zIndex(if (selected) 1f else 0f)
            .background(if (selected) colors.highlight else colors.pin, CircleShape)
            .border(if (selected) 3.dp else 1.dp, colors.label, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(count.toString(), style = ImmichTheme.typography.body, fontWeight = FontWeight.Bold,
            color = if (selected) colors.mapPanel else colors.label)
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.MapLegend(summary: String, failed: Boolean) {
    val colors = ImmichTheme.tokens.videos
    val panel = Modifier.padding(10.dp).background(colors.mapPanel, ImmichTheme.shapes.row).padding(10.dp)
    Column(Modifier.align(Alignment.TopStart).then(panel).widthIn(max = 420.dp)) {
        Text(summary, color = colors.highlight, style = ImmichTheme.typography.subtitle, fontWeight = FontWeight.Bold)
        if (failed) Text(stringResource(R.string.map_unavailable),
            color = colors.label, style = ImmichTheme.typography.label)
    }
    Column(Modifier.align(Alignment.BottomEnd).then(panel).testTag("video_map_controls")) {
        Text(stringResource(R.string.map_groups), color = colors.label, style = ImmichTheme.typography.body)
        Text(stringResource(R.string.map_zoom), color = colors.label, style = ImmichTheme.typography.body)
        Text(stringResource(R.string.map_select), color = colors.label, style = ImmichTheme.typography.body)
    }
}
