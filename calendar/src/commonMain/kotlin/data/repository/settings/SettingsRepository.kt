package com.solo4.calendarreminder.calendar.data.repository.settings

import com.solo4.calendarreminder.data.database.dao.SettingsDao
import com.solo4.calendarreminder.data.database.entity.SettingEntity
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
        _settings.value = AppSettings(themeMode = themeMode, weekStart = weekStart)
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

    private companion object {
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_WEEK_START = "week_start"
    }
}
