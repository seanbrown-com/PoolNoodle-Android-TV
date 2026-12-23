package nl.giejay.android.tv.immich.home

import androidx.annotation.StringRes
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import nl.giejay.android.tv.immich.R
import java.time.LocalDate
import java.time.ZonedDateTime

private const val BIRTHDAY_DISTANCE = 0.94
private const val HOLIDAY_DISTANCE = 0.935
private const val CONCERT_DISTANCE = 0.925
private const val RECITAL_DISTANCE = 0.89

internal enum class VideoEvent(@StringRes val label: Int, val prompt: String, val distance: Double) {
    BIRTHDAYS(R.string.video_birthdays, "birthday party cake candles", BIRTHDAY_DISTANCE),
    HOLIDAYS(R.string.video_holidays, "holiday celebration decorations gifts", HOLIDAY_DISTANCE),
    CONCERTS(R.string.video_concerts, "live music concert on stage", CONCERT_DISTANCE),
    RECITALS(R.string.video_recitals, "a school recital", RECITAL_DISTANCE),
}

internal data class VideoQuery(
    val section: HomeSection,
    val year: Int? = null,
    val date: LocalDate? = null,
    val term: String = "",
    val ascending: Boolean = false,
    val locationIds: List<String>? = null,
    val event: VideoEvent? = null,
    val now: ZonedDateTime = ZonedDateTime.now(),
) {
    val cloud get() = section == HomeSection.WORDS || section == HomeSection.TAGS
    val indexed get() = cloud
    val calendar get() = section == HomeSection.SEASONAL || event == VideoEvent.HOLIDAYS

    fun matching(days: List<RecordingDay>): Set<LocalDate> = when {
        date != null -> setOf(date)
        year != null -> days.map { it.date }.filter { it.year == year }.toSet()
        section == HomeSection.SEASONAL -> days.map { it.date }.filter { it.inSeason(now.toLocalDate()) }.toSet()
        event == VideoEvent.HOLIDAYS -> days.map { it.date }.filter { it.isHoliday() }.toSet()
        else -> emptySet()
    }

    fun windows(dates: Set<LocalDate>): List<DateWindow> = when {
        year != null && date == null -> listOf(DateWindow(dates.min(), dates.max()))
        section == HomeSection.SEASONAL -> seasonWindows(dates)
        else -> dates.map { DateWindow(it) }
    }
}

private const val PAGE_SIZE = 40

internal fun VideoQuery.request(cursor: String?, dates: List<DateWindow>, recentMonths: Int) = buildJsonObject {
    put("size", PAGE_SIZE)
    cursor?.let { put("cursor", it) }
    putJsonObject("filter") {
        putJsonObject("type") { put("eq", "VIDEO") }
        putJsonObject("visibility") { put("eq", "timeline") }
        putJsonObject("isOffline") { put("eq", false) }
        if (section == HomeSection.FAVORITES) putJsonObject("isFavorite") { put("eq", true) }
        if (section == HomeSection.RECENT) putJsonObject("takenAt") {
            put("gte", now.minusMonths(recentMonths.toLong()).toInstant().toString())
            put("lte", now.toInstant().toString())
        }
        if (dates.isNotEmpty()) putJsonArray("or") {
            dates.forEach { window ->
                addJsonObject {
                    putJsonObject("takenAt") {
                        put("gte", window.gte)
                        put("lt", window.lt)
                    }
                }
            }
        }
    }
    if (event != null && dates.isEmpty()) {
        put("query", event.prompt)
        put("maxDistance", event.distance)
    } else {
        putJsonObject("orderBy") {
            put("field", "localDateTime")
            put("direction", if (ascending) "asc" else "desc")
        }
    }
}
