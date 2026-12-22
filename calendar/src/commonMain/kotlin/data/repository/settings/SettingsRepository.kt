package com.solo4.calendarreminder.calendar.data.repository.settings

import com.solo4.calendarreminder.calendar.utils.AppLanguage
import com.solo4.calendarreminder.calendar.utils.applyAppLanguage
import com.solo4.calendarreminder.data.database.dao.SettingsDao
import com.solo4.calendarreminder.data.database.entity.SettingEntity
import com.solo4.core.calendar.model.Millis
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class ThemeMode {
    System,
    Light,
    Dark,
}

enum class WeekStart {
    Monday,
    Sunday,
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.System,
    val weekStart: WeekStart = WeekStart.Monday,
    val defaultReminder: Millis = Millis.MINUTES_15,
    val language: AppLanguage = AppLanguage.System,
)

class SettingsRepository(
    private val settingsDao: SettingsDao,
) {

    private val _settings = MutableStateFlow(AppSettings())
    val settings = _settings.asStateFlow()

    private var isLoaded = false

    suspend fun load() {
        if (isLoaded) return
        val themeMode = settingsDao.getValue(KEY_THEME_MODE)
            ?.let { stored -> ThemeMode.entries.firstOrNull { it.name == stored } }
            ?: ThemeMode.System
        val weekStart = settingsDao.getValue(KEY_WEEK_START)
            ?.let { stored -> WeekStart.entries.firstOrNull { it.name == stored } }
            ?: WeekStart.Monday
        val defaultReminder = settingsDao.getValue(KEY_DEFAULT_REMINDER)
            ?.toLongOrNull()
            ?.let { storedMillis ->
                Millis.entries.firstOrNull { it != Millis.NONE && it.millis == storedMillis }
            }
            ?: Millis.MINUTES_15
        val language = settingsDao.getValue(KEY_LANGUAGE)
            ?.let { stored -> AppLanguage.entries.firstOrNull { it.name == stored } }
            ?: AppLanguage.System
        applyAppLanguage(language)
        _settings.value = AppSettings(
            themeMode = themeMode,
            weekStart = weekStart,
            defaultReminder = defaultReminder,
            language = language,
        )
        isLoaded = true
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        settingsDao.setValue(SettingEntity(KEY_THEME_MODE, mode.name))
        _settings.update { it.copy(themeMode = mode) }
    }

    suspend fun setWeekStart(weekStart: WeekStart) {
        settingsDao.setValue(SettingEntity(KEY_WEEK_START, weekStart.name))
        _settings.update { it.copy(weekStart = weekStart) }
    }

    suspend fun setDefaultReminder(reminder: Millis) {
        if (reminder == Millis.NONE) return
        settingsDao.setValue(SettingEntity(KEY_DEFAULT_REMINDER, reminder.millis.toString()))
        _settings.update { it.copy(defaultReminder = reminder) }
    }

    suspend fun setLanguage(language: AppLanguage) {
        settingsDao.setValue(SettingEntity(KEY_LANGUAGE, language.name))
        applyAppLanguage(language)
        _settings.update { it.copy(language = language) }
    }

    private companion object {
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_WEEK_START = "week_start"
        const val KEY_DEFAULT_REMINDER = "default_reminder_millis"
        const val KEY_LANGUAGE = "language"
    }
}
