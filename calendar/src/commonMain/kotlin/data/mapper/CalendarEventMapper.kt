package com.solo4.calendarreminder.data.mapper

import com.solo4.calendarreminder.data.database.entity.DayEntity
import com.solo4.calendarreminder.data.database.entity.DayEventRelation
import com.solo4.calendarreminder.calendar.utils.encodeTags
import com.solo4.calendarreminder.calendar.utils.parseTags
import com.solo4.calendarreminder.data.database.entity.EventEntity
import com.solo4.core.calendar.model.CalendarEvent
import com.solo4.core.calendar.model.ItemColor
import com.solo4.core.calendar.model.Millis
import com.solo4.core.calendar.model.RepeatFrequency
import com.solo4.domain.eventmanager.MAX_REMINDERS_PER_EVENT

class CalendarEventMapper {

    fun mapToCalendarEvents(dayEventRelation: DayEventRelation): List<CalendarEvent> {
        return dayEventRelation.events
            .map { event ->
                mapEvent(event, dayId = dayEventRelation.day.yearMonthDaySum)
            }
    }

    fun mapToCalendarEvent(event: EventEntity): CalendarEvent {
        return mapEvent(event, dayId = event.dayId)
    }

    fun mapToDayEventRelation(
        events: List<CalendarEvent>,
        ofDayMillis: Long = events.firstOrNull()?.dayMillis ?: -1L
    ): DayEventRelation {
        require(events.isNotEmpty())

        return DayEventRelation(
            day = DayEntity(ofDayMillis),
            events = events.map(::mapToEventEntity)
        )
    }

    fun mapToDayEventRelation(event: CalendarEvent): EventEntity {
        return mapToEventEntity(event)
    }

    private fun mapEvent(event: EventEntity, dayId: Long): CalendarEvent {
        val fromColumn = decodeReminderOffsets(event.reminderOffsets)
        val reminders = when {
            fromColumn.isNotEmpty() -> fromColumn
            event.scheduleBeforeMillis >= 0L -> listOf(event.scheduleBeforeMillis)
            else -> emptyList()
        }
        return CalendarEvent(
            eventId = event.id,
            dayMillis = dayId,
            title = event.title,
            description = event.description,
            eventTimeMillis = event.eventTimeMillis,
            scheduleBeforeMillis = reminders.firstOrNull() ?: Millis.NONE.millis,
            reminderOffsetsMillis = reminders,
            repeatFrequency = parseRepeatFrequency(event.repeatFrequency),
            repeatEndDayId = event.repeatEndDayId,
            isFavourite = event.isFavourite,
            tags = parseTags(event.tags),
            color = parseItemColor(event.color),
        )
    }

    private fun mapToEventEntity(event: CalendarEvent): EventEntity {
        val reminders = event.reminderOffsets.take(MAX_REMINDERS_PER_EVENT)
        return EventEntity(
            id = event.eventId,
            dayId = event.dayMillis,
            title = event.title,
            description = event.description,
            eventTimeMillis = event.eventTimeMillis,
            scheduleBeforeMillis = reminders.firstOrNull() ?: Millis.NONE.millis,
            reminderOffsets = encodeReminderOffsets(reminders),
            repeatFrequency = event.repeatFrequency.name,
            repeatEndDayId = event.repeatEndDayId,
            isFavourite = event.isFavourite,
            tags = encodeTags(event.tags),
            color = event.color.name,
        )
    }

    private fun parseRepeatFrequency(raw: String): RepeatFrequency {
        return RepeatFrequency.entries.firstOrNull { it.name == raw } ?: RepeatFrequency.NONE
    }

    private fun parseItemColor(raw: String): ItemColor {
        return ItemColor.entries.firstOrNull { it.name == raw } ?: ItemColor.DEFAULT
    }

    companion object {
        fun encodeReminderOffsets(offsets: List<Long>): String {
            return offsets
                .filter { it >= 0L }
                .distinct()
                .sorted()
                .joinToString(",")
        }

        fun decodeReminderOffsets(raw: String): List<Long> {
            return raw
                .split(',')
                .mapNotNull { it.trim().toLongOrNull() }
                .filter { it >= 0L }
                .distinct()
                .sorted()
        }
    }
}
