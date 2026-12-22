package com.solo4.calendarreminder.calendar.presentation.settings.content

import com.solo4.calendarreminder.calendar.data.repository.backup.BackupRepository
import com.solo4.calendarreminder.calendar.data.repository.settings.SettingsRepository
import com.solo4.calendarreminder.calendar.data.repository.settings.ThemeMode
import com.solo4.calendarreminder.calendar.data.repository.settings.WeekStart
import com.solo4.calendarreminder.calendar.utils.AppLanguage
import com.solo4.calendarreminder.calendar.utils.BackupFileHandlerProvider
import com.solo4.calendarreminder.calendar.utils.isAutostartEnabled
import com.solo4.calendarreminder.calendar.utils.isAutostartSupported
import com.solo4.calendarreminder.calendar.utils.refreshHomeWidgets
import com.solo4.calendarreminder.calendar.utils.setAutostartEnabled
import com.solo4.calendarreminder.data.database.dao.EventsDao
import com.solo4.calendarreminder.data.database.dao.NotesDao
import com.solo4.core.calendar.model.Millis
import com.solo4.core.mvi.decompose.ViewModel
import com.solo4.core.permissions.ExactAlarm
import com.solo4.core.permissions.Notifications
import com.solo4.core.permissions.PermissionHandlerProvider
import com.solo4.domain.eventmanager.EventsNotificationManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PermissionStatus(
    val notificationsGranted: Boolean = true,
    val exactAlarmGranted: Boolean = true,
)

enum class SettingsMessage {
    Exported,
    ExportFailed,
    Imported,
    ImportFailed,
}

data class SettingsMessageEvent(
    val id: Int,
    val type: SettingsMessage,
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val eventsDao: EventsDao,
    private val notesDao: NotesDao,
    private val eventsNotificationManager: EventsNotificationManager,
    private val backupRepository: BackupRepository,
) : ViewModel() {

    val settings = settingsRepository.settings

    private val _permissionStatus = MutableStateFlow(PermissionStatus())
    val permissionStatus = _permissionStatus.asStateFlow()

    private val _dataClearedToken = MutableStateFlow(0)
    val dataClearedToken = _dataClearedToken.asStateFlow()

    private val _messageEvent = MutableStateFlow<SettingsMessageEvent?>(null)
    val messageEvent = _messageEvent.asStateFlow()

    private val _autostartSupported = MutableStateFlow(isAutostartSupported())
    val autostartSupported = _autostartSupported.asStateFlow()

    private val _autostartEnabled = MutableStateFlow(false)
    val autostartEnabled = _autostartEnabled.asStateFlow()

    private var messageIdCounter = 0

    init {
        viewModelScope.launch {
            settingsRepository.load()
        }
        refreshPermissions()
        refreshAutostart()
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

    fun onLanguageSelected(language: AppLanguage) {
        viewModelScope.launch {
            settingsRepository.setLanguage(language)
        }
    }

    fun refreshAutostart() {
        val supported = isAutostartSupported()
        _autostartSupported.value = supported
        if (!supported) {
            _autostartEnabled.value = false
            return
        }
        viewModelScope.launch {
            _autostartEnabled.value = withContext(Dispatchers.Default) { isAutostartEnabled() }
        }
    }

    fun onAutostartChanged(enabled: Boolean) {
        viewModelScope.launch {
            val changed = withContext(Dispatchers.Default) { setAutostartEnabled(enabled) }
            _autostartEnabled.value = withContext(Dispatchers.Default) { isAutostartEnabled() }
            if (!changed && enabled) {
                _autostartEnabled.value = false
            }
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
            refreshHomeWidgets()
            _dataClearedToken.update { it + 1 }
        }
    }

    fun exportData() {
        viewModelScope.launch {
            val handler = BackupFileHandlerProvider.handler
            if (handler == null) {
                showMessage(SettingsMessage.ExportFailed)
                return@launch
            }
            val content = runCatching { backupRepository.exportJson() }.getOrNull()
            if (content == null) {
                showMessage(SettingsMessage.ExportFailed)
                return@launch
            }
            val exported = runCatching {
                handler.exportJson(BACKUP_FILE_NAME, content)
            }.getOrDefault(false)
            showMessage(
                if (exported) SettingsMessage.Exported else SettingsMessage.ExportFailed
            )
        }
    }

    fun importData() {
        viewModelScope.launch {
            val handler = BackupFileHandlerProvider.handler
            if (handler == null) {
                showMessage(SettingsMessage.ImportFailed)
                return@launch
            }
            val raw = runCatching { handler.importJson() }.getOrNull()
            if (raw == null) return@launch
            val imported = runCatching { backupRepository.importJson(raw) }.getOrDefault(false)
            if (imported) refreshHomeWidgets()
            showMessage(
                if (imported) SettingsMessage.Imported else SettingsMessage.ImportFailed
            )
        }
    }

    fun onMessageShown(id: Int) {
        _messageEvent.update { current ->
            if (current?.id == id) null else current
        }
    }

    private fun showMessage(type: SettingsMessage) {
        messageIdCounter += 1
        _messageEvent.value = SettingsMessageEvent(id = messageIdCounter, type = type)
    }

    private companion object {
        const val BACKUP_FILE_NAME = "calendar_reminder_backup.json"
    }
}
