package com.solo4.calendarreminder.calendar.utils

import android.content.res.Resources
import android.os.LocaleList
import androidx.compose.material3.CalendarLocale
import java.util.Locale

actual fun getDefaultLocale(): CalendarLocale {
    return Locale.getDefault()
}

actual fun applyAppLanguage(language: AppLanguage) {
    when (language) {
        AppLanguage.System -> {
            val systemLocales = Resources.getSystem().configuration.locales
            if (systemLocales.isEmpty) {
                Locale.setDefault(Locale.getDefault())
            } else {
                Locale.setDefault(systemLocales[0])
                LocaleList.setDefault(systemLocales)
            }
        }

        AppLanguage.Russian -> applyLocale(Locale.forLanguageTag("ru-RU"))

        AppLanguage.English -> applyLocale(Locale.forLanguageTag("en-US"))
    }
}

private fun applyLocale(locale: Locale) {
    Locale.setDefault(locale)
    LocaleList.setDefault(LocaleList(locale))
}
