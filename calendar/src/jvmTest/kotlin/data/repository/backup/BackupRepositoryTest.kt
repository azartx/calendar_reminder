package com.solo4.calendarreminder.calendar.data.repository.backup

import com.solo4.calendarreminder.calendar.data.repository.settings.AppSettings
import com.solo4.calendarreminder.calendar.data.repository.settings.SettingsRepository
import com.solo4.calendarreminder.calendar.data.repository.settings.ThemeMode
import com.solo4.calendarreminder.calendar.data.repository.settings.WeekStart
import com.solo4.calendarreminder.calendar.domain.RestoreRemindersUseCase
import com.solo4.calendarreminder.calendar.utils.AppLanguage
import com.solo4.calendarreminder.data.database.dao.EventsDao
import com.solo4.calendarreminder.data.database.entity.NotesDraftEntity
import com.solo4.calendarreminder.data.database.entity.NotesHistoryEntity
import com.solo4.calendarreminder.data.mapper.CalendarEventMapper
import com.solo4.core.calendar.CalendarWrapper
import com.solo4.core.calendar.model.CalendarEvent
import com.solo4.core.calendar.model.ItemColor
import com.solo4.core.calendar.model.Millis
import com.solo4.core.calendar.model.RepeatFrequency
import com.solo4.domain.eventmanager.EventsNotificationManager
import com.solo4.domain.eventmanager.ScheduledReminder
import kotlinx.coroutines.runBlocking
import testutil.InMemoryEventsDao
import testutil.InMemoryNotesDao
import testutil.InMemorySettingsDao
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BackupRepositoryTest {

    private lateinit var originalLocale: Locale

    @BeforeTest
    fun setUp() {
        originalLocale = Locale.getDefault()
    }

    @AfterTest
    fun tearDown() {
        Locale.setDefault(originalLocale)
    }

    @Test
    fun exportImportRoundTripRestoresDataSettingsLanguageAndReminders() = runBlocking {
        val fixture = TestFixture()
        fixture.settingsRepository.setThemeMode(ThemeMode.Dark)
        fixture.settingsRepository.setWeekStart(WeekStart.Sunday)
        fixture.settingsRepository.setDefaultReminder(Millis.MINUTES_5)
        fixture.settingsRepository.setLanguage(AppLanguage.English)

        val futureEvent = CalendarEvent(
            dayMillis = 20261222L,
            title = "Future event",
            description = "Description",
            eventTimeMillis = 10_000L,
            scheduleBeforeMillis = 0L,
            reminderOffsetsMillis = listOf(0L, 5_000L),
            repeatFrequency = RepeatFrequency.WEEKLY,
            repeatEndDayId = 20270131L,
            isFavourite = true,
            tags = listOf("work", "important"),
            color = ItemColor.BLUE,
        )
        val pastEvent = CalendarEvent(
            dayMillis = 20261221L,
            title = "Past event",
            description = "",
            eventTimeMillis = 500L,
            scheduleBeforeMillis = 0L,
        )
        fixture.eventsDao.setDayEvent(fixture.mapper.mapToDayEventRelation(futureEvent))
        fixture.eventsDao.setDayEvent(fixture.mapper.mapToDayEventRelation(pastEvent))
        fixture.notesDao.insertHistory(
            NotesHistoryEntity(
                title = "Note title",
                text = "Note text",
                createdAtMillis = 500L,
                isCompleted = true,
                dayId = 20261222L,
                isFavourite = true,
                tags = "personal",
                color = "PURPLE",
            )
        )
        fixture.notesDao.upsertDraft(NotesDraftEntity(text = "Draft text"))

        val exported = fixture.backupRepository.exportJson()
        assertTrue(exported.contains("Future event"))
        assertTrue(exported.contains("English"))

        fixture.settingsRepository.setThemeMode(ThemeMode.Light)
        fixture.settingsRepository.setWeekStart(WeekStart.Monday)
        fixture.settingsRepository.setDefaultReminder(Millis.HOURS_24)
        fixture.settingsRepository.setLanguage(AppLanguage.Russian)

        val imported = fixture.backupRepository.importJson(exported)

        assertTrue(imported)
        assertEquals(
            AppSettings(
                themeMode = ThemeMode.Dark,
                weekStart = WeekStart.Sunday,
                defaultReminder = Millis.MINUTES_5,
                language = AppLanguage.English,
            ),
            fixture.settingsRepository.settings.value,
        )
        assertEquals("en", Locale.getDefault().language)

        val restoredEvents = fixture.eventsDao.getAllEvents()
        assertEquals(2, restoredEvents.size)
        assertEquals(
            setOf("Future event", "Past event"),
            restoredEvents.map { it.title }.toSet(),
        )
        val restoredFuture = restoredEvents.first { it.title == "Future event" }
        assertEquals(10_000L, restoredFuture.eventTimeMillis)
        val restoredFutureModel = fixture.mapper.mapToCalendarEvent(restoredFuture)
        assertEquals(listOf(0L, 5_000L), restoredFutureModel.reminderOffsets)
        assertEquals(listOf(0L, 5_000L), restoredFutureModel.reminderOffsetsMillis)
        assertEquals(RepeatFrequency.WEEKLY, restoredFutureModel.repeatFrequency)
        assertEquals(20270131L, restoredFutureModel.repeatEndDayId)
        assertTrue(restoredFutureModel.isFavourite)
        assertTrue(restoredFuture.isFavourite)
        assertEquals(listOf("work", "important"), restoredFutureModel.tags)
        assertEquals(ItemColor.BLUE, restoredFutureModel.color)

        val restoredNotes = fixture.notesDao.getAllHistory()
        assertEquals(1, restoredNotes.size)
        assertEquals("Note title", restoredNotes.single().title)
        assertEquals("Note text", restoredNotes.single().text)
        assertTrue(restoredNotes.single().isCompleted)
        assertTrue(restoredNotes.single().isFavourite)
        assertEquals("personal", restoredNotes.single().tags)
        assertEquals("PURPLE", restoredNotes.single().color)
        assertEquals(20261222L, restoredNotes.single().dayId)
        assertEquals("Draft text", fixture.notesDao.getDraftText())

        assertEquals(2, fixture.manager.restoredReminders.size)
        assertEquals(
            listOf(0L, 5_000L),
            fixture.manager.restoredReminders.map { it.scheduleBeforeMillis },
        )
        assertEquals(
            listOf(0, 1),
            fixture.manager.restoredReminders.map { it.reminderIndex },
        )
        assertTrue(fixture.manager.restoredReminders.all { it.event.title == "Future event" })
    }

    @Test
    fun importLegacyBackupWithoutReminderListFallsBackToSingleOffset() = runBlocking {
        val fixture = TestFixture()
        val legacyJson = """
            {
              "version": 1,
              "events": [
                {
                  "eventId": 1,
                  "dayMillis": 20261222,
                  "title": "Legacy event",
                  "description": "",
                  "eventTimeMillis": 10000,
                  "scheduleBeforeMillis": 5000
                }
              ],
              "notesHistory": [],
              "draft": "",
              "settings": null
            }
        """.trimIndent()

        val imported = fixture.backupRepository.importJson(legacyJson)

        assertTrue(imported)
        val restored = fixture.eventsDao.getAllEvents().single()
        assertEquals("Legacy event", restored.title)
        val mapped = fixture.mapper.mapToCalendarEvent(restored)
        assertEquals(listOf(5_000L), mapped.reminderOffsets)
        assertEquals(listOf(5_000L), fixture.manager.restoredReminders.map { it.scheduleBeforeMillis })
    }

    @Test
    fun importRejectsMalformedAndFutureVersionBackups() = runBlocking {
        val fixture = TestFixture()

        assertFalse(fixture.backupRepository.importJson("not a json"))
        assertFalse(fixture.backupRepository.importJson("""{"version": 99}"""))
        assertTrue(fixture.eventsDao.getAllEvents().isEmpty())
    }

    private class TestFixture {
        val eventsDao = InMemoryEventsDao()
        val notesDao = InMemoryNotesDao()
        val settingsRepository = SettingsRepository(InMemorySettingsDao())
        val mapper = CalendarEventMapper()
        val manager = RecordingNotificationManager()
        val calendar = FixedCalendar(millisNow = 1_000L)
        val backupRepository = BackupRepository(
            eventsDao = eventsDao,
            notesDao = notesDao,
            mapper = mapper,
            settingsRepository = settingsRepository,
            restoreRemindersUseCase = RestoreRemindersUseCase(
                eventsDao = eventsDao,
                mapper = mapper,
                eventsNotificationManager = manager,
                calendar = calendar,
            ),
            eventsNotificationManager = manager,
        )
    }

    private class RecordingNotificationManager : EventsNotificationManager {
        val restoredReminders = mutableListOf<ScheduledReminder>()

        override fun scheduleEvent(event: CalendarEvent, scheduleBeforeMillis: Long) = Unit

        override fun cancelEvent(eventId: Int) = Unit

        override fun rescheduleEvent(event: CalendarEvent, scheduleBeforeMillis: Long) = Unit

        override fun restoreScheduledEvents(reminders: List<ScheduledReminder>) {
            restoredReminders.clear()
            restoredReminders.addAll(reminders)
        }

        override fun canScheduleEvent(): Boolean = true
    }

    private class FixedCalendar(override val millisNow: Long) : CalendarWrapper {
        override val timeZoneOffset: Int = 0

        override fun timeZoneOffsetAt(millis: Long): Int = 0

        override fun yearOf(dateMillis: Long): Int = 0

        override fun monthOf(dateMillis: Long): Int = 0

        override fun dayOfMonthOf(dateMillis: Long): Int = 0

        override fun millisOf(year: Int, month: Int, day: Int): Long = 0L

        override fun toDatePickerMillis(localDayStartMillis: Long): Long = localDayStartMillis

        override fun fromDatePickerMillis(datePickerUtcMillis: Long): Long = datePickerUtcMillis

        override fun getDisplayMonthName(month: Int): String = ""
    }
}
