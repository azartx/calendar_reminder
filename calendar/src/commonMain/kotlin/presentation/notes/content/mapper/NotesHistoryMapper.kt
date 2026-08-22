package com.solo4.calendarreminder.calendar.presentation.notes.content.mapper

import com.solo4.calendarreminder.calendar.data.model.NotesHistory
import com.solo4.calendarreminder.calendar.presentation.notes.content.model.HistoryListItem
import com.solo4.core.calendar.CalendarWrapper
import com.solo4.core.calendar.getDateFormatter

class NotesHistoryMapper(
    private val calendar: CalendarWrapper,
) {

    fun toListItems(entries: List<NotesHistory>): List<HistoryListItem> {
        val items = mutableListOf<HistoryListItem>()
        var lastDayKey: String? = null
        entries.forEach { entry ->
            val dayKey = dayKeyOf(entry.createdAtMillis)
            if (dayKey != lastDayKey) {
                items += HistoryListItem.DateHeader(
                    dayKey = dayKey,
                    label = formatDateHeader(entry.createdAtMillis),
                )
                lastDayKey = dayKey
            }
            items += HistoryListItem.Entry(
                id = entry.id,
                title = entry.title,
                isCompleted = entry.isCompleted,
            )
        }
        return items
    }

    private fun dayKeyOf(millis: Long): String {
        val year = calendar.yearOf(millis)
        val month = calendar.monthOf(millis)
        val day = calendar.dayOfMonthOf(millis)
        return "$year-$month-$day"
    }

    fun formatDateTime(millis: Long): String {
        val time = getDateFormatter().formatByPattern(millis, "HH:mm")
        return "${formatDateHeader(millis)}, $time"
    }

    fun formatDateHeader(millis: Long): String {
        val day = calendar.dayOfMonthOf(millis)
        val month = calendar.monthOf(millis)
        val year = calendar.yearOf(millis)
        return "$day ${genitiveMonthName(month)} $year года"
    }

    private fun genitiveMonthName(month: Int): String {
        return GENITIVE_MONTHS.getOrElse(month - 1) { "" }
    }

    private companion object {
        val GENITIVE_MONTHS = arrayOf(
            "января",
            "февраля",
            "марта",
            "апреля",
            "мая",
            "июня",
            "июля",
            "августа",
            "сентября",
            "октября",
            "ноября",
            "декабря",
        )
    }
}
