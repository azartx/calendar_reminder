package com.solo4.domain.eventmanager

object NotificationExtras {
    const val EXTRA_EVENT_ID = "com.solo4.domain.eventmanager.EXTRA_EVENT_ID"
}

private const val REMINDER_REQUEST_CODE_BASE = 10_000_000
private const val SNOOZE_ACTION_REQUEST_CODE_BASE = 20_000_000
private const val SNOOZE_TRIGGER_REQUEST_CODE_BASE = 30_000_000
private const val REQUEST_CODE_EVENT_STRIDE = 16

internal fun reminderRequestCode(eventId: Int, reminderIndex: Int): Int =
    REMINDER_REQUEST_CODE_BASE + eventId * REQUEST_CODE_EVENT_STRIDE + reminderIndex

internal fun snoozeActionRequestCode(eventId: Int, reminderIndex: Int): Int =
    SNOOZE_ACTION_REQUEST_CODE_BASE + eventId * REQUEST_CODE_EVENT_STRIDE + reminderIndex

internal fun snoozeTriggerRequestCode(eventId: Int, reminderIndex: Int): Int =
    SNOOZE_TRIGGER_REQUEST_CODE_BASE + eventId * REQUEST_CODE_EVENT_STRIDE + reminderIndex

internal fun notificationId(eventId: Int, reminderIndex: Int): Int =
    eventId * REQUEST_CODE_EVENT_STRIDE + reminderIndex
