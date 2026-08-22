package com.solo4.calendarreminder.calendar.data.model

data class NotesHistory(
    val id: Long,
    val title: String,
    val text: String,
    val createdAtMillis: Long,
    val isCompleted: Boolean,
)
