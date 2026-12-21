package com.solo4.calendarreminder.calendar.presentation.daydetails.content

import com.solo4.calendarreminder.calendar.data.repository.calendar.CalendarRepository
import com.solo4.calendarreminder.calendar.data.repository.daydetails.DayDetailsRepository
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.DATE_PATTERN
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.formatDateIdToDayMillis
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.toDateByPattern
import com.solo4.calendarreminder.calendar.presentation.daydetails.content.state.DayDetailsScreenState
import com.solo4.core.calendar.CalendarWrapper
import com.solo4.core.calendar.model.CalendarEvent
import com.solo4.core.mvi.decompose.ViewModel
import com.solo4.domain.eventmanager.EventsNotificationManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DayDetailsViewModel(
    private val calendarRepository: CalendarRepository,
    private val dayDetailsRepository: DayDetailsRepository,
    private val eventsNotificationManager: EventsNotificationManager,
    calendar: CalendarWrapper,
    val dayId: Long
) : ViewModel() {

    private val _screenState =
        MutableStateFlow<DayDetailsScreenState>(DayDetailsScreenState.Loading)
    val screenState = _screenState.asStateFlow()

    val currentDate = calendar.formatDateIdToDayMillis(dayId)
        .toDateByPattern(DATE_PATTERN)

    fun loadDayEvents() {
        viewModelScope.launch {
            _screenState.emit(DayDetailsScreenState.Content(loadSortedEvents()))
        }
    }

    fun removeEvent(eventId: Int) {
        viewModelScope.launch {
            eventsNotificationManager.cancelEvent(eventId)
            dayDetailsRepository.removeEvent(eventId)
            _screenState.emit(DayDetailsScreenState.Content(loadSortedEvents()))
        }
    }

    private suspend fun loadSortedEvents(): List<CalendarEvent> {
        // All-day events (eventTimeMillis == 0) go first, then by time ascending.
        return calendarRepository.getMonthEvents(dayId)
            .sortedWith(
                compareBy<CalendarEvent> { if (it.eventTimeMillis == 0L) 0 else 1 }
                    .thenBy { it.eventTimeMillis }
            )
    }
}
