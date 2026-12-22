package com.solo4.calendarreminder.calendar.presentation.search.content

import com.solo4.calendarreminder.calendar.data.model.NotesHistory
import com.solo4.calendarreminder.calendar.data.repository.search.SearchRepository
import com.solo4.core.calendar.model.CalendarEvent
import com.solo4.core.mvi.decompose.ViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchScreenState(
    val query: String = "",
    val isSearching: Boolean = false,
    val events: List<CalendarEvent> = emptyList(),
    val notes: List<NotesHistory> = emptyList(),
)

class SearchViewModel(
    private val searchRepository: SearchRepository,
) : ViewModel() {

    private val _screenState = MutableStateFlow(SearchScreenState())
    val screenState = _screenState.asStateFlow()

    private var searchJob: Job? = null

    fun onQueryChanged(value: String) {
        _screenState.update { it.copy(query = value) }
        searchJob?.cancel()
        val trimmed = value.trim()
        if (trimmed.isEmpty()) {
            _screenState.update {
                it.copy(isSearching = false, events = emptyList(), notes = emptyList())
            }
            return
        }
        _screenState.update { it.copy(isSearching = true) }
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            val results = runCatching { searchRepository.search(trimmed) }.getOrNull()
            _screenState.update { current ->
                if (current.query.trim() != trimmed) {
                    current
                } else {
                    current.copy(
                        isSearching = false,
                        events = results?.events.orEmpty(),
                        notes = results?.notes.orEmpty(),
                    )
                }
            }
        }
    }

    private companion object {
        const val SEARCH_DEBOUNCE_MS = 250L
    }
}
