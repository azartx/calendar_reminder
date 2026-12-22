package com.solo4.calendarreminder.calendar.utils

import androidx.compose.material3.CalendarLocale
import platform.Foundation.NSLocale
import platform.Foundation.NSUserDefaults
import platform.Foundation.currentLocale
import platform.Foundation.preferredLanguages

actual fun getDefaultLocale(): CalendarLocale {
    val languageTag = NSLocale.preferredLanguages.firstOrNull() as? String
    return if (languageTag != null) {
        NSLocale(localeIdentifier = languageTag)
    } else {
        NSLocale.currentLocale
    }
}

actual fun applyAppLanguage(language: AppLanguage) {
    val defaults = NSUserDefaults.standardUserDefaults
    when (language) {
        AppLanguage.System -> defaults.removeObjectForKey(APPLE_LANGUAGES_KEY)
        AppLanguage.Russian -> defaults.setObject(listOf("ru"), forKey = APPLE_LANGUAGES_KEY)
        AppLanguage.English -> defaults.setObject(listOf("en"), forKey = APPLE_LANGUAGES_KEY)
    }
}

private const val APPLE_LANGUAGES_KEY = "AppleLanguages"
