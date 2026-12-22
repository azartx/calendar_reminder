package com.solo4.core.calendar.recurrence

import com.solo4.core.calendar.CalendarWrapper
import com.solo4.core.calendar.model.CalendarEvent
import com.solo4.core.calendar.model.RepeatFrequency

/**
 * Pure dayId-based recurrence calculations (dayId format: YYYYMMDD).
 */
object RecurrenceCalculator {

    private const val MAX_SEARCH_DAYS = 366L * 8L

    fun occursOnDay(event: CalendarEvent, dayId: Long): Boolean {
        if (event.repeatFrequency == RepeatFrequency.NONE) {
            return event.dayMillis == dayId
        }
        if (dayId < event.dayMillis) return false
        val endDayId = event.repeatEndDayId
        if (endDayId != null && dayId > endDayId) return false

        val startEpoch = dayIdToEpochDay(event.dayMillis)
        val targetEpoch = dayIdToEpochDay(dayId)
        return when (event.repeatFrequency) {
            RepeatFrequency.NONE -> false
            RepeatFrequency.DAILY -> true
            RepeatFrequency.WEEKLY -> (targetEpoch - startEpoch) % 7L == 0L
            RepeatFrequency.MONTHLY -> {
                val start = parseDayId(event.dayMillis)
                val target = parseDayId(dayId)
                target.day == start.day
            }
            RepeatFrequency.YEARLY -> {
                val start = parseDayId(event.dayMillis)
                val target = parseDayId(dayId)
                target.month == start.month && target.day == start.day
            }
        }
    }

    fun occurrenceTimeMillis(
        event: CalendarEvent,
        occurrenceDayId: Long,
        calendar: CalendarWrapper,
    ): Long {
        if (event.eventTimeMillis <= 0L) return 0L
        val baseStart = dayStartMillis(event.dayMillis, calendar)
        val timeOfDay = event.eventTimeMillis - baseStart
        val occurrenceStart = dayStartMillis(occurrenceDayId, calendar)
        return occurrenceStart + timeOfDay
    }

    /**
     * Returns concrete occurrences of [this] event within [startDayId]..[endDayId] inclusive.
     * Recurring occurrences keep the base eventId but get their own dayId and event time.
     */
    fun expandOccurrences(
        event: CalendarEvent,
        startDayId: Long,
        endDayId: Long,
        calendar: CalendarWrapper,
    ): List<CalendarEvent> {
        if (event.repeatFrequency == RepeatFrequency.NONE) {
            return if (event.dayMillis in startDayId..endDayId) listOf(event) else emptyList()
        }
        val fromDayId = maxOf(startDayId, event.dayMillis)
        val toDayId = minOf(endDayId, event.repeatEndDayId ?: endDayId)
        if (fromDayId > toDayId) return emptyList()

        val fromEpoch = dayIdToEpochDay(fromDayId)
        val toEpoch = dayIdToEpochDay(toDayId)
        val result = mutableListOf<CalendarEvent>()
        var epoch = fromEpoch
        while (epoch <= toEpoch) {
            val dayId = epochDayToDayId(epoch)
            if (occursOnDay(event, dayId)) {
                result += event.copy(
                    dayMillis = dayId,
                    eventTimeMillis = occurrenceTimeMillis(event, dayId, calendar),
                )
            }
            epoch++
        }
        return result
    }

    /**
     * Finds the next occurrence of this event whose reminder trigger
     * (occurrence time - [scheduleBeforeMillis]) is strictly after [nowMillis].
     */
    fun nextOccurrenceForReminder(
        event: CalendarEvent,
        nowMillis: Long,
        scheduleBeforeMillis: Long,
        calendar: CalendarWrapper,
    ): CalendarEvent? {
        if (event.eventTimeMillis <= 0L) return null
        if (event.repeatFrequency == RepeatFrequency.NONE) {
            return if (event.eventTimeMillis - scheduleBeforeMillis > nowMillis) event else null
        }

        val nowYear = calendar.yearOf(nowMillis)
        val nowMonth = calendar.monthOf(nowMillis)
        val nowDay = calendar.dayOfMonthOf(nowMillis)
        val todayDayId = dayIdOf(nowYear, nowMonth, nowDay)
        val fromDayId = maxOf(event.dayMillis, todayDayId)
        val endDayId = event.repeatEndDayId
        if (endDayId != null && fromDayId > endDayId) return null

        val startEpoch = dayIdToEpochDay(fromDayId)
        val maxSearchEpoch = startEpoch + MAX_SEARCH_DAYS
        val limitedEndEpoch = if (endDayId != null) {
            minOf(dayIdToEpochDay(endDayId), maxSearchEpoch)
        } else {
            maxSearchEpoch
        }
        var epoch = startEpoch
        while (epoch <= limitedEndEpoch) {
            val dayId = epochDayToDayId(epoch)
            if (occursOnDay(event, dayId)) {
                val occurrenceTime = occurrenceTimeMillis(event, dayId, calendar)
                if (occurrenceTime - scheduleBeforeMillis > nowMillis) {
                    return event.copy(
                        dayMillis = dayId,
                        eventTimeMillis = occurrenceTime,
                    )
                }
            }
            epoch++
        }
        return null
    }

    fun dayIdOf(year: Int, month: Int, day: Int): Long {
        return year.toLong() * 10_000L + month.toLong() * 100L + day.toLong()
    }

    fun dayIdToEpochDay(dayId: Long): Long {
        val date = parseDayId(dayId)
        return civilToEpochDay(date.year, date.month, date.day)
    }

    fun epochDayToDayId(epochDay: Long): Long {
        val (year, month, day) = epochDayToCivil(epochDay)
        return dayIdOf(year, month, day)
    }

    private fun dayStartMillis(dayId: Long, calendar: CalendarWrapper): Long {
        val date = parseDayId(dayId)
        return calendar.millisOf(date.year, date.month, date.day)
    }

    private data class DayParts(val year: Int, val month: Int, val day: Int)

    private fun parseDayId(dayId: Long): DayParts {
        return DayParts(
            year = (dayId / 10_000L).toInt(),
            month = ((dayId / 100L) % 100L).toInt(),
            day = (dayId % 100L).toInt(),
        )
    }

    // Howard Hinnant's civil date algorithms (days since 1970-01-01).
    private fun civilToEpochDay(year: Int, month: Int, day: Int): Long {
        var y = year.toLong()
        val m = month.toLong()
        val d = day.toLong()
        if (m <= 2) y -= 1
        val era = (if (y >= 0) y else y - 399) / 400
        val yoe = y - era * 400
        val doy = (153 * (m + if (m > 2) -3 else 9) + 2) / 5 + d - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097 + doe - 719468
    }

    private fun epochDayToCivil(epochDay: Long): Triple<Int, Int, Int> {
        val z = epochDay + 719468
        val era = (if (z >= 0) z else z - 146096) / 146097
        val doe = z - era * 146097
        val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
        val y = yoe + era * 400
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val day = doy - (153 * mp + 2) / 5 + 1
        val month = mp + if (mp < 10) 3 else -9
        val year = y + if (month <= 2) 1 else 0
        return Triple(year.toInt(), month.toInt(), day.toInt())
    }
}

fun CalendarEvent.occursOnDay(dayId: Long): Boolean =
    RecurrenceCalculator.occursOnDay(this, dayId)

fun CalendarEvent.expandOccurrences(
    startDayId: Long,
    endDayId: Long,
    calendar: CalendarWrapper,
): List<CalendarEvent> =
    RecurrenceCalculator.expandOccurrences(this, startDayId, endDayId, calendar)

fun CalendarEvent.nextOccurrenceForReminder(
    nowMillis: Long,
    scheduleBeforeMillis: Long,
    calendar: CalendarWrapper,
): CalendarEvent? =
    RecurrenceCalculator.nextOccurrenceForReminder(this, nowMillis, scheduleBeforeMillis, calendar)
