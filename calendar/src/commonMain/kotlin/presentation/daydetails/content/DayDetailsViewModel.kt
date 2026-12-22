package com.solo4.calendarreminder.calendar.presentation.daydetails.content

import com.solo4.calendarreminder.calendar.data.repository.calendar.CalendarRepository
import com.solo4.calendarreminder.calendar.data.repository.daydetails.DayDetailsRepository
import com.solo4.core.calendar.model.RepeatFrequency
import com.solo4.calendarreminder.calendar.data.repository.notes.NotesRepository
import com.solo4.calendarreminder.calendar.utils.refreshHomeWidgets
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
            val observed = (_screenState.value as? DayDetailsScreenState.Content)
                ?.dayEvents
                ?.firstOrNull { it.eventId == eventId }
            // For a recurring occurrence keep the original series definition for undo.
            val event = if (observed != null && observed.repeatFrequency != RepeatFrequency.NONE) {
                dayDetailsRepository.getEventById(eventId) ?: observed
            } else {
                observed
            }
            eventsNotificationManager.cancelEvent(eventId)
            dayDetailsRepository.removeEvent(eventId)
            refreshHomeWidgets()
            if (event != null) {
                _deletedEvent.value = event
            }
        }
    }

    fun undoDelete() {
        val event = _deletedEvent.value ?: return
        viewModelScope.launch {
            dayDetailsRepository.saveEvent(event)
            if (event.eventTimeMillis > 0L && event.hasReminders) {
                eventsNotificationManager.rescheduleReminders(event, event.reminderOffsets)
            }
            refreshHomeWidgets()
            _deletedEvent.value = null
        }
    }

    fun onDeleteSnackbarDismissed(eventId: Int) {
        _deletedEvent.update { current ->
            if (current?.eventId == eventId) null else current
        }
    }
}
