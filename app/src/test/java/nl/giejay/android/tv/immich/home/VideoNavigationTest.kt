package nl.giejay.android.tv.immich.home

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

class VideoNavigationTest {
    private val query = VideoQuery(HomeSection.TIMELINE)
    private val days = listOf(
        RecordingDay("2024-12-31", 1),
        RecordingDay("2025-01-01", 4),
        RecordingDay("2025-01-15", 2),
    )

    @Test
    fun recordingScaleMatchesTheWebAndStepsAcrossYears() {
        val strip = RecordingStrip(days, query)
        assertThat(strip.total).isEqualTo(7)
        assertThat(strip.peak).isEqualTo(4)
        assertThat(strip.step(-1)).isEqualTo(days.last().date)
        assertThat(strip.step(1)).isEqualTo(days.first().date)
        assertThat(strip.startsMonth(1)).isTrue()
        assertThat(strip.startsMonth(2)).isFalse()
        val selected = RecordingStrip(days, query.copy(date = days[1].date))
        assertThat(selected.step(-1)).isEqualTo(days.first().date)
        val year = RecordingStrip(days, query.copy(year = 2025))
        assertThat(year.total).isEqualTo(6)
    }

    @Test
    fun largeLibrariesStartOnTheLastRecordingYear() {
        val end = LocalDate.of(2025, 1, 2)
        val many = (200L downTo 0L).map { RecordingDay(end.minusDays(it).toString(), 1) }
        val strip = RecordingStrip(many, query)
        assertThat(strip.all).isFalse()
        assertThat(strip.visible).hasSize(2)
        assertThat(RecordingStrip(many, query.copy(date = many.first().date)).year).isEqualTo(2024)
    }

    @Test
    fun remoteMovesWestAndEastAndZoomRetainsTheRecording() {
        val nav = MapNavigation(listOf(
            VideoMarker("a", 40.0, -100.0), VideoMarker("b", 40.0, -100.0),
            VideoMarker("c", 40.0, -80.0),
        ), 800, 432)
        val groups = nav.groups(nav.initialZoom)
        assertThat(groups.map { it.id }).containsExactly("a", "c").inOrder()
        assertThat(groups[0].markers).hasSize(2)
        val first = nav.initial(groups).copy(selected = "a")
        val next = nav.move(first, groups, 0, MapMove.RIGHT)
        assertThat(next.selected).isEqualTo("c")
        assertThat(nav.move(next, groups, 1, MapMove.LEFT).selected).isEqualTo("a")
        val into = nav.move(next, groups, 1, MapMove.IN)
        assertThat(into.zoom).isEqualTo(first.zoom + 1)
        assertThat(into.center.longitude).isWithin(0.001).of(-80.0)
        assertThat(into.selected).isEqualTo(next.selected)
        assertThat(nav.move(into, groups, 1, MapMove.OUT).zoom).isEqualTo(first.zoom)
    }

    @Test
    fun nearbyPinsAcrossACellBoundaryStayTogetherUntilZoomedIn() {
        val nav = MapNavigation(listOf(VideoMarker("a", 1.0, -11.26), VideoMarker("b", 1.0, -11.24)), 800, 432)
        assertThat(nav.groups(4).single().markers).hasSize(2)
        assertThat(nav.groups(14)).hasSize(2)
    }

    @Test
    fun adjacentRecordingsOnBothSidesOfDateLineFitTogether() {
        val nav = MapNavigation(listOf(VideoMarker("a", 0.0, 179.8), VideoMarker("b", 0.0, -179.8)), 800, 432)
        assertThat(nav.initialZoom).isGreaterThan(5)
        val groups = nav.groups(nav.initialZoom)
        val viewport = nav.initial(groups)
        for (group in groups) {
            assertThat(nav.offset(viewport, group).x).isIn(com.google.common.collect.Range.closed(0.0, 800.0))
        }
    }
}
