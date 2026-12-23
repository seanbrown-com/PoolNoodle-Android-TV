package nl.giejay.android.tv.immich.home

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import nl.giejay.android.tv.immich.R
import nl.giejay.android.tv.immich.ui.components.tvSelectable
import nl.giejay.android.tv.immich.ui.theme.ImmichTheme
import java.time.LocalDate

@Composable
internal fun TimelineHeader(state: LibraryState, select: (VideoQuery) -> Unit, play: (Boolean) -> Unit) {
    val query = state.query
    val context = LocalContext.current
    val space = ImmichTheme.spacing
    val date = query.date ?: state.result.days.lastOrNull { query.year == null || it.date.year == query.year }?.date
        ?: LocalDate.now()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.recording_title), Modifier.weight(1f),
            color = ImmichTheme.tokens.videos.label, style = ImmichTheme.typography.display)
        val label = query.date?.toString() ?: query.year?.toString() ?: stringResource(R.string.search_date)
        TimelineAction(label, R.drawable.ic_bento_calendar) {
            DatePickerDialog(context, { _, year, month, day ->
                select(query.copy(date = LocalDate.of(year, month + 1, day), year = null))
            }, date.year, date.monthValue - 1, date.dayOfMonth).show()
        }
    }
    RecordingTimeline(state, select)
    Row(
        Modifier.padding(vertical = space.xxs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space.sm),
    ) {
        Text(stringResource(R.string.timeline), Modifier.weight(1f),
            color = ImmichTheme.tokens.videos.label, style = ImmichTheme.typography.title)
        val order = if (query.ascending) R.string.order_oldest_newest else R.string.order_newest_oldest
        TimelineAction(stringResource(order)) { select(query.copy(ascending = !query.ascending)) }
        if (state.result.page.assets.isNotEmpty()) {
            TimelineAction(stringResource(R.string.video_play), R.drawable.ic_bento_play, true) { play(false) }
            TimelineAction(stringResource(R.string.video_shuffle), R.drawable.ic_bento_shuffle) { play(true) }
        }
    }
}

@Composable
private fun TimelineAction(label: String, icon: Int? = null, primary: Boolean = false, action: () -> Unit) {
    val colors = ImmichTheme.tokens.videos
    val ink = if (primary) colors.onPlay else colors.label
    val space = ImmichTheme.spacing
    Row(
        Modifier.tvSelectable(shape = ImmichTheme.shapes.row, bordered = false, onClick = action)
            .background(if (primary) colors.play else colors.action)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(space.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(painterResource(icon), null, Modifier.size(18.dp), tint = ink)
        Text(label, color = ink, style = ImmichTheme.typography.body, fontWeight = FontWeight.Medium)
    }
}
