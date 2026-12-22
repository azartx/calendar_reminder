package com.solo4.calendarreminder.calendar.data.model

import com.solo4.core.calendar.model.ItemColor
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
    val tags: List<String> = emptyList(),
    val color: ItemColor = ItemColor.DEFAULT,
)
