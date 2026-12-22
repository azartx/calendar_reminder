package com.solo4.calendarreminder.calendar.domain

import com.solo4.calendarreminder.data.database.dao.EventsDao
import com.solo4.calendarreminder.data.database.entity.DayEntity
import com.solo4.calendarreminder.data.database.entity.DayEventRelation
import com.solo4.calendarreminder.data.database.entity.EventEntity
import com.solo4.calendarreminder.data.mapper.CalendarEventMapper
import com.solo4.core.calendar.CalendarWrapper
import com.solo4.core.calendar.model.CalendarEvent
import com.solo4.domain.eventmanager.EventsNotificationManager
import com.solo4.domain.eventmanager.ScheduledReminder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals

class RestoreRemindersUseCaseTest {

    @Test
    fun restoresOnlyEnabledFutureReminders() = runBlocking {
        val now = 1_000L
        val events = listOf(
            // Past reminder: eventTime - before = 500 <= now
            eventEntity(id = 1, eventTime = 1_000L, before = 500L),
            // Future reminder
            eventEntity(id = 2, eventTime = 2_000L, before = 500L),
            // No reminder
            eventEntity(id = 3, eventTime = 2_000L, before = -1L),
            // At event time, in future
            eventEntity(id = 4, eventTime = 2_000L, before = 0L),
            // All-day event with "at time" offset should not be scheduled
            eventEntity(id = 5, eventTime = 0L, before = 0L),
        )
        val dao = FakeEventsDao(events)
        val manager = RecordingNotificationManager()
        val calendar = FakeCalendar(now = now)

        RestoreRemindersUseCase(
            eventsDao = dao,
            mapper = CalendarEventMapper(),
            eventsNotificationManager = manager,
            calendar = calendar,
        ).invoke()

        assertEquals(listOf(2, 4), manager.reminders.map { it.event.eventId })
        assertEquals(listOf(500L, 0L), manager.reminders.map { it.scheduleBeforeMillis })
    }

    @Test
    fun restoresMultipleFutureRemindersWithStableIndices() = runBlocking {
        val now = 1_000L
        val events = listOf(
            EventEntity(
                id = 10,
                dayId = 20261221L,
                title = "Multiple",
                description = "",
                eventTimeMillis = 2_000_000L,
                scheduleBeforeMillis = 0L,
                reminderOffsets = "0,900000,1500000",
            ),
            // The 0 offset is still in the future, the 5h offset is in the past.
            EventEntity(
                id = 11,
                dayId = 20261221L,
                title = "Partial",
                description = "",
                eventTimeMillis = 1_000_000L,
                scheduleBeforeMillis = 0L,
                reminderOffsets = "0,18000000",
            ),
        )
        val manager = RecordingNotificationManager()

        RestoreRemindersUseCase(
            eventsDao = FakeEventsDao(events),
            mapper = CalendarEventMapper(),
            eventsNotificationManager = manager,
            calendar = FakeCalendar(now = now),
        ).invoke()

        assertEquals(listOf(10, 10, 10, 11), manager.reminders.map { it.event.eventId })
        assertEquals(listOf(0L, 900_000L, 1_500_000L, 0L), manager.reminders.map { it.scheduleBeforeMillis })
        assertEquals(listOf(0, 1, 2, 0), manager.reminders.map { it.reminderIndex })
    }

    @Test
    fun restoresNextOccurrenceForRecurringEvent() = runBlocking {
        val now = LocalDateTime.of(2026, 12, 21, 9, 50)
            .toInstant(ZoneOffset.UTC)
            .toEpochMilli()
        val calendar = FixedUtcCalendar(now)
        val eventTime = LocalDateTime.of(2026, 12, 21, 10, 0)
            .toInstant(ZoneOffset.UTC)
            .toEpochMilli()
        val events = listOf(
            EventEntity(
                id = 20,
                dayId = 20261221L,
                title = "Daily",
                description = "",
                eventTimeMillis = eventTime,
                scheduleBeforeMillis = 0L,
                reminderOffsets = "0,900000",
                repeatFrequency = "DAILY",
                repeatEndDayId = 20261223L,
            )
        )
        val manager = RecordingNotificationManager()

        RestoreRemindersUseCase(
            eventsDao = FakeEventsDao(events),
            mapper = CalendarEventMapper(),
            eventsNotificationManager = manager,
            calendar = calendar,
        ).invoke()

        assertEquals(2, manager.reminders.size)
        assertEquals(listOf(0, 1), manager.reminders.map { it.reminderIndex })
        assertEquals(listOf(0L, 900_000L), manager.reminders.map { it.scheduleBeforeMillis })
        assertEquals(listOf(20261221L, 20261222L), manager.reminders.map { it.event.dayMillis })
        assertEquals(
            listOf(
                LocalDateTime.of(2026, 12, 21, 10, 0).toInstant(ZoneOffset.UTC).toEpochMilli(),
                LocalDateTime.of(2026, 12, 22, 10, 0).toInstant(ZoneOffset.UTC).toEpochMilli(),
            ),
            manager.reminders.map { it.event.eventTimeMillis },
        )
    }

    private fun eventEntity(id: Int, eventTime: Long, before: Long) = EventEntity(
        id = id,
        dayId = 20261221L,
        title = "Event $id",
        description = "",
        eventTimeMillis = eventTime,
        scheduleBeforeMillis = before,
    )

    private class FakeEventsDao(
        private val events: List<EventEntity>,
    ) : EventsDao {
        override suspend fun getDayById(dayId: Long): DayEventRelation? = null
        override suspend fun getDayEventsById(id: Long): List<DayEventRelation> = emptyList()
        override suspend fun getAll(): List<DayEntity> = emptyList()
        override suspend fun getAllEvents(): List<EventEntity> = events
        override suspend fun getEventById(eventId: Int): EventEntity? = events.firstOrNull { it.id == eventId }
        override suspend fun searchEvents(query: String, limit: Int): List<EventEntity> = emptyList()
        override suspend fun isDayExists(dayId: Long): Boolean = false
        override suspend fun hasEvents(dayId: Long): Boolean = false
        override suspend fun getDayIdsWithEvents(startDayId: Long, endDayId: Long): List<Long> = emptyList()
        override suspend fun getEventsBetweenDays(startDayId: Long, endDayId: Long): List<EventEntity> = emptyList()
        override fun observeEventsBetweenDays(startDayId: Long, endDayId: Long): Flow<List<EventEntity>> = emptyFlow()
        override fun observeDayEvents(dayId: Long): Flow<List<EventEntity>> = emptyFlow()
        override suspend fun setDay(dayEntity: DayEntity) = Unit
        override suspend fun setEvent(eventEntity: EventEntity): Long = eventEntity.id.toLong()
        override suspend fun setEvents(eventEntity: List<EventEntity>) = Unit
        override suspend fun setEventFavourite(eventId: Int, isFavourite: Boolean) = Unit
        override suspend fun removeEventById(eventId: Int) = Unit
        override suspend fun clearEvents() = Unit
        override suspend fun clearDays() = Unit
        override suspend fun setDayEvent(dayEvent: DayEventRelation) = Unit
        override suspend fun setDayEvent(eventEntity: EventEntity): Long = eventEntity.id.toLong()
    }

    private class RecordingNotificationManager : EventsNotificationManager {
        val reminders = mutableListOf<ScheduledReminder>()
        override fun scheduleEvent(event: CalendarEvent, scheduleBeforeMillis: Long) = Unit
        override fun cancelEvent(eventId: Int) = Unit
        override fun rescheduleEvent(event: CalendarEvent, scheduleBeforeMillis: Long) = Unit
        override fun restoreScheduledEvents(reminders: List<ScheduledReminder>) {
            this.reminders += reminders
        }
        override fun canScheduleEvent(): Boolean = true
    }

    private class FixedUtcCalendar(override val millisNow: Long) : CalendarWrapper {
        override val timeZoneOffset: Int = 0

        override fun timeZoneOffsetAt(millis: Long): Int = 0

        override fun yearOf(dateMillis: Long): Int =
            Instant.ofEpochMilli(dateMillis).atZone(ZoneOffset.UTC).year

        override fun monthOf(dateMillis: Long): Int =
            Instant.ofEpochMilli(dateMillis).atZone(ZoneOffset.UTC).monthValue

        override fun dayOfMonthOf(dateMillis: Long): Int =
            Instant.ofEpochMilli(dateMillis).atZone(ZoneOffset.UTC).dayOfMonth

        override fun millisOf(year: Int, month: Int, day: Int): Long =
            LocalDateTime.of(year, month, day, 0, 0).toInstant(ZoneOffset.UTC).toEpochMilli()

        override fun toDatePickerMillis(localDayStartMillis: Long): Long = localDayStartMillis

        override fun fromDatePickerMillis(datePickerUtcMillis: Long): Long = datePickerUtcMillis

        override fun getDisplayMonthName(month: Int): String = ""
    }

    private class FakeCalendar(private val now: Long) : CalendarWrapper {
        override val timeZoneOffset: Int = 0
        override val millisNow: Long = now
        override fun timeZoneOffsetAt(millis: Long): Int = 0
        override fun yearOf(dateMillis: Long): Int = 2026
        override fun monthOf(dateMillis: Long): Int = 12
        override fun dayOfMonthOf(dateMillis: Long): Int = 21
        override fun millisOf(year: Int, month: Int, day: Int): Long = 0
        override fun toDatePickerMillis(localDayStartMillis: Long): Long = localDayStartMillis
        override fun fromDatePickerMillis(datePickerUtcMillis: Long): Long = datePickerUtcMillis
        override fun getDisplayMonthName(month: Int): String = "December"
    }
}
