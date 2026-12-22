package com.solo4.calendarreminder.calendar.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class QuickInputParserTest {

    @Test
    fun parsesRussianExample() {
        val result = QuickInputParser.parse(
            text = "завтра в 10 позвонить врачу",
            todayYear = 2026,
            todayMonth = 12,
            todayDay = 22,
        )

        assertEquals(
            ParsedQuickInput(title = "позвонить врачу", dayOffset = 1, hour = 10, minute = 0),
            result,
        )
    }

    @Test
    fun parsesEnglishExampleWithColonTime() {
        val result = QuickInputParser.parse(
            text = "day after tomorrow at 14:45 team meeting",
            todayYear = 2026,
            todayMonth = 12,
            todayDay = 22,
        )

        assertEquals(
            ParsedQuickInput(title = "team meeting", dayOffset = 2, hour = 14, minute = 45),
            result,
        )
    }

    @Test
    fun parsesTimeWithoutPreposition() {
        val result = QuickInputParser.parse(
            text = "today 09:05 standup",
            todayYear = 2026,
            todayMonth = 12,
            todayDay = 22,
        )

        assertEquals(
            ParsedQuickInput(title = "standup", dayOffset = 0, hour = 9, minute = 5),
            result,
        )
    }

    @Test
    fun parsesWeekdayIntoNextOffset() {
        // 2026-12-22 is Tuesday (weekday 2); next Friday is 3 days ahead.
        val result = QuickInputParser.parse(
            text = "в пятницу в 18:30 спортзал",
            todayYear = 2026,
            todayMonth = 12,
            todayDay = 22,
        )

        assertEquals(
            ParsedQuickInput(title = "спортзал", dayOffset = 3, hour = 18, minute = 30),
            result,
        )
    }

    @Test
    fun parsesTextWithoutDateOrTime() {
        val result = QuickInputParser.parse(
            text = "купить хлеб",
            todayYear = 2026,
            todayMonth = 12,
            todayDay = 22,
        )

        assertEquals(
            ParsedQuickInput(title = "купить хлеб", dayOffset = 0, hour = null, minute = 0),
            result,
        )
    }

    @Test
    fun returnsNullForOnlyDateOrTime() {
        assertNull(QuickInputParser.parse("завтра в 10", 2026, 12, 22))
        assertNull(QuickInputParser.parse("   ", 2026, 12, 22))
    }

    @Test
    fun ignoresOutOfRangeTime() {
        val result = QuickInputParser.parse(
            text = "завтра в 25 позвонить",
            todayYear = 2026,
            todayMonth = 12,
            todayDay = 22,
        )

        assertEquals(
            ParsedQuickInput(title = "в 25 позвонить", dayOffset = 1, hour = null, minute = 0),
            result,
        )
    }
}
