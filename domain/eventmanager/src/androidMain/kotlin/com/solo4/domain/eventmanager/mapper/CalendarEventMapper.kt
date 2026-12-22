package com.solo4.domain.eventmanager.mapper

import com.solo4.core.calendar.model.CalendarEvent
import com.solo4.domain.eventmanager.model.Event

internal class CalendarEventMapper {

    fun map(calendarEvent: CalendarEvent): Event {
        return Event(
            eventId = calendarEvent.eventId,
            dayMillis = calendarEvent.dayMillis,
            title = calendarEvent.title,
            description = calendarEvent.description,
            eventTimeMillis = calendarEvent.eventTimeMillis,
            reminderOffsetMillis = calendarEvent.reminderOffsets.firstOrNull() ?: -1L,
            repeatFrequency = calendarEvent.repeatFrequency,
            repeatEndDayId = calendarEvent.repeatEndDayId,
        )
    }

    fun map(event: Event): CalendarEvent {
        val offset = event.reminderOffsetMillis
        return CalendarEvent(
            eventId = event.eventId,
            dayMillis = event.dayMillis,
            title = event.title,
            description = event.description,
            eventTimeMillis = event.eventTimeMillis,
            scheduleBeforeMillis = if (offset >= 0L) offset else -1L,
            reminderOffsetsMillis = if (offset >= 0L) listOf(offset) else emptyList(),
            repeatFrequency = event.repeatFrequency,
            repeatEndDayId = event.repeatEndDayId,
        )
    }
}
