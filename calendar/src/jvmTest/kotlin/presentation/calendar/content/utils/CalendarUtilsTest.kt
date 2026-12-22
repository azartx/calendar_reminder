package com.solo4.calendarreminder.calendar.presentation.calendar.content.utils

import com.solo4.core.calendar.JvmCalendar
import kotlin.test.Test
import kotlin.test.assertEquals

class CalendarUtilsTest {

    @Test
    fun formattedDateId_padsMonthAndDay() {
        assertEquals(20260305L, getFormattedDateId(day = 5, month = 3, year = 2026))
        assertEquals(20261231L, getFormattedDateId(day = 31, month = 12, year = 2026))
    }

    @Test
    fun dayIdToDisplayDate_formatsDdMmYyyy() {
        assertEquals("05.03.2026", 20260305L.dayIdToDisplayDate())
    }

    @Test
    fun dayIdMilllis_roundTripWithDatePattern() {
        val calendar = JvmCalendar()
        val dayStart = calendar.formatDateIdToDayMillis(20260305L)
        assertEquals("05.03.2026", dayStart.toDateByPattern(DATE_PATTERN))
    }
}
