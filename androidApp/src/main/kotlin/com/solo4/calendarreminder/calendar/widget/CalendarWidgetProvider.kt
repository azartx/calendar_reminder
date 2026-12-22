package com.solo4.calendarreminder.calendar.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.solo4.calendarreminder.R
import com.solo4.calendarreminder.calendar.MainActivity
import com.solo4.calendarreminder.calendar.utils.WIDGET_REFRESH_ACTION
import com.solo4.domain.eventmanager.NotificationExtras
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CalendarWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refreshAsync(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == WIDGET_REFRESH_ACTION) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, CalendarWidgetProvider::class.java)
            )
            if (ids.isNotEmpty()) {
                refreshAsync(context, manager, ids)
            }
        }
    }

    private fun refreshAsync(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val appContext = context.applicationContext
                val next = runCatching { loadNextWidgetEvent() }.getOrNull()
                appWidgetIds.forEach { widgetId ->
                    updateWidget(appContext, appWidgetManager, widgetId, next)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun updateWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        widgetId: Int,
        next: WidgetEventData?,
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_calendar_reminder)
        if (next == null) {
            views.setTextViewText(R.id.widget_event_title, context.getString(R.string.widget_empty))
            views.setTextViewText(R.id.widget_event_time, "")
            views.setOnClickPendingIntent(
                R.id.widget_event_container,
                openAppPendingIntent(context, requestCode = 2000, eventId = null),
            )
        } else {
            views.setTextViewText(
                R.id.widget_event_title,
                next.title.ifBlank { context.getString(R.string.app_name) },
            )
            views.setTextViewText(R.id.widget_event_time, next.timeText)
            views.setOnClickPendingIntent(
                R.id.widget_event_container,
                openAppPendingIntent(context, requestCode = 2000 + next.eventId, eventId = next.eventId),
            )
        }
        views.setOnClickPendingIntent(
            R.id.widget_new_event,
            shortcutPendingIntent(context, MainActivity.ACTION_NEW_EVENT, requestCode = 1001),
        )
        views.setOnClickPendingIntent(
            R.id.widget_new_note,
            shortcutPendingIntent(context, MainActivity.ACTION_NEW_NOTE, requestCode = 1002),
        )
        appWidgetManager.updateAppWidget(widgetId, views)
    }

    private fun shortcutPendingIntent(
        context: Context,
        action: String,
        requestCode: Int,
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            this.action = action
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun openAppPendingIntent(
        context: Context,
        requestCode: Int,
        eventId: Int?,
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (eventId != null && eventId > 0) {
                putExtra(NotificationExtras.EXTRA_EVENT_ID, eventId)
            }
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
