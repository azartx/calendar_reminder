package com.solo4.calendarreminder.calendar.presentation.settings.content

import com.solo4.calendarreminder.calendar.data.repository.settings.SettingsRepository
import com.solo4.calendarreminder.calendar.data.repository.settings.ThemeMode
import com.solo4.calendarreminder.calendar.data.repository.settings.WeekStart
import com.solo4.calendarreminder.data.database.dao.EventsDao
import com.solo4.calendarreminder.data.database.dao.NotesDao
import com.solo4.core.calendar.model.Millis
import com.solo4.core.mvi.decompose.ViewModel
import com.solo4.core.permissions.ExactAlarm
import com.solo4.core.permissions.Notifications
import com.solo4.core.permissions.PermissionHandlerProvider
import com.solo4.domain.eventmanager.EventsNotificationManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PermissionStatus(
    val notificationsGranted: Boolean = true,
    val exactAlarmGranted: Boolean = true,
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val eventsDao: EventsDao,
    private val notesDao: NotesDao,
    private val eventsNotificationManager: EventsNotificationManager,
) : ViewModel() {

    val settings = settingsRepository.settings

    private val _permissionStatus = MutableStateFlow(PermissionStatus())
    val permissionStatus = _permissionStatus.asStateFlow()

    private val _dataClearedToken = MutableStateFlow(0)
    val dataClearedToken = _dataClearedToken.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.load()
        }
        refreshPermissions()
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

    fun refreshPermissions() {
        val handler = PermissionHandlerProvider.handler
        _permissionStatus.value = if (handler == null) {
            PermissionStatus(notificationsGranted = true, exactAlarmGranted = true)
        } else {
            PermissionStatus(
                notificationsGranted = handler.hasPermission(Notifications),
                exactAlarmGranted = handler.hasPermission(ExactAlarm),
            )
        }
    }

    fun requestNotificationsPermission() {
        viewModelScope.launch {
            PermissionHandlerProvider.handler?.askPermission(Notifications)
            refreshPermissions()
        }
    }

    fun requestExactAlarmPermission() {
        viewModelScope.launch {
            PermissionHandlerProvider.handler?.askPermission(ExactAlarm)
            refreshPermissions()
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            eventsDao.getAllEvents().forEach { event ->
                eventsNotificationManager.cancelEvent(event.id)
            }
            eventsDao.clearEvents()
            eventsDao.clearDays()
            notesDao.clearHistory()
            notesDao.clearDraft()
            _dataClearedToken.update { it + 1 }
        }
    }
}
