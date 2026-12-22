package com.solo4.calendarreminder.calendar.data.repository.backup

import com.solo4.calendarreminder.calendar.data.model.NotesHistory
import com.solo4.calendarreminder.calendar.data.repository.settings.SettingsRepository
import com.solo4.calendarreminder.calendar.data.repository.settings.ThemeMode
import com.solo4.calendarreminder.calendar.data.repository.settings.WeekStart
import com.solo4.calendarreminder.calendar.utils.AppLanguage
import com.solo4.calendarreminder.calendar.domain.RestoreRemindersUseCase
import com.solo4.calendarreminder.calendar.utils.encodeTags
import com.solo4.calendarreminder.calendar.utils.parseTags
import com.solo4.calendarreminder.data.database.dao.EventsDao
import com.solo4.calendarreminder.data.database.dao.NotesDao
import com.solo4.calendarreminder.data.database.entity.NotesDraftEntity
import com.solo4.calendarreminder.data.database.entity.NotesHistoryEntity
import com.solo4.calendarreminder.data.mapper.CalendarEventMapper
import com.solo4.core.calendar.model.CalendarEvent
import com.solo4.core.calendar.model.ItemColor
import com.solo4.core.calendar.model.Millis
import com.solo4.domain.eventmanager.EventsNotificationManager
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val BACKUP_VERSION = 1

@Serializable
private data class BackupPayload(
    val version: Int = BACKUP_VERSION,
    val events: List<CalendarEvent> = emptyList(),
    val notesHistory: List<NotesHistory> = emptyList(),
    val draft: String = "",
    val settings: BackupSettings? = null,
)

@Serializable
private data class BackupSettings(
    val themeMode: String = ThemeMode.System.name,
    val weekStart: String = WeekStart.Monday.name,
    val defaultReminderMillis: Long = Millis.MINUTES_15.millis,
    val language: String = AppLanguage.System.name,
)

class BackupRepository(
    private val eventsDao: EventsDao,
    private val notesDao: NotesDao,
    private val mapper: CalendarEventMapper,
    private val settingsRepository: SettingsRepository,
    private val restoreRemindersUseCase: RestoreRemindersUseCase,
    private val eventsNotificationManager: EventsNotificationManager,
) {

    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    suspend fun exportJson(): String {
        val events = eventsDao.getAllEvents().map(mapper::mapToCalendarEvent)
        val notesHistory = notesDao.getAllHistory().map { entity ->
            NotesHistory(
                id = entity.id,
                title = entity.title,
                text = entity.text,
                createdAtMillis = entity.createdAtMillis,
                isCompleted = entity.isCompleted,
                dayId = entity.dayId,
                isFavourite = entity.isFavourite,
                tags = parseTags(entity.tags),
                color = ItemColor.entries.firstOrNull { it.name == entity.color } ?: ItemColor.DEFAULT,
            )
        }
        val draft = notesDao.getDraftText().orEmpty()
        val settings = settingsRepository.settings.value
        val payload = BackupPayload(
            version = BACKUP_VERSION,
            events = events,
            notesHistory = notesHistory,
            draft = draft,
            settings = BackupSettings(
                themeMode = settings.themeMode.name,
                weekStart = settings.weekStart.name,
                defaultReminderMillis = settings.defaultReminder.millis,
                language = settings.language.name,
            ),
        )
        return json.encodeToString(BackupPayload.serializer(), payload)
    }

    suspend fun importJson(rawJson: String): Boolean {
        val payload = runCatching {
            json.decodeFromString(BackupPayload.serializer(), rawJson)
        }.getOrNull() ?: return false
        if (payload.version > BACKUP_VERSION) return false

        eventsDao.getAllEvents().forEach { event ->
            eventsNotificationManager.cancelEvent(event.id)
        }
        eventsDao.clearEvents()
        eventsDao.clearDays()
        notesDao.clearHistory()
        notesDao.clearDraft()

        payload.events.forEach { event ->
            eventsDao.setDayEvent(mapper.mapToDayEventRelation(event))
        }
        payload.notesHistory.forEach { note ->
            notesDao.insertHistoryWithId(
                NotesHistoryEntity(
                    id = note.id,
                    title = note.title,
                    text = note.text,
                    createdAtMillis = note.createdAtMillis,
                    isCompleted = note.isCompleted,
                    dayId = note.dayId,
                    isFavourite = note.isFavourite,
                    tags = encodeTags(note.tags),
                    color = note.color.name,
                )
            )
        }
        if (payload.draft.isNotEmpty()) {
            notesDao.upsertDraft(NotesDraftEntity(text = payload.draft))
        }
        payload.settings?.let { settings ->
            ThemeMode.entries.firstOrNull { it.name == settings.themeMode }
                ?.let { settingsRepository.setThemeMode(it) }
            WeekStart.entries.firstOrNull { it.name == settings.weekStart }
                ?.let { settingsRepository.setWeekStart(it) }
            Millis.entries.firstOrNull { it != Millis.NONE && it.millis == settings.defaultReminderMillis }
                ?.let { settingsRepository.setDefaultReminder(it) }
            AppLanguage.entries.firstOrNull { it.name == settings.language }
                ?.let { settingsRepository.setLanguage(it) }
        }
        restoreRemindersUseCase.invoke()
        return true
    }
}
