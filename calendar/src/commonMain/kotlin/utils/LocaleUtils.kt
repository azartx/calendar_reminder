package com.solo4.calendarreminder.calendar.utils

import androidx.compose.material3.CalendarLocale
import androidx.compose.material3.ExperimentalMaterial3Api

enum class AppLanguage {
    System,
    Russian,
    English,
}

@OptIn(ExperimentalMaterial3Api::class)
expect fun getDefaultLocale(): CalendarLocale

/**
 * Applies the selected in-app language to the platform locale so that Compose Resources,
 * date formatting and platform pickers use it at runtime.
 */
expect fun applyAppLanguage(language: AppLanguage)