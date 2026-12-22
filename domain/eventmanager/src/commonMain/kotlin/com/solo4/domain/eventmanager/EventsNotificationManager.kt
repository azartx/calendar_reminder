package com.solo4.domain.eventmanager

import com.solo4.core.calendar.CalendarWrapper
import com.solo4.core.calendar.model.CalendarEvent
import com.solo4.core.kmputils.MultiplatformContext

const val MAX_REMINDERS_PER_EVENT = 8

expect fun getEventsNotificationManager(
    context: MultiplatformContext,
    calendar: CalendarWrapper
): EventsNotificationManager

data class ScheduledReminder(
    val event: CalendarEvent,
    val scheduleBeforeMillis: Long,
    val reminderIndex: Int = 0,
)

interface EventsNotificationManager {
    fun scheduleEvent(
        event: CalendarEvent,
        scheduleBeforeMillis: Long
    )

    fun scheduleEvent(
        event: CalendarEvent,
        scheduleBeforeMillis: Long,
        reminderIndex: Int
    ) {
        scheduleEvent(event, scheduleBeforeMillis)
    }

    fun cancelEvent(eventId: Int)

    fun rescheduleEvent(
        event: CalendarEvent,
        scheduleBeforeMillis: Long
    )

    fun rescheduleReminders(
        event: CalendarEvent,
        scheduleBeforeMillisList: List<Long>
    ) {
        cancelEvent(event.eventId)
        scheduleBeforeMillisList
            .filter { it >= 0L }
            .distinct()
            .sorted()
            .take(MAX_REMINDERS_PER_EVENT)
            .forEachIndexed { index, offset ->
                scheduleEvent(event, offset, index)
            }
    }

    fun restoreScheduledEvents(reminders: List<ScheduledReminder>)

    fun canScheduleEvent(): Boolean
}
