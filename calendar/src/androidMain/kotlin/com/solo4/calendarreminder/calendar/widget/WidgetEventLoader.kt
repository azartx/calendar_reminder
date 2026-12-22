package com.solo4.calendarreminder.calendar.widget

import com.solo4.calendarreminder.data.database.CalendarEventsDatabaseHolder
import com.solo4.calendarreminder.data.mapper.CalendarEventMapper
import com.solo4.core.calendar.CalendarWrapper
import com.solo4.core.calendar.getDateFormatter
import com.solo4.core.calendar.getPlatformCalendar
import com.solo4.core.calendar.model.CalendarEvent
import com.solo4.core.calendar.model.RepeatFrequency
import com.solo4.core.calendar.recurrence.RecurrenceCalculator
import com.solo4.core.calendar.recurrence.nextOccurrenceForReminder
import com.solo4.core.calendar.recurrence.occursOnDay

data class WidgetEventData(
    val eventId: Int,
    val title: String,
    val timeText: String,
    val sortMillis: Long,
)

suspend fun loadNextWidgetEvent(): WidgetEventData? {
    val calendar = getPlatformCalendar()
    val mapper = CalendarEventMapper()
    val now = calendar.millisNow
    val todayDayId = RecurrenceCalculator.dayIdOf(
        calendar.yearOf(now),
        calendar.monthOf(now),
        calendar.dayOfMonthOf(now),
    )
    val events = CalendarEventsDatabaseHolder.instance.eventsDao()
        .getAllEvents()
        .map(mapper::mapToCalendarEvent)
    return events
        .mapNotNull { event -> upcomingOccurrence(event, calendar, now, todayDayId) }
        .minByOrNull { it.sortMillis }
}

private fun upcomingOccurrence(
    event: CalendarEvent,
    calendar: CalendarWrapper,
    now: Long,
    todayDayId: Long,
): WidgetEventData? {
    if (event.eventTimeMillis > 0L) {
        val occurrence = if (event.repeatFrequency == RepeatFrequency.NONE) {
            event.takeIf { it.eventTimeMillis > now }
        } else {
            event.nextOccurrenceForReminder(
                nowMillis = now,
                scheduleBeforeMillis = 0L,
                calendar = calendar,
            )
        } ?: return null
        val pattern = if (occurrence.dayMillis == todayDayId) "HH:mm" else "dd.MM HH:mm"
        val timeText = getDateFormatter().formatByPattern(occurrence.eventTimeMillis, pattern)
        return WidgetEventData(
            eventId = occurrence.eventId,
            title = occurrence.title,
            timeText = timeText,
            sortMillis = occurrence.eventTimeMillis,
        )
    }
    val dayId = nextAllDayDayId(event, todayDayId) ?: return null
    val dayStart = calendar.millisOf(
        year = (dayId / 10_000L).toInt(),
        month = ((dayId / 100L) % 100L).toInt(),
        day = (dayId % 100L).toInt(),
    )
    val timeText = getDateFormatter().formatByPattern(dayStart, "dd.MM.yyyy")
    return WidgetEventData(
        eventId = event.eventId,
        title = event.title,
        timeText = timeText,
        sortMillis = dayStart,
    )
}

private fun nextAllDayDayId(event: CalendarEvent, todayDayId: Long): Long? {
    if (event.repeatFrequency == RepeatFrequency.NONE) {
        return event.dayMillis.takeIf { it >= todayDayId }
    }
    val fromDayId = maxOf(todayDayId, event.dayMillis)
    val endDayId = event.repeatEndDayId
    if (endDayId != null && fromDayId > endDayId) return null
    val startEpoch = RecurrenceCalculator.dayIdToEpochDay(fromDayId)
    val maxEpoch = startEpoch + 366L * 2L
    val endEpoch = if (endDayId != null) {
        minOf(RecurrenceCalculator.dayIdToEpochDay(endDayId), maxEpoch)
    } else {
        maxEpoch
    }
    var epoch = startEpoch
    while (epoch <= endEpoch) {
        val dayId = RecurrenceCalculator.epochDayToDayId(epoch)
        if (event.occursOnDay(dayId)) return dayId
        epoch++
    }
    return null
}
