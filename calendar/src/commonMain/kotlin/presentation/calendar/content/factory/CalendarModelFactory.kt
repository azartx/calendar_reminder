package com.solo4.calendarreminder.calendar.presentation.calendar.content.factory

import appcalendar.model.AppCalendarItemModel
import appcalendar.model.AppCalendarModel
import appcalendar.model.AppCalendarRow
import com.solo4.calendarreminder.calendar.data.repository.settings.SettingsRepository
import com.solo4.calendarreminder.calendar.data.repository.settings.WeekStart
import com.solo4.core.calendar.CalendarWrapper
import com.solo4.core.calendar.YearMonth
import com.solo4.core.calendar.model.WeekDay

class CalendarModelFactory(
    private val calendar: CalendarWrapper,
    private val settingsRepository: SettingsRepository,
) {

    fun createMonthModels(year: Int, month: Int): AppCalendarModel {
        val yearMonth = YearMonth.create(year, month)
        val weekStartsOnSunday = settingsRepository.settings.value.weekStart == WeekStart.Sunday
        val monthName = calendar.getDisplayMonthName(month)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        return AppCalendarModel(
            modelFormattedDate = "$monthName $year",
            rows = getCalendarWeeks(yearMonth, weekStartsOnSunday),
            dayNow = calendar.dayOfMonthOf(calendar.millisNow),
            yearNow = calendar.yearOf(calendar.millisNow),
            monthNow = calendar.monthOf(calendar.millisNow),
            year = year,
            month = month,
            weekStartsOnSunday = weekStartsOnSunday,
        )
    }

    private fun getCalendarWeeks(calendar: YearMonth, weekStartsOnSunday: Boolean): List<AppCalendarRow> {
        return getMonthCalendarDays(calendar, weekStartsOnSunday).chunked(7).map { AppCalendarRow(it) }
    }

    private fun getMonthCalendarDays(
        calendar: YearMonth,
        weekStartsOnSunday: Boolean,
    ): List<AppCalendarItemModel> {
        val days = mutableListOf<AppCalendarItemModel>()

        val weekStartNumber = if (weekStartsOnSunday) {
            WeekDay.Sunday.number
        } else {
            WeekDay.Monday.number
        }
        val firstDayWeekNumber = calendar.dayOfWeekNumber(1)
        val lastDayWeekNumber = calendar.dayOfWeekNumber(calendar.days)

        val daysBefore = (firstDayWeekNumber - weekStartNumber + 7) % 7
        val daysAfter = 6 - ((lastDayWeekNumber - weekStartNumber + 7) % 7)

        if (daysBefore > 0) {
            val previousMonthYear = if (calendar.month == 1) calendar.year - 1 else calendar.year
            val previousMonthNumber = if (calendar.month == 1) 12 else calendar.month - 1
            val previousMonth = YearMonth.create(previousMonthYear, previousMonthNumber)

            for (day in (previousMonth.days - daysBefore + 1)..previousMonth.days) {
                days.add(
                    AppCalendarItemModel(
                        day = day,
                        month = previousMonthNumber,
                        year = previousMonthYear,
                        dayOfWeek = previousMonth.dayOfWeekNumber(day)
                    )
                )
            }
        }

        for (day in 1..calendar.days) {
            days.add(
                AppCalendarItemModel(
                    day = day,
                    month = calendar.month,
                    year = calendar.year,
                    dayOfWeek = calendar.dayOfWeekNumber(day)
                )
            )
        }

        if (daysAfter > 0) {
            val nextMonthYear = if (calendar.month == 12) calendar.year + 1 else calendar.year
            val nextMonthNumber = if (calendar.month == 12) 1 else calendar.month + 1
            val nextMonth = YearMonth.create(nextMonthYear, nextMonthNumber)

            for (day in 1..daysAfter) {
                days.add(
                    AppCalendarItemModel(
                        day = day,
                        month = nextMonthNumber,
                        year = nextMonthYear,
                        dayOfWeek = nextMonth.dayOfWeekNumber(day)
                    )
                )
            }
        }
        return days.toList()
    }
}
