package com.solo4.calendarreminder.calendar.presentation.notes.content.state

import com.solo4.calendarreminder.calendar.data.model.NotesHistory
import com.solo4.calendarreminder.calendar.presentation.notes.content.model.HistoryListItem

enum class NotesTab {
    Entries,
    History,
}

enum class NotesHistoryFilter {
    All,
    Active,
    Completed,
}

data class NotesScreenState(
    val selectedTab: NotesTab = NotesTab.Entries,
    val text: String = "",
    val saveStatus: NotesSaveStatus = NotesSaveStatus.Idle,
    val isSaveToHistoryDialogVisible: Boolean = false,
    val searchQuery: String = "",
    val historyFilter: NotesHistoryFilter = NotesHistoryFilter.All,
    val historyItems: List<HistoryListItem> = emptyList(),
    val isHistoryLoading: Boolean = false,
    val canLoadMoreHistory: Boolean = true,
    val deletedNote: NotesHistory? = null,
)

enum class NotesSaveStatus {
    Idle,
    Saved,
}
