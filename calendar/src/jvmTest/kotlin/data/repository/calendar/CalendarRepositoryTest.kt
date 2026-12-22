package com.solo4.calendarreminder.calendar.data.repository.calendar

import com.solo4.calendarreminder.data.database.entity.EventEntity
import com.solo4.calendarreminder.data.mapper.CalendarEventMapper
import com.solo4.core.calendar.JvmCalendar
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import testutil.InMemoryEventsDao
import java.util.TimeZone
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class CalendarRepositoryTest {

    private lateinit var originalTimeZone: TimeZone
    private lateinit var calendar: JvmCalendar

    @BeforeTest
    fun setUp() {
        originalTimeZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        calendar = JvmCalendar()
    }

    @AfterTest
    fun tearDown() {
        TimeZone.setDefault(originalTimeZone)
    }

    @Test
    fun observeMonthEvents_expandsRecurringEventAndAppliesEndDay() = runBlocking {
        val eventsDao = InMemoryEventsDao()
        val baseDayStart = calendar.millisOf(2026, 12, 21)
        eventsDao.setEvent(
            EventEntity(
                id = 1,
                dayId = 20261221L,
                title = "Daily",
                description = "",
                eventTimeMillis = baseDayStart + 10 * 3_600_000L,
                scheduleBeforeMillis = -1L,
                reminderOffsets = "",
                repeatFrequency = "DAILY",
                repeatEndDayId = 20261223L,
            )
        )
        eventsDao.setEvent(
            EventEntity(
                id = 2,
                dayId = 20261222L,
                title = "Once",
                description = "",
                eventTimeMillis = 0L,
                scheduleBeforeMillis = -1L,
            )
        )
        val repository = CalendarRepository(CalendarEventMapper(), eventsDao, calendar)

        val events = repository.observeMonthEvents(20261220L, 20261225L).first()

        assertEquals(
            listOf(
                "Daily" to 20261221L,
                "Once" to 20261222L,
                "Daily" to 20261222L,
                "Daily" to 20261223L,
            ),
            events.map { it.title to it.dayMillis },
        )
        val recurring = events.filter { it.title == "Daily" }
        assertEquals(3, recurring.size)
        assertEquals(
            baseDayStart + 10 * 3_600_000L,
            recurring.first().eventTimeMillis,
        )
        assertEquals(
            calendar.millisOf(2026, 12, 22) + 10 * 3_600_000L,
            recurring[1].eventTimeMillis,
        )
    }

    @Test
    fun moveEventToDay_preservesTimeOfDayAndMovesEvent() = runBlocking {
        val eventsDao = InMemoryEventsDao()
        val baseDayStart = calendar.millisOf(2026, 12, 21)
        eventsDao.setEvent(
            EventEntity(
                id = 5,
                dayId = 20261221L,
                title = "Move me",
                description = "",
                eventTimeMillis = baseDayStart + 10 * 3_600_000L + 30 * 60_000L,
                scheduleBeforeMillis = -1L,
            )
        )
        val repository = CalendarRepository(CalendarEventMapper(), eventsDao, calendar)
        val event = repository.observeDayEvents(20261221L).first().single()

        repository.moveEventToDay(event, 20261224L)

        val moved = repository.observeDayEvents(20261224L).first().single()
        assertEquals(20261224L, moved.dayMillis)
        assertEquals(
            calendar.millisOf(2026, 12, 24) + 10 * 3_600_000L + 30 * 60_000L,
            moved.eventTimeMillis,
        )
        assertEquals(emptyList(), repository.observeDayEvents(20261221L).first())
    }

    @Test
    fun observeDayEvents_returnsOccurrenceForRecurringDay() = runBlocking {
        val eventsDao = InMemoryEventsDao()
        val baseDayStart = calendar.millisOf(2026, 12, 21)
        eventsDao.setEvent(
            EventEntity(
                id = 1,
                dayId = 20261221L,
                title = "Daily",
                description = "",
                eventTimeMillis = baseDayStart + 8 * 3_600_000L,
                scheduleBeforeMillis = -1L,
                reminderOffsets = "",
                repeatFrequency = "DAILY",
                repeatEndDayId = null,
            )
        )
        val repository = CalendarRepository(CalendarEventMapper(), eventsDao, calendar)

        val dayEvents = repository.observeDayEvents(20261225L).first()

        assertEquals(1, dayEvents.size)
        assertEquals(20261225L, dayEvents.single().dayMillis)
        assertEquals(
            calendar.millisOf(2026, 12, 25) + 8 * 3_600_000L,
            dayEvents.single().eventTimeMillis,
        )
    }
}
