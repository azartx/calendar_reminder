package com.solo4.core.calendar

import com.solo4.core.calendar.model.CalendarEvent
import com.solo4.core.calendar.model.RepeatFrequency
import com.solo4.core.calendar.recurrence.RecurrenceCalculator
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.TimeZone
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class RecurrenceCalculatorTest {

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

    private fun event(
        frequency: RepeatFrequency,
        startDayId: Long = 20261221L,
        endDayId: Long? = null,
        timeHour: Int = 10,
    ): CalendarEvent {
        val dayStart = calendar.millisOf(2026, 12, 21)
        return CalendarEvent(
            eventId = 1,
            dayMillis = startDayId,
            title = "Event",
            description = "",
            eventTimeMillis = dayStart + timeHour * 3_600_000L,
            repeatFrequency = frequency,
            repeatEndDayId = endDayId,
        )
    }

    @Test
    fun dailyExpandsWithinRangeEndDayAndKeepsTimeOfDay() {
        val event = event(RepeatFrequency.DAILY, endDayId = 20261223L)

        val occurrences = RecurrenceCalculator.expandOccurrences(
            event,
            startDayId = 20261220L,
            endDayId = 20261225L,
            calendar = calendar,
        )

        assertEquals(listOf(20261221L, 20261222L, 20261223L), occurrences.map { it.dayMillis })
        for (occurrence in occurrences) {
            val expectedTime = calendar.millisOf(2026, 12, occurrence.dayMillis.toString().takeLast(2).toInt()) +
                10 * 3_600_000L
            assertEquals(expectedTime, occurrence.eventTimeMillis)
            assertEquals(1, occurrence.eventId)
        }
    }

    @Test
    fun weeklyKeepsSameWeekday() {
        val event = event(RepeatFrequency.WEEKLY)

        val occurrences = RecurrenceCalculator.expandOccurrences(
            event,
            startDayId = 20261221L,
            endDayId = 20270111L,
            calendar = calendar,
        )

        assertEquals(
            listOf(20261221L, 20261228L, 20270104L, 20270111L),
            occurrences.map { it.dayMillis },
        )
    }

    @Test
    fun monthlySkipsMonthsWithoutMatchingDay() {
        val event = event(RepeatFrequency.MONTHLY, startDayId = 20260131L)

        val occurrences = RecurrenceCalculator.expandOccurrences(
            event,
            startDayId = 20260101L,
            endDayId = 20260430L,
            calendar = calendar,
        )

        // Monthly recurrence anchored to day 31 only occurs in months that have day 31.
        assertEquals(listOf(20260131L, 20260331L), occurrences.map { it.dayMillis })
    }

    @Test
    fun yearlyHandlesLeapDay() {
        val event = event(RepeatFrequency.YEARLY, startDayId = 20240229L)

        val occurrences = RecurrenceCalculator.expandOccurrences(
            event,
            startDayId = 20240101L,
            endDayId = 20320301L,
            calendar = calendar,
        )

        assertEquals(listOf(20240229L, 20280229L, 20320229L), occurrences.map { it.dayMillis })
    }

    @Test
    fun nextReminderOccurrenceSkipsPassedTrigger() {
        val now = LocalDateTime.of(2026, 12, 21, 9, 50)
            .toInstant(ZoneOffset.UTC)
            .toEpochMilli()
        val event = event(RepeatFrequency.DAILY)
        val cal = FixedUtcCalendar(now)

        val atTime = RecurrenceCalculator.nextOccurrenceForReminder(
            event,
            nowMillis = now,
            scheduleBeforeMillis = 0L,
            calendar = cal,
        )
        val fifteenMinutes = RecurrenceCalculator.nextOccurrenceForReminder(
            event,
            nowMillis = now,
            scheduleBeforeMillis = 900_000L,
            calendar = cal,
        )

        assertNotNull(atTime)
        assertEquals(20261221L, atTime.dayMillis)
        assertEquals(
            LocalDateTime.of(2026, 12, 21, 10, 0).toInstant(ZoneOffset.UTC).toEpochMilli(),
            atTime.eventTimeMillis,
        )
        assertNotNull(fifteenMinutes)
        assertEquals(20261222L, fifteenMinutes.dayMillis)
        assertEquals(
            LocalDateTime.of(2026, 12, 22, 10, 0).toInstant(ZoneOffset.UTC).toEpochMilli(),
            fifteenMinutes.eventTimeMillis,
        )
    }

    @Test
    fun nextReminderOccurrenceStopsAtEndDay() {
        val now = LocalDateTime.of(2026, 12, 23, 12, 0)
            .toInstant(ZoneOffset.UTC)
            .toEpochMilli()
        val event = event(RepeatFrequency.DAILY, endDayId = 20261223L)

        val next = RecurrenceCalculator.nextOccurrenceForReminder(
            event,
            nowMillis = now,
            scheduleBeforeMillis = 0L,
            calendar = FixedUtcCalendar(now),
        )

        assertTrue(next == null)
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
}
