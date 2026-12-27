package kz.afisha.app.logic

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kz.afisha.app.data.Event

/** Екі шеті де кіретін күндер аралығы. */
data class DateRange(val from: LocalDate, val to: LocalDate) {
    companion object {
        fun day(date: LocalDate) = DateRange(date, date)

        /** Алдағы не қазір өтіп жатқан демалыс. */
        fun weekend(today: LocalDate): DateRange = when (today.dayOfWeek) {
            DayOfWeek.SUNDAY -> day(today)
            else -> {
                val saturday = today.plusDays((DayOfWeek.SATURDAY.value - today.dayOfWeek.value).toLong())
                DateRange(saturday, saturday.plusDays(1))
            }
        }

        fun nextDays(today: LocalDate, days: Long) = DateRange(today, today.plusDays(days - 1))
    }
}

fun Long.toLocal(zone: ZoneId = ZoneId.systemDefault()): LocalDateTime =
    Instant.ofEpochMilli(this).atZone(zone).toLocalDateTime()

/** Бірнеше күнге созылатын көрме де аралыққа түссе көрінеді. */
fun Event.isIn(range: DateRange, zone: ZoneId = ZoneId.systemDefault()): Boolean {
    val first = startAt.toLocal(zone).toLocalDate()
    val last = maxOf(startAt, endAt - 1).toLocal(zone).toLocalDate()
    return !first.isAfter(range.to) && !last.isBefore(range.from)
}

const val DAY_MS = 24 * 60 * 60 * 1000L

/** Еске салуға дейінгі уақыт: іс-шарадан 24 сағат бұрын. Кеш болса бірден, өтіп кетсе null. */
fun reminderDelay(startAt: Long, now: Long): Long? =
    if (startAt <= now) null else (startAt - DAY_MS - now).coerceAtLeast(0)
