package com.solo4.calendarreminder.calendar.presentation.notes.details.state

import com.solo4.calendarreminder.calendar.data.model.NotesHistory

data class NoteDetailsScreenState(
    val isLoading: Boolean = true,
    val note: NotesHistory? = null,
    val formattedDate: String = "",
    val isEditMode: Boolean = false,
    val editedText: String = "",
    val editedTags: String = "",
    val isDeleteDialogVisible: Boolean = false,
    val pinnedDayPickerMillis: Long? = null,
)
