package com.solo4.calendarreminder.calendar.data.model

import kotlinx.serialization.Serializable

@Serializable
data class NotesHistory(
    val id: Long,
    val title: String,
    val text: String,
    val createdAtMillis: Long,
    val isCompleted: Boolean,
    val dayId: Long? = null,
    val isFavourite: Boolean = false,
)
