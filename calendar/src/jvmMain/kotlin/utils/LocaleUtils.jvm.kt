package com.solo4.calendarreminder.calendar.utils

import androidx.compose.material3.CalendarLocale
import java.util.Locale

private var initialSystemLocale: Locale? = null

actual fun getDefaultLocale(): CalendarLocale {
    return Locale.getDefault()
}

actual fun applyAppLanguage(language: AppLanguage) {
    val systemLocale = initialSystemLocale ?: Locale.getDefault().also { initialSystemLocale = it }
    val locale = when (language) {
        AppLanguage.System -> systemLocale
        AppLanguage.Russian -> Locale.forLanguageTag("ru-RU")
        AppLanguage.English -> Locale.forLanguageTag("en-US")
    }
    Locale.setDefault(locale)
}
