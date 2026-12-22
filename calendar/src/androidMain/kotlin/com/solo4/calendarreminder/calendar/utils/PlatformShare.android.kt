package com.solo4.calendarreminder.calendar.utils

import android.content.Intent
import com.solo4.calendarreminder.calendar.AndroidAppContext

actual fun shareText(text: String) {
    val context = AndroidAppContext.application
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    val chooser = Intent.createChooser(sendIntent, null).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(chooser)
}
