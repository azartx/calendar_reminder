package com.solo4.calendarreminder.calendar.presentation.notes.content

import com.solo4.calendarreminder.calendar.data.model.NotesHistory
import com.solo4.calendarreminder.calendar.data.repository.notes.NotesRepository
import com.solo4.calendarreminder.calendar.presentation.notes.content.mapper.NotesHistoryMapper
import com.solo4.calendarreminder.calendar.presentation.notes.content.state.NotesSaveStatus
import com.solo4.calendarreminder.calendar.presentation.notes.content.state.NotesScreenState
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
    private var lastPersistedText: String? = null
    private var autosaveJob: Job? = null
    private var hideSavedJob: Job? = null
    private var historyLoadJob: Job? = null

    init {
        viewModelScope.launch {
            val draft = notesRepository.getDraftText()
            lastPersistedText = draft
            _screenState.update { it.copy(text = draft) }
            loadNextHistoryPage()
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

    fun onEntriesAccordionClick() {
        _screenState.update { state ->
            if (state.isEntriesExpanded) {
                state.copy(isEntriesExpanded = false)
            } else {
                state.copy(isEntriesExpanded = true, isHistoryExpanded = false)
            }
        }
    }

    fun onHistoryAccordionClick() {
        _screenState.update { state ->
            if (state.isHistoryExpanded) {
                state.copy(isHistoryExpanded = false)
            } else {
                state.copy(isHistoryExpanded = true, isEntriesExpanded = false)
            }
        }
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
            historyLoadJob?.join()
            val saved = notesRepository.saveToHistory(
                text = text,
                createdAtMillis = calendar.millisNow,
            )
            notesRepository.saveDraft("")
            lastPersistedText = ""
            if (historyEntries.none { it.id == saved.id }) {
                historyEntries.add(0, saved)
                historyOffset += 1
            }
            _screenState.update {
                it.copy(
                    text = "",
                    saveStatus = NotesSaveStatus.Idle,
                    isSaveToHistoryDialogVisible = false,
                    historyItems = historyMapper.toListItems(historyEntries),
                )
            }
        }
    }

    fun loadNextHistoryPage() {
        val state = _screenState.value
        if (historyLoadJob?.isActive == true || state.isHistoryLoading || !state.canLoadMoreHistory) {
            return
        }
        historyLoadJob = viewModelScope.launch {
            _screenState.update { it.copy(isHistoryLoading = true) }
            val page = notesRepository.getHistoryPage(
                limit = HISTORY_PAGE_SIZE,
                offset = historyOffset,
            )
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
        if (historyLoadJob?.isActive == true) return
        historyLoadJob = viewModelScope.launch {
            val keepCount = historyEntries.size.coerceAtLeast(HISTORY_PAGE_SIZE)
            _screenState.update { it.copy(isHistoryLoading = true) }
            val page = notesRepository.getHistoryPage(
                limit = keepCount,
                offset = 0,
            )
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
            historyLoadJob?.join()
            notesRepository.setHistoryCompleted(id, isCompleted)
            val index = historyEntries.indexOfFirst { it.id == id }
            if (index >= 0) {
                historyEntries[index] = historyEntries[index].copy(isCompleted = isCompleted)
                _screenState.update {
                    it.copy(historyItems = historyMapper.toListItems(historyEntries))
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

    private companion object {
        const val AUTO_SAVE_DEBOUNCE_MS = 800L
        const val SAVED_INDICATOR_VISIBLE_MS = 2_000L
        const val HISTORY_PAGE_SIZE = 20
    }
}
