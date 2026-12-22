package com.solo4.domain.eventmanager

import com.solo4.core.calendar.CalendarWrapper
import com.solo4.core.calendar.model.CalendarEvent
import com.solo4.core.calendar.model.RepeatFrequency
import com.solo4.core.calendar.recurrence.nextOccurrenceForReminder
import com.solo4.core.kmputils.MultiplatformContext
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter

private const val NOTIFICATION_ID_PREFIX = "calendar_event_"

actual fun getEventsNotificationManager(
    context: MultiplatformContext,
    calendar: CalendarWrapper
): EventsNotificationManager {
    return IosEventsNotificationManager(calendar)
}

internal class IosEventsNotificationManager(
    private val calendar: CalendarWrapper,
) : EventsNotificationManager {

    private val center = UNUserNotificationCenter.currentNotificationCenter()

    override fun scheduleEvent(event: CalendarEvent, scheduleBeforeMillis: Long) {
        scheduleEvent(event, scheduleBeforeMillis, reminderIndex = 0)
    }

    override fun scheduleEvent(
        event: CalendarEvent,
        scheduleBeforeMillis: Long,
        reminderIndex: Int,
    ) {
        if (event.eventId <= 0) return
        if (event.eventTimeMillis <= 0L) return
        if (scheduleBeforeMillis < 0L) return
        if (reminderIndex !in 0 until MAX_REMINDERS_PER_EVENT) return
        val occurrence = if (event.repeatFrequency == RepeatFrequency.NONE) {
            event
        } else {
            event.nextOccurrenceForReminder(calendar.millisNow, scheduleBeforeMillis, calendar)
                ?: return
        }
        val triggerAtMillis = occurrence.eventTimeMillis - scheduleBeforeMillis
        val delayMillis = triggerAtMillis - calendar.millisNow
        if (delayMillis <= 0L) return

        val content = UNMutableNotificationContent().apply {
            setTitle(occurrence.title)
            setBody(occurrence.description)
            setSound(UNNotificationSound.defaultSound)
        }
        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(
            timeInterval = delayMillis / 1000.0,
            repeats = false,
        )
        val identifier = notificationId(event.eventId, reminderIndex)
        val request = UNNotificationRequest.requestWithIdentifier(
            identifier = identifier,
            content = content,
            trigger = trigger,
        )
        center.removePendingNotificationRequestsWithIdentifiers(listOf(identifier))
        center.addNotificationRequest(request, withCompletionHandler = null)
        center.requestAuthorizationWithOptions(
            options = UNAuthorizationOptionAlert or UNAuthorizationOptionSound,
            completionHandler = { _, _ -> },
        )
    }

    override fun cancelEvent(eventId: Int) {
        if (eventId <= 0) return
        val identifiers = buildList {
            add(legacyNotificationId(eventId))
            for (index in 0 until MAX_REMINDERS_PER_EVENT) {
                add(notificationId(eventId, index))
            }
        }
        center.removePendingNotificationRequestsWithIdentifiers(identifiers)
        center.removeDeliveredNotificationsWithIdentifiers(identifiers)
    }

    override fun rescheduleEvent(event: CalendarEvent, scheduleBeforeMillis: Long) {
        cancelEvent(event.eventId)
        if (scheduleBeforeMillis < 0L) return
        scheduleEvent(event, scheduleBeforeMillis, reminderIndex = 0)
    }

    override fun restoreScheduledEvents(reminders: List<ScheduledReminder>) {
        reminders.forEach { reminder ->
            scheduleEvent(reminder.event, reminder.scheduleBeforeMillis, reminder.reminderIndex)
        }
    }

    override fun canScheduleEvent(): Boolean = true
}

private fun notificationId(eventId: Int, reminderIndex: Int): String =
    "$NOTIFICATION_ID_PREFIX${eventId}_$reminderIndex"

private fun legacyNotificationId(eventId: Int): String = "$NOTIFICATION_ID_PREFIX$eventId"
