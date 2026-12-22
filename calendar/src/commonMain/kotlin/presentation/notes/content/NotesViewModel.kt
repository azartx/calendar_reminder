package com.solo4.calendarreminder.calendar.presentation.notes.content

import com.solo4.calendarreminder.calendar.data.model.NotesHistory
import com.solo4.calendarreminder.calendar.data.repository.notes.NotesRepository
import com.solo4.calendarreminder.calendar.presentation.notes.content.mapper.NotesHistoryMapper
import com.solo4.calendarreminder.calendar.presentation.notes.content.state.NotesHistoryFilter
import com.solo4.calendarreminder.calendar.presentation.notes.content.state.NotesSaveStatus
import com.solo4.calendarreminder.calendar.presentation.notes.content.state.NotesScreenState
import com.solo4.calendarreminder.calendar.presentation.notes.content.state.NotesTab
import com.solo4.core.calendar.CalendarWrapper
import com.solo4.core.mvi.decompose.ViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class NotesViewModel(
    private val notesRepository: NotesRepository,
    private val historyMapper: NotesHistoryMapper,
    private val calendar: CalendarWrapper,
) : ViewModel() {

    private val _screenState = MutableStateFlow(NotesScreenState())
    val screenState = _screenState.asStateFlow()

    private val historyEntries = mutableListOf<NotesHistory>()
    private var historyLoadedLimit = HISTORY_PAGE_SIZE
    private var observationJob: Job? = null
    private var lastPersistedText: String? = null
    private var autosaveJob: Job? = null
    private var searchJob: Job? = null
    private var hideSavedJob: Job? = null

    init {
        observeHistory()
        viewModelScope.launch {
            val draft = notesRepository.getDraftText()
            lastPersistedText = draft
            _screenState.update { it.copy(text = draft) }
        }
    }

    fun onTextChanged(value: String) {
        _screenState.update {
            it.copy(text = value, saveStatus = NotesSaveStatus.Idle)
        }
        scheduleAutosave()
    }

    fun flushPendingSave() {
        if (autosaveJob?.isActive != true) return
        autosaveJob?.cancel()
        viewModelScope.launch { persistDraft() }
    }

    fun onTabSelected(tab: NotesTab) {
        _screenState.update { it.copy(selectedTab = tab) }
    }

    fun onSearchQueryChanged(value: String) {
        _screenState.update { it.copy(searchQuery = value) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            historyLoadedLimit = HISTORY_PAGE_SIZE
            observeHistory()
        }
    }

    fun onHistoryFilterSelected(filter: NotesHistoryFilter) {
        _screenState.update { it.copy(historyFilter = filter) }
        historyLoadedLimit = HISTORY_PAGE_SIZE
        observeHistory()
    }

    fun onAddToHistoryClick() {
        if (_screenState.value.text.isBlank()) return
        _screenState.update { it.copy(isSaveToHistoryDialogVisible = true) }
    }

    fun onSaveToHistoryDismissed() {
        _screenState.update { it.copy(isSaveToHistoryDialogVisible = false) }
    }

    fun onSaveToHistoryConfirmed() {
        val text = _screenState.value.text
        if (text.isBlank()) {
            _screenState.update { it.copy(isSaveToHistoryDialogVisible = false) }
            return
        }
        autosaveJob?.cancel()
        viewModelScope.launch {
            notesRepository.saveToHistory(
                text = text,
                createdAtMillis = calendar.millisNow,
            )
            notesRepository.saveDraft("")
            lastPersistedText = ""
            _screenState.update {
                it.copy(
                    text = "",
                    saveStatus = NotesSaveStatus.Idle,
                    isSaveToHistoryDialogVisible = false,
                )
            }
        }
    }

    fun loadNextHistoryPage() {
        val state = _screenState.value
        if (state.isHistoryLoading || !state.canLoadMoreHistory) return
        historyLoadedLimit += HISTORY_PAGE_SIZE
        observeHistory()
    }

    fun refreshHistory() {
        observeHistory()
    }

    fun setHistoryCompleted(id: Long, isCompleted: Boolean) {
        viewModelScope.launch {
            notesRepository.setHistoryCompleted(id, isCompleted)
        }
    }

    fun deleteHistory(id: Long) {
        viewModelScope.launch {
            val note = historyEntries.firstOrNull { it.id == id }
                ?: notesRepository.getHistoryById(id)
                ?: return@launch
            notesRepository.deleteHistory(id)
            _screenState.update { it.copy(deletedNote = note) }
        }
    }

    fun undoDelete() {
        val note = _screenState.value.deletedNote ?: return
        viewModelScope.launch {
            notesRepository.restoreToHistory(note)
            _screenState.update { it.copy(deletedNote = null) }
        }
    }

    fun onDeleteSnackbarDismissed(id: Long) {
        _screenState.update { state ->
            if (state.deletedNote?.id == id) state.copy(deletedNote = null) else state
        }
    }

    private fun observeHistory() {
        val state = _screenState.value
        val query = state.searchQuery
        val isCompleted = state.historyFilter.toCompletedOrNull()
        observationJob?.cancel()
        _screenState.update { it.copy(isHistoryLoading = true) }
        observationJob = viewModelScope.launch {
            notesRepository.observeHistory(
                limit = historyLoadedLimit,
                query = query,
                isCompleted = isCompleted,
            ).collect { notes ->
                historyEntries.clear()
                historyEntries += notes
                _screenState.update {
                    it.copy(
                        isHistoryLoading = false,
                        canLoadMoreHistory = notes.size >= historyLoadedLimit,
                        historyItems = historyMapper.toListItems(notes),
                    )
                }
            }
        }
    }

    private fun scheduleAutosave() {
        autosaveJob?.cancel()
        hideSavedJob?.cancel()
        autosaveJob = viewModelScope.launch {
            delay(AUTO_SAVE_DEBOUNCE_MS)
            persistDraft()
        }
    }

    private suspend fun persistDraft() {
        val text = _screenState.value.text
        if (text == lastPersistedText) return
        runCatching { notesRepository.saveDraft(text) }
            .onSuccess {
                lastPersistedText = text
                _screenState.update { it.copy(saveStatus = NotesSaveStatus.Saved) }
                hideSavedJob?.cancel()
                hideSavedJob = viewModelScope.launch {
                    delay(SAVED_INDICATOR_VISIBLE_MS)
                    _screenState.update { state ->
                        if (state.saveStatus == NotesSaveStatus.Saved) {
                            state.copy(saveStatus = NotesSaveStatus.Idle)
                        } else {
                            state
                        }
                    }
                }
            }
    }

    private fun NotesHistoryFilter.toCompletedOrNull(): Boolean? {
        return when (this) {
            NotesHistoryFilter.All -> null
            NotesHistoryFilter.Active -> false
            NotesHistoryFilter.Completed -> true
        }
    }

    private companion object {
        const val AUTO_SAVE_DEBOUNCE_MS = 800L
        const val SEARCH_DEBOUNCE_MS = 300L
        const val SAVED_INDICATOR_VISIBLE_MS = 2_000L
        const val HISTORY_PAGE_SIZE = 20
    }
}
