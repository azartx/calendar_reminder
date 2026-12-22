package com.solo4.calendarreminder.calendar.presentation.notes.content.model

import com.solo4.core.calendar.model.ItemColor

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
        val tags: List<String> = emptyList(),
        val color: ItemColor = ItemColor.DEFAULT,
    ) : HistoryListItem
}
