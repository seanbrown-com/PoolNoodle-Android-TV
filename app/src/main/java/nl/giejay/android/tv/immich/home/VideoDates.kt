package nl.giejay.android.tv.immich.home

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.MonthDay
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import kotlin.math.abs

private const val SEASON_RADIUS = 30L
private const val EARLIEST_OFFSET = 14
private const val LATEST_OFFSET = -12

internal fun LocalDate.inSeason(today: LocalDate): Boolean =
    (year - 1..year + 1).any { abs(ChronoUnit.DAYS.between(this, today.withYear(it))) <= SEASON_RADIUS }

// Same recorded-date holidays and Gregorian computus as the web Home videos catalog.
private val fixed = setOf("--01-01", "--02-14", "--07-04", "--10-31", "--12-24", "--12-25", "--12-31")

@Suppress("MagicNumber")
internal fun LocalDate.isHoliday(): Boolean = MonthDay.from(this).toString() in fixed || this == easter(year) ||
    when (monthValue) {
        11 -> dayOfWeek == DayOfWeek.THURSDAY && dayOfMonth in 22..28
        5 -> dayOfWeek == DayOfWeek.MONDAY && dayOfMonth >= 25
        9 -> dayOfWeek == DayOfWeek.MONDAY && dayOfMonth <= 7
        else -> false
    }

@Suppress("MagicNumber", "VariableNaming", "MaxLineLength")
private fun easter(year: Int): LocalDate {
    val a = year % 19
    val b = year / 100
    val c = year % 100
    val f = (b + 8) / 25
    val g = (b - f + 1) / 3
    val h = (19 * a + b - b / 4 - g + 15) % 30
    val l = (32 + 2 * (b % 4) + 2 * (c / 4) - h - (c % 4)) % 7
    val m = (a + 11 * h + 22 * l) / 451
    val n = h + l - 7 * m + 114
    return LocalDate.of(year, n / 31, n % 31 + 1)
}

// Search uses UTC. The final localDateTime check excludes recordings on adjacent days.
internal data class DateWindow(val first: LocalDate, val last: LocalDate = first) {
    val gte get() = first.atStartOfDay().toInstant(ZoneOffset.ofHours(EARLIEST_OFFSET)).toString()
    val lt get() = last.plusDays(1).atStartOfDay().toInstant(ZoneOffset.ofHours(LATEST_OFFSET)).toString()
}

internal fun seasonWindows(days: Set<LocalDate>): List<DateWindow> =
    days.groupBy { it.year to (it.monthValue <= java.time.Month.JUNE.value) }
        .values.map { DateWindow(it.min(), it.max()) }
