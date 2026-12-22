package com.solo4.calendarreminder.calendar.presentation.settings.content

import com.solo4.calendarreminder.calendar.data.repository.settings.SettingsRepository
import com.solo4.calendarreminder.calendar.data.repository.settings.ThemeMode
import com.solo4.calendarreminder.calendar.data.repository.settings.WeekStart
import com.solo4.core.calendar.model.Millis
import com.solo4.core.mvi.decompose.ViewModel
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    val settings = settingsRepository.settings

    init {
        viewModelScope.launch {
            settingsRepository.load()
        }
    }

    fun onThemeModeSelected(mode: ThemeMode) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(mode)
        }
    }

    fun onWeekStartSelected(weekStart: WeekStart) {
        viewModelScope.launch {
            settingsRepository.setWeekStart(weekStart)
        }
    }

    fun onDefaultReminderSelected(reminder: Millis) {
        viewModelScope.launch {
            settingsRepository.setDefaultReminder(reminder)
        }
    }
}
