package com.solo4.calendarreminder.calendar.presentation.notes.content.model

sealed interface HistoryListItem {

    data class DateHeader(
        val dayKey: String,
        val label: String,
    ) : HistoryListItem

    data class Entry(
        val id: Long,
        val title: String,
        val isCompleted: Boolean,
        val isFavourite: Boolean = false,
    ) : HistoryListItem
}
