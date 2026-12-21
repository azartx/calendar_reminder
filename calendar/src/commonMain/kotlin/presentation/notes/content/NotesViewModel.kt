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
    private var historyOffset = 0
    private var historyGeneration = 0
    private var lastPersistedText: String? = null
    private var autosaveJob: Job? = null
    private var searchJob: Job? = null
    private var hideSavedJob: Job? = null
    private var historyLoadJob: Job? = null

    init {
        viewModelScope.launch {
            val draft = notesRepository.getDraftText()
            lastPersistedText = draft
            _screenState.update { it.copy(text = draft) }
            refreshHistory()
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
        if (tab == NotesTab.History) {
            refreshHistory()
        }
    }

    fun onSearchQueryChanged(value: String) {
        _screenState.update { it.copy(searchQuery = value) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            refreshHistory()
        }
    }

    fun onHistoryFilterSelected(filter: NotesHistoryFilter) {
        _screenState.update { it.copy(historyFilter = filter) }
        refreshHistory()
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
            refreshHistory()
        }
    }

    fun loadNextHistoryPage() {
        val state = _screenState.value
        if (historyLoadJob?.isActive == true || state.isHistoryLoading || !state.canLoadMoreHistory) {
            return
        }
        val generation = historyGeneration
        historyLoadJob = viewModelScope.launch {
            _screenState.update { it.copy(isHistoryLoading = true) }
            val page = notesRepository.getHistoryPage(
                limit = HISTORY_PAGE_SIZE,
                offset = historyOffset,
                query = state.searchQuery,
                isCompleted = state.historyFilter.toCompletedOrNull(),
            )
            if (generation != historyGeneration) return@launch
            historyEntries += page
            historyOffset += page.size
            _screenState.update {
                it.copy(
                    isHistoryLoading = false,
                    canLoadMoreHistory = page.size >= HISTORY_PAGE_SIZE,
                    historyItems = historyMapper.toListItems(historyEntries),
                )
            }
        }
    }

    fun refreshHistory() {
        val state = _screenState.value
        val generation = ++historyGeneration
        historyLoadJob?.cancel()
        val keepCount = historyEntries.size.coerceAtLeast(HISTORY_PAGE_SIZE)
        historyLoadJob = viewModelScope.launch {
            _screenState.update { it.copy(isHistoryLoading = true) }
            val page = notesRepository.getHistoryPage(
                limit = keepCount,
                offset = 0,
                query = state.searchQuery,
                isCompleted = state.historyFilter.toCompletedOrNull(),
            )
            if (generation != historyGeneration) return@launch
            historyEntries.clear()
            historyEntries += page
            historyOffset = page.size
            _screenState.update {
                it.copy(
                    isHistoryLoading = false,
                    canLoadMoreHistory = page.size >= keepCount,
                    historyItems = historyMapper.toListItems(historyEntries),
                )
            }
        }
    }

    fun setHistoryCompleted(id: Long, isCompleted: Boolean) {
        viewModelScope.launch {
            notesRepository.setHistoryCompleted(id, isCompleted)
            val state = _screenState.value
            if (state.historyFilter != NotesHistoryFilter.All || state.searchQuery.isNotBlank()) {
                refreshHistory()
                return@launch
            }
            val index = historyEntries.indexOfFirst { it.id == id }
            if (index >= 0) {
                historyEntries[index] = historyEntries[index].copy(isCompleted = isCompleted)
                _screenState.update {
                    it.copy(historyItems = historyMapper.toListItems(historyEntries))
                }
            }
        }
    }

    fun deleteHistory(id: Long) {
        viewModelScope.launch {
            val note = historyEntries.firstOrNull { it.id == id }
                ?: notesRepository.getHistoryById(id)
                ?: return@launch
            notesRepository.deleteHistory(id)
            historyEntries.removeAll { it.id == id }
            if (historyOffset > historyEntries.size) {
                historyOffset = historyEntries.size
            }
            _screenState.update {
                it.copy(
                    historyItems = historyMapper.toListItems(historyEntries),
                    deletedNote = note,
                )
            }
        }
    }

    fun undoDelete() {
        val note = _screenState.value.deletedNote ?: return
        viewModelScope.launch {
            notesRepository.restoreToHistory(note)
            _screenState.update { it.copy(deletedNote = null) }
            refreshHistory()
        }
    }

    fun onDeleteSnackbarDismissed(id: Long) {
        _screenState.update { state ->
            if (state.deletedNote?.id == id) state.copy(deletedNote = null) else state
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
