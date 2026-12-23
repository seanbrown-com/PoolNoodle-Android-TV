package nl.giejay.android.tv.immich.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.first
import nl.giejay.android.tv.immich.R
import nl.giejay.android.tv.immich.album.details.gridItem
import nl.giejay.android.tv.immich.api.model.Asset
import nl.giejay.android.tv.immich.api.util.ApiUtil
import nl.giejay.android.tv.immich.ui.components.TvChip
import nl.giejay.android.tv.immich.ui.components.TvPillButton
import nl.giejay.android.tv.immich.ui.components.tvSelectable
import nl.giejay.android.tv.immich.ui.theme.ImmichTheme
import kotlin.math.sqrt

private typealias PlayVideos = (List<Asset>, String?, Boolean) -> Unit

private const val BASE_FONT = 14
private const val FONT_RANGE = 21

@Composable
internal fun VideoLibraryScreen(
    section: HomeSection,
    model: VideoLibraryViewModel,
    play: PlayVideos,
) {
    LaunchedEffect(section) { model.open(section) }
    val state by model.uiState.collectAsStateWithLifecycle()
    val current = state?.takeIf { it.query.section == section } ?: return
    val query = current.query
    val page = current.result.page
    val space = ImmichTheme.spacing
    Column(
        Modifier.fillMaxSize().padding(horizontal = space.screenHorizontal, vertical = space.screenVertical)
            .testTag("video_" + section.name),
        verticalArrangement = Arrangement.spacedBy(space.sm),
    ) {
        if (section == HomeSection.TIMELINE) {
            TimelineHeader(current, { model.select(it) }) { shuffled ->
                play(page.assets, null, shuffled)
            }
        } else LibraryHeader(query, page.assets, play)
        when (section) {
            HomeSection.EVENTS -> EventPicker(query) { model.select(it) }
            HomeSection.MAP -> {
                val map = current.result.map
                if (query.locationIds != null) {
                    val back = { model.select(query.copy(locationIds = null)) }
                    BackHandler { back() }
                    TvPillButton(stringResource(R.string.video_map), back)
                } else if (map != null) {
                    VideoMapScreen(map, model) { model.select(query.copy(locationIds = it)) }
                    return@Column
                }
            }
            HomeSection.SEASONAL -> LibraryText(stringResource(R.string.seasonal_subtitle))
            else -> Unit
        }
        if (query.cloud && query.term.isNotBlank()) {
            BackHandler { model.select(query.copy(term = "")) }
            TvPillButton(stringResource(R.string.video_back), { model.select(query.copy(term = "")) })
        }
        LibraryResults(current, model, play)
    }
}

@Composable
private fun LibraryHeader(query: VideoQuery, assets: List<Asset>, play: PlayVideos) {
    val title = stringResource(query.section.titleRes)
    val suffix = query.term.takeIf { query.cloud && it.isNotEmpty() }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ImmichTheme.spacing.sm),
    ) {
        Text(
            text = if (suffix != null) "$title · $suffix" else title,
            style = ImmichTheme.typography.display,
            color = ImmichTheme.colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (assets.isNotEmpty()) {
            TvPillButton(stringResource(R.string.video_play), { play(assets, null, false) }, emphasized = true)
            TvPillButton(stringResource(R.string.video_shuffle), { play(assets, null, true) })
        }
    }
}

@Composable
private fun LibraryResults(state: LibraryState, model: VideoLibraryViewModel, play: PlayVideos) {
    val page = state.result.page
    val query = state.query
    val cloud = query.cloud && query.term.isEmpty()
    val empty = !state.busy && state.error == null && !page.cursor.more && page.assets.isEmpty()
    when {
        state.error != null -> Row(horizontalArrangement = Arrangement.spacedBy(ImmichTheme.spacing.sm)) {
            LibraryText(stringResource(state.error))
            TvPillButton(stringResource(R.string.retry), { model.select(query, page.cursor.more) })
        }
        state.busy -> LibraryText(stringResource(R.string.video_loading))
        empty && !(cloud && state.result.terms.isNotEmpty()) ->
            LibraryText(stringResource(R.string.video_empty))
    }
    if (cloud) {
        TermCloud(state.result.terms) { model.select(query.copy(term = it)) }
    } else {
        key(query) { MovieGrid(state, model, play) }
    }
}

@Composable
private fun MovieGrid(state: LibraryState, model: VideoLibraryViewModel, play: PlayVideos) {
    val page = state.result.page
    val query = state.query
    val space = ImmichTheme.spacing
    val target = remember(page.assets.isEmpty()) {
        model.returningId ?: page.assets.firstOrNull()?.id?.takeIf { query.locationIds != null }
    }
    val grid = rememberLazyGridState()
    val focus = remember { FocusRequester() }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(target) {
        val index = page.assets.indexOfFirst { it.id == target }
        if (index < 0) return@LaunchedEffect
        lifecycle.currentStateFlow.first { it.isAtLeast(Lifecycle.State.RESUMED) }
        grid.scrollToItem(index)
        withFrameNanos { }
        if (focus.requestFocus()) model.returnTo(null)
    }
    LazyVerticalGrid(
        state = grid,
        columns = GridCells.Adaptive(recordingMinWidth),
        verticalArrangement = Arrangement.spacedBy(space.sm),
        horizontalArrangement = Arrangement.spacedBy(space.sm),
        modifier = Modifier.fillMaxSize().padding(space.xs),
    ) {
        items(page.assets, key = { it.id }) { asset ->
            val launch = { play(page.assets, asset.id, false) }
            VideoTile(asset, page, focus.takeIf { asset.id == target }, launch)
        }
        if (page.cursor.more && !state.busy && state.error == null) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row { TvPillButton(stringResource(R.string.video_more), model::more) }
            }
        }
    }
}

@Composable
private fun VideoTile(asset: Asset, page: VideoPage, focus: FocusRequester?, play: () -> Unit) {
    val url = remember(asset.id) { ApiUtil.getThumbnailUrl(asset.id, "thumbnail") }
    RecordingCard(
        asset.gridItem(url, page.names[asset.id], page.hits[asset.id]?.text),
        Modifier.testTag("asset_tile_${asset.id}")
            .then(if (focus != null) Modifier.focusRequester(focus) else Modifier),
        play,
    )
}

@Composable
private fun LibraryText(value: String) {
    Text(value, style = ImmichTheme.typography.caption, color = ImmichTheme.colors.onSurface,
        maxLines = 2, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun EventPicker(query: VideoQuery, select: (VideoQuery) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(ImmichTheme.spacing.sm)) {
        items(VideoEvent.entries) { event ->
            TvChip(stringResource(event.label), query.event == event, { select(query.copy(event = event)) })
        }
    }
}

@Composable
private fun TermCloud(terms: List<VideoTerm>, choose: (String) -> Unit) {
    val peak = terms.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
    FlowRow(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(ImmichTheme.spacing.sm),
        horizontalArrangement = Arrangement.Center,
    ) {
        terms.forEach { term ->
            val scale = sqrt(term.count.toFloat() / peak)
            Text(
                text = term.label,
                color = if (term.count % 2 == 0) ImmichTheme.colors.onSurface else ImmichTheme.colors.accent,
                fontSize = (BASE_FONT + FONT_RANGE * scale).sp,
                modifier = Modifier.tvSelectable { choose(term.label) }.padding(ImmichTheme.spacing.xs),
            )
        }
    }
}
