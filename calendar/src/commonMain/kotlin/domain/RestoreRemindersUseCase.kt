package com.solo4.calendarreminder.calendar.domain

import com.solo4.calendarreminder.data.database.dao.EventsDao
import com.solo4.calendarreminder.data.mapper.CalendarEventMapper
import com.solo4.core.calendar.CalendarWrapper
import com.solo4.domain.eventmanager.EventsNotificationManager
import com.solo4.domain.eventmanager.MAX_REMINDERS_PER_EVENT
import com.solo4.domain.eventmanager.ScheduledReminder

class RestoreRemindersUseCase(
    private val eventsDao: EventsDao,
    private val mapper: CalendarEventMapper,
    private val eventsNotificationManager: EventsNotificationManager,
    private val calendar: CalendarWrapper,
) {

    suspend operator fun invoke() {
        val now = calendar.millisNow
        val events = eventsDao.getAllEvents().map(mapper::mapToCalendarEvent)
        events.forEach { event ->
            eventsNotificationManager.cancelEvent(event.eventId)
        }
        val reminders = events.flatMap { event ->
            if (event.eventTimeMillis <= 0L) return@flatMap emptyList()
            event.reminderOffsets.mapIndexedNotNull { index, offset ->
                if (offset >= 0L &&
                    index < MAX_REMINDERS_PER_EVENT &&
                    now < event.eventTimeMillis - offset
                ) {
                    ScheduledReminder(
                        event = event,
                        scheduleBeforeMillis = offset,
                        reminderIndex = index,
                    )
                } else {
                    null
                }
            }
        }

        eventsNotificationManager.restoreScheduledEvents(reminders)
    }
}
