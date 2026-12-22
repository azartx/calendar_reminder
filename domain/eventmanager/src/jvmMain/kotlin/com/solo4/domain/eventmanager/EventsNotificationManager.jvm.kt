package com.solo4.domain.eventmanager

import com.solo4.core.calendar.CalendarWrapper
import com.solo4.core.calendar.model.CalendarEvent
import com.solo4.core.calendar.model.RepeatFrequency
import com.solo4.core.calendar.recurrence.nextOccurrenceForReminder
import com.solo4.core.kmputils.MultiplatformContext
import java.awt.Color
import java.awt.Image
import java.awt.SystemTray
import java.awt.Toolkit
import java.awt.TrayIcon
import java.awt.image.BufferedImage
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import javax.swing.SwingUtilities

actual fun getEventsNotificationManager(
    context: MultiplatformContext,
    calendar: CalendarWrapper
): EventsNotificationManager {
    return JvmEventsNotificationManager(calendar)
}

internal class JvmEventsNotificationManager(
    private val calendar: CalendarWrapper,
) : EventsNotificationManager {

    private val scheduler = Executors.newSingleThreadScheduledExecutor { runnable ->
        Thread(runnable, "calendar-reminder-scheduler").apply { isDaemon = true }
    }
    private val scheduledTasks = ConcurrentHashMap<Long, ScheduledFuture<*>>()

    @Volatile
    private var trayIcon: TrayIcon? = null

    init {
        SwingUtilities.invokeLater { ensureTrayIcon() }
        Runtime.getRuntime().addShutdownHook(
            Thread {
                shutdown()
            },
        )
    }

    override fun scheduleEvent(
        event: CalendarEvent,
        scheduleBeforeMillis: Long,
    ) {
        scheduleEvent(event, scheduleBeforeMillis, reminderIndex = 0)
    }

    override fun scheduleEvent(
        event: CalendarEvent,
        scheduleBeforeMillis: Long,
        reminderIndex: Int,
    ) {
        if (event.eventId <= 0) return
        if (scheduleBeforeMillis < 0L) return
        if (reminderIndex !in 0 until MAX_REMINDERS_PER_EVENT) return
        if (!canScheduleEvent()) return

        val occurrence = if (event.repeatFrequency == RepeatFrequency.NONE) {
            event
        } else {
            event.nextOccurrenceForReminder(calendar.millisNow, scheduleBeforeMillis, calendar)
                ?: return
        }

        val triggerAt = occurrence.eventTimeMillis - scheduleBeforeMillis
        val delayMillis = triggerAt - calendar.millisNow
        if (delayMillis <= 0L) return

        val key = taskKey(occurrence.eventId, reminderIndex)
        scheduledTasks.remove(key)?.cancel(false)

        val future = scheduler.schedule(
            {
                scheduledTasks.remove(key)
                showNotification(occurrence)
                scheduleNextOccurrenceIfRecurring(occurrence, scheduleBeforeMillis, reminderIndex)
            },
            delayMillis,
            TimeUnit.MILLISECONDS,
        )
        scheduledTasks[key] = future
    }

    private fun scheduleNextOccurrenceIfRecurring(
        event: CalendarEvent,
        scheduleBeforeMillis: Long,
        reminderIndex: Int,
    ) {
        if (event.repeatFrequency == RepeatFrequency.NONE) return
        val triggerAt = event.eventTimeMillis - scheduleBeforeMillis
        val threshold = maxOf(calendar.millisNow, triggerAt) + 1L
        val next = event.nextOccurrenceForReminder(threshold, scheduleBeforeMillis, calendar) ?: return
        val delayMillis = next.eventTimeMillis - scheduleBeforeMillis - calendar.millisNow
        if (delayMillis <= 0L) return
        val key = taskKey(next.eventId, reminderIndex)
        scheduledTasks.remove(key)?.cancel(false)
        val future = scheduler.schedule(
            {
                scheduledTasks.remove(key)
                showNotification(next)
                scheduleNextOccurrenceIfRecurring(next, scheduleBeforeMillis, reminderIndex)
            },
            delayMillis,
            TimeUnit.MILLISECONDS,
        )
        scheduledTasks[key] = future
    }

    override fun cancelEvent(eventId: Int) {
        if (eventId <= 0) return
        for (index in 0 until MAX_REMINDERS_PER_EVENT) {
            scheduledTasks.remove(taskKey(eventId, index))?.cancel(false)
        }
        scheduledTasks.remove(legacyTaskKey(eventId))?.cancel(false)
    }

    override fun rescheduleEvent(
        event: CalendarEvent,
        scheduleBeforeMillis: Long,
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
        return SystemTray.isSupported()
    }

    private fun taskKey(eventId: Int, reminderIndex: Int): Long =
        1_000_000_000L + eventId.toLong() * 16L + reminderIndex

    private fun legacyTaskKey(eventId: Int): Long = eventId.toLong()

    private fun showNotification(event: CalendarEvent) {
        ensureTrayIcon()
        val icon = trayIcon ?: return
        val text = event.description.ifBlank { "Upcoming event" }
        SwingUtilities.invokeLater {
            icon.displayMessage(
                event.title.ifBlank { "Calendar Reminder" },
                text,
                TrayIcon.MessageType.INFO,
            )
        }
    }

    private fun ensureTrayIcon() {
        if (trayIcon != null || !SystemTray.isSupported()) return
        synchronized(this) {
            if (trayIcon != null) return
            try {
                Toolkit.getDefaultToolkit()
                val icon = TrayIcon(createTrayImage(), "Calendar Reminder").apply {
                    isImageAutoSize = true
                    toolTip = "Calendar Reminder"
                }
                SystemTray.getSystemTray().add(icon)
                trayIcon = icon
            } catch (_: Exception) {
                trayIcon = null
            }
        }
    }

    private fun createTrayImage(): Image {
        val size = 16
        val image = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
        val g = image.createGraphics()
        try {
            g.color = Color(33, 150, 243)
            g.fillRoundRect(0, 0, size - 1, size - 1, 4, 4)
            g.color = Color.WHITE
            g.fillRect(3, 5, size - 6, size - 8)
            g.color = Color(33, 150, 243)
            g.fillRect(3, 5, size - 6, 3)
        } finally {
            g.dispose()
        }
        return image
    }

    private fun shutdown() {
        scheduledTasks.values.forEach { it.cancel(false) }
        scheduledTasks.clear()
        scheduler.shutdownNow()
        val icon = trayIcon ?: return
        trayIcon = null
        try {
            if (SystemTray.isSupported()) {
                SystemTray.getSystemTray().remove(icon)
            }
        } catch (_: Exception) {
            // Best-effort cleanup during JVM shutdown.
        }
    }
}
