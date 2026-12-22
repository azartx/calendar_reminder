package com.solo4.calendarreminder.calendar.utils

import androidx.compose.material3.CalendarLocale
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale

actual fun getDefaultLocale(): CalendarLocale {
    return NSLocale.currentLocale
}
