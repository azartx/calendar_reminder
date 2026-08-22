package com.solo4.calendarreminder.calendar.presentation.notes.content.state

import com.solo4.calendarreminder.calendar.presentation.notes.content.model.HistoryListItem

data class NotesScreenState(
    val text: String = "",
    val isEntriesExpanded: Boolean = true,
    val isHistoryExpanded: Boolean = false,
    val saveStatus: NotesSaveStatus = NotesSaveStatus.Idle,
    val isSaveToHistoryDialogVisible: Boolean = false,
    val historyItems: List<HistoryListItem> = emptyList(),
    val isHistoryLoading: Boolean = false,
    val canLoadMoreHistory: Boolean = true,
)

enum class NotesSaveStatus {
    Idle,
    Saved,
}
