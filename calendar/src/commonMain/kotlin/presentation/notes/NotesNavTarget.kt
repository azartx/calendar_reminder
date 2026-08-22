package com.solo4.calendarreminder.calendar.presentation.notes

import kotlinx.serialization.Serializable

@Serializable
sealed class NotesNavTarget {

    @Serializable
    data object List : NotesNavTarget()

    @Serializable
    data class Details(val historyId: Long) : NotesNavTarget()
}
