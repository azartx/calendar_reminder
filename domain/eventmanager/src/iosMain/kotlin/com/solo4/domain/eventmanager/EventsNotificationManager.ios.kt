package com.solo4.domain.eventmanager

import com.solo4.core.calendar.CalendarWrapper
import com.solo4.core.calendar.model.CalendarEvent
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
        if (event.eventId <= 0) return
        if (event.eventTimeMillis <= 0L) return
        if (scheduleBeforeMillis < 0L) return
        val triggerAtMillis = event.eventTimeMillis - scheduleBeforeMillis
        val delayMillis = triggerAtMillis - calendar.millisNow
        if (delayMillis <= 0L) return

        val content = UNMutableNotificationContent().apply {
            setTitle(event.title)
            setBody(event.description)
            setSound(UNNotificationSound.defaultSound)
        }
        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(
            timeInterval = delayMillis / 1000.0,
            repeats = false,
        )
        val request = UNNotificationRequest.requestWithIdentifier(
            identifier = notificationId(event.eventId),
            content = content,
            trigger = trigger,
        )
        val identifier = notificationId(event.eventId)
        center.removePendingNotificationRequestsWithIdentifiers(listOf(identifier))
        center.addNotificationRequest(request, withCompletionHandler = null)
        center.requestAuthorizationWithOptions(
            options = UNAuthorizationOptionAlert or UNAuthorizationOptionSound,
            completionHandler = { _, _ -> },
        )
    }

    override fun cancelEvent(eventId: Int) {
        if (eventId <= 0) return
        val identifiers = listOf(notificationId(eventId))
        center.removePendingNotificationRequestsWithIdentifiers(identifiers)
        center.removeDeliveredNotificationsWithIdentifiers(identifiers)
    }

    override fun rescheduleEvent(event: CalendarEvent, scheduleBeforeMillis: Long) {
        cancelEvent(event.eventId)
        if (scheduleBeforeMillis < 0L) return
        scheduleEvent(event, scheduleBeforeMillis)
    }

    override fun restoreScheduledEvents(reminders: List<ScheduledReminder>) {
        reminders.forEach { reminder ->
            scheduleEvent(reminder.event, reminder.scheduleBeforeMillis)
        }
    }

    override fun canScheduleEvent(): Boolean = true
}

private fun notificationId(eventId: Int): String = "$NOTIFICATION_ID_PREFIX$eventId"
