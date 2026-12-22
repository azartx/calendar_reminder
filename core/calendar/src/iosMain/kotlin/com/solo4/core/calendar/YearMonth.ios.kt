package com.solo4.core.calendar

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitWeekday
import platform.Foundation.NSDateComponents

actual fun yearMonth(year: Int, month: Int): YearMonth {
    return IosYearMonth(year, month)
}

@OptIn(ExperimentalForeignApi::class)
internal class IosYearMonth(
    override val year: Int,
    override val month: Int
) : YearMonth {

    private val calendar = iosCalendar()

    private fun dateOf(day: Int) = calendar.dateFromComponents(
        NSDateComponents().apply {
            this.year = this@IosYearMonth.year.toLong()
            this.month = this@IosYearMonth.month.toLong()
            this.day = day.toLong()
        }
    ) ?: error("Cannot build date")

    override val days: Int by lazy {
        calendar.rangeOfUnit(
            NSCalendarUnitDay,
            inUnit = NSCalendarUnitMonth,
            forDate = dateOf(1),
        ).useContents { length.toInt() }
    }

    override fun dayOfWeekNumber(day: Int): Int {
        val weekday = calendar.components(NSCalendarUnitWeekday, dateOf(day)).weekday.toInt()
        return if (weekday == 1) 7 else weekday - 1
    }
}
