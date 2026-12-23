package nl.giejay.android.tv.immich.home

import com.google.common.truth.Truth.assertThat
import kotlinx.serialization.json.jsonObject
import org.junit.Test
import java.time.LocalDate

class VideoQueryTest {
    @Test
    fun seasonalSpansYearsAndLeapDays() {
        val today = LocalDate.parse("2026-01-01")
        assertThat(LocalDate.parse("2019-12-02").inSeason(today)).isTrue()
        assertThat(LocalDate.parse("2019-12-01").inSeason(today)).isFalse()
        assertThat(LocalDate.parse("2019-01-31").inSeason(today)).isTrue()
        assertThat(LocalDate.parse("2019-02-01").inSeason(today)).isFalse()
        assertThat(LocalDate.parse("2019-01-29").inSeason(LocalDate.parse("2024-02-29"))).isTrue()
    }

    @Test
    fun holidayAndConcertFiltersMatchTheWeb() {
        assertThat(LocalDate.parse("2026-04-05").isHoliday()).isTrue()
        assertThat(LocalDate.parse("2026-04-06").isHoliday()).isFalse()
        assertThat(LocalDate.parse("2024-11-28").isHoliday()).isTrue()
        val body = VideoQuery(HomeSection.EVENTS, event = VideoEvent.CONCERTS).request(null, emptyList(), 5)
        assertThat(body["maxDistance"].toString()).isEqualTo("0.925")
        assertThat(body["filter"]!!.jsonObject["type"].toString()).contains("VIDEO")
        assertThat(body.containsKey("orderBy")).isFalse()
    }

    @Test
    fun oldMenusRetireOnlyTheRemovedDestinations() {
        val old = HomeSection.entries.filterNot { it == HomeSection.MAP }.map { HomeSectionSetting(it) }
        val result = HomeLayoutMigration.normalize(old).map { it.section }
        assertThat(result).containsAtLeast(HomeSection.TIMELINE, HomeSection.FAVORITES, HomeSection.MAP)
        assertThat(result).containsNoneOf(
            HomeSection.RANDOM, HomeSection.PARTNERS, HomeSection.FOLDERS, HomeSection.PHOTOS, HomeSection.SPEECH,
        )
    }
}
