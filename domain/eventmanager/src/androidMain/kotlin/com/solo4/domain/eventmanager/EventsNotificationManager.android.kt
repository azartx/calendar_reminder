package com.solo4.domain.eventmanager

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import com.solo4.core.calendar.CalendarWrapper
import com.solo4.core.calendar.model.CalendarEvent
import com.solo4.core.calendar.model.RepeatFrequency
import com.solo4.core.calendar.recurrence.nextOccurrenceForReminder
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
        scheduleAndroidReminder(
            context = _context,
            calendar = calendar,
            event = event,
            scheduleBeforeMillis = scheduleBeforeMillis,
            reminderIndex = reminderIndex,
        )
    }

    override fun cancelEvent(eventId: Int) {
        if (eventId <= 0) return
        val notificationManager = NotificationManagerCompat.from(_context)
        // Cancel legacy single-reminder alarm/notification from previous app versions.
        cancelPendingIntent(_context, createLegacyPendingIntent(_context, eventId))
        notificationManager.cancel(eventId)
        for (index in 0 until MAX_REMINDERS_PER_EVENT) {
            cancelPendingIntent(_context, createPendingIntent(_context, eventId, index))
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

    override fun canScheduleEvent(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }
}

internal fun scheduleAndroidReminder(
    context: Context,
    calendar: CalendarWrapper,
    event: CalendarEvent,
    scheduleBeforeMillis: Long,
    reminderIndex: Int,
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

    val occurrence = if (event.repeatFrequency == RepeatFrequency.NONE) {
        event
    } else {
        event.nextOccurrenceForReminder(calendar.millisNow, scheduleBeforeMillis, calendar)
            ?: return
    }
    if (calendar.millisNow >= occurrence.eventTimeMillis - scheduleBeforeMillis) {
        Log.w(TAG, "Past event can't be scheduled for notifying")
        return
    }

    val triggerAtMillis = occurrence.eventTimeMillis - scheduleBeforeMillis
    val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
    val mapper = CalendarEventMapper()
    val operation = createPendingIntent(
        context = context,
        event = occurrence,
        scheduleBeforeMillis = scheduleBeforeMillis,
        reminderIndex = reminderIndex,
        mapper = mapper,
    )
    val showIntent = createShowPendingIntent(context, occurrence.eventId)

    try {
        val canScheduleExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        if (canScheduleExact) {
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

private fun cancelPendingIntent(context: Context, pendingIntent: PendingIntent) {
    val alarmManager = context.getSystemService(AlarmManager::class.java)
    alarmManager?.cancel(pendingIntent)
    pendingIntent.cancel()
}

private fun createPendingIntent(
    context: Context,
    event: CalendarEvent,
    scheduleBeforeMillis: Long,
    reminderIndex: Int,
    mapper: CalendarEventMapper,
): PendingIntent {
    val parcelEvent = mapper.map(event).copy(
        reminderIndex = reminderIndex,
        reminderOffsetMillis = scheduleBeforeMillis,
    )
    val intent = Intent(context, CalendarNotificationsBroadcastReceiver::class.java).apply {
        putExtra(Event::class.simpleName, parcelEvent)
    }
    return PendingIntent.getBroadcast(
        context,
        reminderRequestCode(event.eventId, reminderIndex),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

private fun createPendingIntent(
    context: Context,
    eventId: Int,
    reminderIndex: Int,
): PendingIntent {
    val intent = Intent(context, CalendarNotificationsBroadcastReceiver::class.java)
    return PendingIntent.getBroadcast(
        context,
        reminderRequestCode(eventId, reminderIndex),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

private fun createLegacyPendingIntent(context: Context, eventId: Int): PendingIntent {
    val intent = Intent(context, CalendarNotificationsBroadcastReceiver::class.java)
    return PendingIntent.getBroadcast(
        context,
        eventId,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

private fun createShowPendingIntent(context: Context, eventId: Int): PendingIntent {
    val launchIntent = context.packageManager
        .getLaunchIntentForPackage(context.packageName)
        ?.apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(NotificationExtras.EXTRA_EVENT_ID, eventId)
        }
        ?: Intent().setPackage(context.packageName)

    return PendingIntent.getActivity(
        context,
        eventId,
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}
