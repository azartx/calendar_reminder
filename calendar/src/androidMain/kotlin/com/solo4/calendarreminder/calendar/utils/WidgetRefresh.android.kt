package com.solo4.calendarreminder.calendar.utils

import android.content.Intent
import com.solo4.calendarreminder.calendar.AndroidAppContext

const val WIDGET_REFRESH_ACTION = "com.solo4.calendarreminder.ACTION_REFRESH_WIDGET"

actual fun refreshHomeWidgets() {
    runCatching {
        val context = AndroidAppContext.application
        context.sendBroadcast(
            Intent(WIDGET_REFRESH_ACTION).setPackage(context.packageName)
        )
    }
}
