package nl.giejay.android.tv.immich.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import nl.giejay.android.tv.immich.R
import nl.giejay.android.tv.immich.ui.components.tvSelectable
import nl.giejay.android.tv.immich.ui.theme.ImmichTheme
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private const val ALL_DAYS_LIMIT = 200
/** Mirrors web RecordingTimeline.svelte. Buckets are in ascending local recording order. */
internal class RecordingStrip(val days: List<RecordingDay>, val query: VideoQuery) {
    val all = days.size <= ALL_DAYS_LIMIT
    val years = days.map { it.date.year }.distinct()
    val year = query.year ?: if (all) null else query.date?.year ?: years.lastOrNull()
    val visible = if (year == null) days else days.filter { it.date.year == year }
    val peak = (visible.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
    val total = visible.sumOf { it.count }
    val active = visible.indexOfFirst { it.date == query.date }
    private val index = days.indexOfFirst { it.date == query.date }

    fun step(direction: Int): LocalDate? = when {
        index >= 0 -> days.getOrNull(index + direction)
        direction > 0 -> visible.firstOrNull()
        else -> visible.lastOrNull()
    }?.date

    fun startsMonth(i: Int) = i == 0 ||
        YearMonth.from(visible[i].date) != YearMonth.from(visible[i - 1].date)
}

@Composable
internal fun RecordingTimeline(state: LibraryState, select: (VideoQuery) -> Unit) {
    val colors = ImmichTheme.tokens.videos
    val days = state.result.days
    if (days.isEmpty()) return
    val query = state.query
    val strip = remember(days, query) { RecordingStrip(days, query) }
    var peek by remember(strip) { mutableStateOf<RecordingDay?>(null) }
    val active = peek ?: strip.visible.getOrNull(strip.active)
    val summary = if (active == null) {
        stringResource(R.string.recording_summary, strip.total, strip.visible.size)
    } else dayLabel(active)
    val choose = { date: LocalDate? -> select(query.copy(date = date, year = null)) }
    Column(
        Modifier.fillMaxWidth().background(colors.panel, ImmichTheme.shapes.card)
            .padding(horizontal = 12.dp, vertical = 9.dp).testTag("recording_strip"),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            YearSelector(strip) { select(query.copy(year = it, date = null)) }
            Text(summary, Modifier.weight(1f), color = colors.label, style = ImmichTheme.typography.label)
            if (query.date != null || query.year != null) {
                Tool("recording_clear", true, { choose(null) }) {
                    Text(stringResource(R.string.recording_clear), color = colors.label,
                        style = ImmichTheme.typography.body)
                }
            }
            Step(strip.step(-1), true, choose)
            Step(strip.step(1), false, choose)
        }
        Bars(strip, { peek = it }) { choose(it.takeUnless { it == query.date }) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            for (edge in listOf(strip.visible.firstOrNull(), strip.visible.lastOrNull())) {
                if (edge != null) {
                    Text(edge.date.toString(), style = ImmichTheme.typography.caption, color = colors.scale)
                }
            }
        }
    }
}

@Composable
private fun Tool(tag: String, enabled: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    val colors = ImmichTheme.tokens.videos
    Box(
        Modifier.testTag(tag).height(27.dp).widthIn(min = 27.dp)
            .tvSelectable(shape = RoundedCornerShape(7.dp), enabled = enabled, bordered = false, onClick = onClick)
            .background(if (enabled) colors.control else colors.control.copy(alpha = 0.4f)).padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun Step(date: LocalDate?, previous: Boolean, select: (LocalDate) -> Unit) {
    val colors = ImmichTheme.tokens.videos
    val icon = if (previous) R.drawable.ic_bento_chevron_left else R.drawable.ic_bento_chevron_right
    val label = if (previous) R.string.recording_previous else R.string.recording_next
    Tool(if (previous) "recording_previous" else "recording_next", date != null, { date?.let(select) }) {
        Icon(painterResource(icon), stringResource(label), Modifier.size(18.dp),
            tint = if (date != null) colors.label else colors.label.copy(alpha = 0.4f))
    }
}

@Composable
private fun YearSelector(strip: RecordingStrip, change: (Int?) -> Unit) {
    val colors = ImmichTheme.tokens.videos
    var expanded by remember { mutableStateOf(false) }
    val all = stringResource(R.string.recording_all)
    Box {
        Tool("recording_year", true, { expanded = true }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(strip.year?.toString() ?: all, color = colors.label, style = ImmichTheme.typography.body)
                Icon(painterResource(R.drawable.ic_bento_caret_down), stringResource(R.string.recording_year),
                    Modifier.size(10.dp), tint = colors.label)
            }
        }
        DropdownMenu(expanded, { expanded = false }, containerColor = colors.panel) {
            val years = if (strip.all) listOf(null) + strip.years else strip.years
            years.forEach { value ->
                DropdownMenuItem(
                    text = {
                        Text(value?.toString() ?: all,
                            color = if (value == strip.year) colors.highlight else colors.label)
                    },
                    onClick = { expanded = false; change(value) },
                )
            }
        }
    }
}

@Composable
private fun dayLabel(day: RecordingDay): String {
    val format = remember { DateTimeFormatter.ofPattern("MMM d, yyyy") }
    return stringResource(R.string.recording_date, format.format(day.date), day.count)
}

@Composable
private fun Bars(strip: RecordingStrip, peek: (RecordingDay?) -> Unit, choose: (LocalDate) -> Unit) {
    val colors = ImmichTheme.tokens.videos
    val scroll = rememberScrollState()
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp)) {
        val width = maxOf(12.6.dp, maxWidth / strip.visible.size.coerceAtLeast(1))
        val density = LocalDensity.current
        val step = with(density) { width.roundToPx() }
        val view = constraints.maxWidth
        LaunchedEffect(strip, view, scroll.maxValue) {
            val i = if (strip.active >= 0) strip.active else strip.visible.lastIndex
            scroll.scrollTo((step * i - (view - step) / 2).coerceIn(0, scroll.maxValue))
        }
        Row(Modifier.horizontalScroll(scroll)) {
            strip.visible.forEachIndexed { i, day ->
                val label = dayLabel(day)
                var focused by remember(day) { mutableStateOf(false) }
                val lit = focused || strip.active == i
                Box(
                    Modifier.width(width).height(46.dp)
                        .testTag("recording_" + day.date)
                        .semantics { contentDescription = label; selected = strip.active == i }
                        .onFocusChanged { focused = it.isFocused; peek(if (focused) day else null) }
                        .clickable { choose(day.date) }.background(if (lit) colors.track else colors.panel),
                ) {
                    if (strip.startsMonth(i)) Box(Modifier.width(1.dp).fillMaxHeight().background(colors.divider))
                    Box(
                        Modifier.align(Alignment.BottomCenter).padding(horizontal = 1.5.dp).widthIn(max = 36.dp)
                            .fillMaxWidth().height(maxOf(3.dp, 46.dp * (day.count.toFloat() / strip.peak)))
                            .background(if (lit) colors.highlight else colors.bar,
                                RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp)),
                    )
                }
            }
        }
    }
}
