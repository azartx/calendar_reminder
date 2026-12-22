package com.solo4.domain.eventmanager

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.solo4.core.calendar.CalendarWrapper
import com.solo4.core.calendar.model.CalendarEvent
import com.solo4.core.kmputils.MultiplatformContext
import com.solo4.domain.eventmanager.mapper.CalendarEventMapper
import com.solo4.domain.eventmanager.model.Event

private const val TAG = "AndroidEventNotificationManager"

actual fun getEventsNotificationManager(
    context: MultiplatformContext,
    calendar: CalendarWrapper
): EventsNotificationManager {
    return AndroidEventsNotificationManager(
        context,
        calendar,
        CalendarEventMapper()
    )
}

internal class AndroidEventsNotificationManager(
    private val context: MultiplatformContext,
    private val calendar: CalendarWrapper,
    private val mapper: CalendarEventMapper
) : EventsNotificationManager {

    private val _context: Context
        get() {
            return context.getContext() as Context
        }

    private val alarmManager by lazy { _context.getSystemService(AlarmManager::class.java) }

    override fun scheduleEvent(
        event: CalendarEvent,
        scheduleBeforeMillis: Long
    ) {
        scheduleEvent(event, scheduleBeforeMillis, reminderIndex = 0)
    }

    override fun scheduleEvent(
        event: CalendarEvent,
        scheduleBeforeMillis: Long,
        reminderIndex: Int
    ) {
        if (event.eventId <= 0) {
            Log.e(TAG, "Cannot schedule event without a valid eventId")
            return
        }
        // Negative value means "no reminder"; 0 means "at event time".
        if (scheduleBeforeMillis < 0L) {
            Log.d(TAG, "Skip scheduling: reminder disabled for eventId=${event.eventId}")
            return
        }
        if (reminderIndex !in 0 until MAX_REMINDERS_PER_EVENT) return
        if (!isFutureEvent(event, scheduleBeforeMillis)) {
            Log.w(TAG, "Past event can't be scheduled for notifying")
            return
        }

        val triggerAtMillis = event.eventTimeMillis - scheduleBeforeMillis
        val operation = createPendingIntent(event, reminderIndex)
        val showIntent = createShowPendingIntent(event.eventId)

        try {
            if (canScheduleEvent()) {
                // setAlarmClock is required for reliable overnight/Doze delivery.
                // setExactAndAllowWhileIdle is limited to ~1 fire / 9 minutes while idle,
                // so clustered morning reminders are dropped or heavily delayed.
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                    operation
                )
            } else {
                // Fallback when exact alarm access is not granted, so the reminder is not lost.
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    operation
                )
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Alarm manager is not allowed, falling back to inexact alarm.", e)
            try {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    operation
                )
            } catch (fallbackError: SecurityException) {
                Log.e(TAG, "Inexact alarm fallback failed.", fallbackError)
            }
        }
    }

    override fun cancelEvent(eventId: Int) {
        if (eventId <= 0) return
        val notificationManager = androidx.core.app.NotificationManagerCompat.from(_context)
        // Cancel legacy single-reminder alarm/notification from previous app versions.
        cancelPendingIntent(createLegacyPendingIntent(eventId))
        notificationManager.cancel(eventId)
        for (index in 0 until MAX_REMINDERS_PER_EVENT) {
            cancelPendingIntent(createPendingIntent(eventId, index))
            notificationManager.cancel(notificationId(eventId, index))
        }
    }

    override fun rescheduleEvent(
        event: CalendarEvent,
        scheduleBeforeMillis: Long
    ) {
        cancelEvent(event.eventId)
        if (scheduleBeforeMillis < 0L) return
        scheduleEvent(event, scheduleBeforeMillis, reminderIndex = 0)
    }

    override fun restoreScheduledEvents(reminders: List<ScheduledReminder>) {
        reminders.forEach { reminder ->
            scheduleEvent(reminder.event, reminder.scheduleBeforeMillis, reminder.reminderIndex)
        }
    }

    private fun cancelPendingIntent(pendingIntent: PendingIntent) {
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun isFutureEvent(event: CalendarEvent, scheduleBeforeMillis: Long): Boolean {
        val scheduleTimeMillis = event.eventTimeMillis - scheduleBeforeMillis
        return calendar.millisNow < scheduleTimeMillis
    }

    override fun canScheduleEvent(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    private fun createPendingIntent(event: CalendarEvent, reminderIndex: Int): PendingIntent {
        val intent = Intent(_context, CalendarNotificationsBroadcastReceiver::class.java).apply {
            putExtra(
                Event::class.simpleName,
                mapper.map(event).copy(reminderIndex = reminderIndex),
            )
        }
        return PendingIntent.getBroadcast(
            _context,
            reminderRequestCode(event.eventId, reminderIndex),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createPendingIntent(eventId: Int, reminderIndex: Int): PendingIntent {
        val intent = Intent(_context, CalendarNotificationsBroadcastReceiver::class.java)
        return PendingIntent.getBroadcast(
            _context,
            reminderRequestCode(eventId, reminderIndex),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createLegacyPendingIntent(eventId: Int): PendingIntent {
        val intent = Intent(_context, CalendarNotificationsBroadcastReceiver::class.java)
        return PendingIntent.getBroadcast(
            _context,
            eventId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createShowPendingIntent(eventId: Int): PendingIntent {
        val launchIntent = _context.packageManager
            .getLaunchIntentForPackage(_context.packageName)
            ?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(NotificationExtras.EXTRA_EVENT_ID, eventId)
            }
            ?: Intent().setPackage(_context.packageName)

        return PendingIntent.getActivity(
            _context,
            eventId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
