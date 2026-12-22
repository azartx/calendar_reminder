package com.solo4.calendarreminder.calendar.presentation.daydetails.content

import com.solo4.calendarreminder.calendar.data.repository.calendar.CalendarRepository
import com.solo4.calendarreminder.calendar.data.repository.daydetails.DayDetailsRepository
import com.solo4.calendarreminder.calendar.data.repository.notes.NotesRepository
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.DATE_PATTERN
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.formatDateIdToDayMillis
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.toDateByPattern
import com.solo4.calendarreminder.calendar.presentation.daydetails.content.state.DayDetailsScreenState
import com.solo4.core.calendar.CalendarWrapper
import com.solo4.core.calendar.model.CalendarEvent
import com.solo4.core.mvi.decompose.ViewModel
import com.solo4.domain.eventmanager.EventsNotificationManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DayDetailsViewModel(
    private val calendarRepository: CalendarRepository,
    private val dayDetailsRepository: DayDetailsRepository,
    private val notesRepository: NotesRepository,
    private val eventsNotificationManager: EventsNotificationManager,
    calendar: CalendarWrapper,
    val dayId: Long
) : ViewModel() {

    private val _screenState =
        MutableStateFlow<DayDetailsScreenState>(DayDetailsScreenState.Loading)
    val screenState = _screenState.asStateFlow()

    private val _deletedEvent = MutableStateFlow<CalendarEvent?>(null)
    val deletedEvent = _deletedEvent.asStateFlow()

    val currentDate = calendar.formatDateIdToDayMillis(dayId)
        .toDateByPattern("EEEE, $DATE_PATTERN")
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }

    private var observeJob: Job? = null

    fun loadDayEvents() {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            combine(
                calendarRepository.observeDayEvents(dayId),
                notesRepository.observeHistoryByDay(dayId),
            ) { events, notes ->
                DayDetailsScreenState.Content(dayEvents = events, pinnedNotes = notes)
            }.collect { state ->
                _screenState.emit(state)
            }
        }
    }

    fun removeEvent(eventId: Int) {
        viewModelScope.launch {
            val event = (_screenState.value as? DayDetailsScreenState.Content)
                ?.dayEvents
                ?.firstOrNull { it.eventId == eventId }
            eventsNotificationManager.cancelEvent(eventId)
            dayDetailsRepository.removeEvent(eventId)
            if (event != null) {
                _deletedEvent.value = event
            }
        }
    }

    fun undoDelete() {
        val event = _deletedEvent.value ?: return
        viewModelScope.launch {
            dayDetailsRepository.saveEvent(event)
            if (event.eventTimeMillis > 0L && event.scheduleBeforeMillis >= 0L) {
                eventsNotificationManager.rescheduleEvent(event, event.scheduleBeforeMillis)
            }
            _deletedEvent.value = null
        }
    }

    fun onDeleteSnackbarDismissed(eventId: Int) {
        _deletedEvent.update { current ->
            if (current?.eventId == eventId) null else current
        }
    }
}
