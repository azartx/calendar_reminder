package com.solo4.domain.eventmanager

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.solo4.core.calendar.getPlatformCalendar
import com.solo4.core.calendar.model.RepeatFrequency
import com.solo4.core.calendar.recurrence.nextOccurrenceForReminder
import com.solo4.domain.eventmanager.mapper.CalendarEventMapper
import com.solo4.domain.eventmanager.model.Event
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val CALENDAR_EVENTS_CHANNEL_ID = "CM_channel"
private const val TAG = "CalendarNotificationsBroadcastReceiver"
private const val ACTION_SNOOZE = "com.solo4.domain.eventmanager.ACTION_SNOOZE"
private const val SNOOZE_DELAY_MILLIS = 15 * 60 * 1000L

class CalendarNotificationsBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        val appContext = context?.applicationContext ?: return
        val mapper = CalendarEventMapper()
        val parcelEvent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent?.getParcelableExtra(Event::class.simpleName, Event::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra(Event::class.simpleName)
        }
        val event = parcelEvent?.let(mapper::map)

        if (parcelEvent == null || event == null) {
            Log.e(TAG, "Calendar event for notification is null")
            return
        }
        val reminderIndex = parcelEvent.reminderIndex

        val notificationManager = NotificationManagerCompat.from(appContext)
        val notifId = notificationId(event.eventId, reminderIndex)
        if (intent?.action == ACTION_SNOOZE) {
            notificationManager.cancel(notifId)
            scheduleSnooze(appContext, parcelEvent)
            return
        }
        scheduleNextRecurringOccurrenceIfNeeded(appContext, parcelEvent, mapper)

        if (!notificationManager.areNotificationsEnabled()) {
            Log.w(TAG, "Notifications are disabled; skip notify for eventId=${event.eventId}")
            return
        }

        createNotificationChannelIfNeed(appContext)

        val contentIntent = appContext.packageManager
            .getLaunchIntentForPackage(appContext.packageName)
            ?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(NotificationExtras.EXTRA_EVENT_ID, event.eventId)
            }
            ?.let { launchIntent ->
                PendingIntent.getActivity(
                    appContext,
                    notifId,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }

        val smallIcon = appContext.resources.getIdentifier(
            "ic_notification",
            "drawable",
            appContext.packageName
        ).takeIf { it != 0 } ?: android.R.drawable.ic_menu_my_calendar

        val cleanDescription = stripMarkdown(event.description).trim()
        val timeText = if (event.eventTimeMillis > 0L) {
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(event.eventTimeMillis))
        } else {
            null
        }
        val contentText = listOfNotNull(timeText, cleanDescription.takeIf { it.isNotBlank() })
            .joinToString(" · ")
        val bigText = listOfNotNull(
            timeText,
            cleanDescription.takeIf { it.isNotBlank() } ?: event.title
        ).joinToString("\n")

        val snoozeLabel = appContext.resources.getIdentifier(
            "calendar_notification_snooze",
            "string",
            appContext.packageName
        ).takeIf { it != 0 }?.let(appContext::getString) ?: "Snooze 15 min"

        val snoozeIntent = Intent(appContext, CalendarNotificationsBroadcastReceiver::class.java).apply {
            action = ACTION_SNOOZE
            putExtra(
                Event::class.simpleName,
                mapper.map(event).copy(reminderIndex = reminderIndex),
            )
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            appContext,
            snoozeActionRequestCode(event.eventId, reminderIndex),
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appContext, CALENDAR_EVENTS_CHANNEL_ID)
            .setContentTitle(event.title)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setSmallIcon(smallIcon)
            .setContentIntent(contentIntent)
            .addAction(0, snoozeLabel, snoozePendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .apply {
                if (event.eventTimeMillis > 0L) {
                    setWhen(event.eventTimeMillis)
                    setShowWhen(true)
                }
            }
            .build()

        try {
            notificationManager.notify(notifId, notification)
        } catch (e: SecurityException) {
            Log.e(TAG, "Missing notification permission for eventId=${event.eventId}", e)
        }
    }

    private fun scheduleNextRecurringOccurrenceIfNeeded(
        appContext: Context,
        parcelEvent: Event,
        mapper: CalendarEventMapper,
    ) {
        if (parcelEvent.repeatFrequency == RepeatFrequency.NONE) return
        val offset = parcelEvent.reminderOffsetMillis
        if (offset < 0L) return
        val calendar = getPlatformCalendar()
        val event = mapper.map(parcelEvent)
        val triggerAtMillis = parcelEvent.eventTimeMillis - offset
        val threshold = maxOf(calendar.millisNow, triggerAtMillis) + 1L
        val nextOccurrence = event.nextOccurrenceForReminder(threshold, offset, calendar) ?: return
        scheduleAndroidReminder(
            context = appContext,
            calendar = calendar,
            event = nextOccurrence,
            scheduleBeforeMillis = offset,
            reminderIndex = parcelEvent.reminderIndex,
        )
    }

    private fun scheduleSnooze(appContext: Context, event: Event) {
        val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
        val showIntent = appContext.packageManager
            .getLaunchIntentForPackage(appContext.packageName)
            ?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(NotificationExtras.EXTRA_EVENT_ID, event.eventId)
            }
            ?.let { launchIntent ->
                PendingIntent.getActivity(
                    appContext,
                    notificationId(event.eventId, event.reminderIndex),
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }
        val triggerIntent = Intent(appContext, CalendarNotificationsBroadcastReceiver::class.java).apply {
            putExtra(Event::class.simpleName, event)
        }
        val operation = PendingIntent.getBroadcast(
            appContext,
            snoozeTriggerRequestCode(event.eventId, event.reminderIndex),
            triggerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerAtMillis = System.currentTimeMillis() + SNOOZE_DELAY_MILLIS
        try {
            val canScheduleExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
            if (canScheduleExact && showIntent != null) {
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                    operation
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    operation
                )
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Cannot schedule snoozed reminder for eventId=${event.eventId}", e)
        }
    }

    private fun stripMarkdown(text: String): String {
        return text
            .replace(Regex("!\\[[^\\]]*]\\([^)]*\\)"), "")
            .replace(Regex("\\[([^\\]]+)]\\([^)]*\\)"), "$1")
            .replace(Regex("\\*\\*(.+?)\\*\\*"), "$1")
            .replace(Regex("__(.+?)__"), "$1")
            .replace(Regex("`([^`]+)`"), "$1")
            .replace(Regex("(?m)^\\s{0,3}#{1,6}\\s+"), "")
            .replace(Regex("(?m)^\\s*[-*+]\\s+"), "• ")
            .trim()
    }

    private fun createNotificationChannelIfNeed(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CALENDAR_EVENTS_CHANNEL_ID) != null) return

        val channelName = context.resources.getIdentifier(
            "calendar_events_channel_name",
            "string",
            context.packageName
        ).takeIf { it != 0 }?.let(context::getString) ?: "Calendar reminders"

        val channelDescription = context.resources.getIdentifier(
            "calendar_events_channel_description",
            "string",
            context.packageName
        ).takeIf { it != 0 }?.let(context::getString)
            ?: "Notifications for upcoming calendar events"

        val channel = NotificationChannel(
            CALENDAR_EVENTS_CHANNEL_ID,
            channelName,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = channelDescription
        }
        nm.createNotificationChannel(channel)
    }
}
