package com.solo4.calendarreminder.calendar.presentation.eventdetails.content

import com.solo4.calendarreminder.calendar.data.repository.eventdetails.EventDetailsRepository
import com.solo4.core.calendar.model.CalendarEvent
import com.solo4.core.mvi.decompose.ViewModel
import com.solo4.domain.eventmanager.EventsNotificationManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class EventDetailsViewModel(
    private val baseEvent: CalendarEvent,
    private val eventDetailsRepository: EventDetailsRepository,
    private val eventsNotificationManager: EventsNotificationManager,
) : ViewModel() {

    private val _calendarEventState = MutableStateFlow(baseEvent)
    val calendarEventState: StateFlow<CalendarEvent> = _calendarEventState.asStateFlow()

    private var onBackListener = {}

    fun registerOnBackEvent(callback: () -> Unit) {
        onBackListener = callback
    }

    fun reloadEvent() {
        if (baseEvent.eventId <= 0) return
        viewModelScope.launch {
            eventDetailsRepository.getEventById(baseEvent.eventId)?.let { event ->
                _calendarEventState.value = event
            }
        }
    }

    fun duplicateEvent(onDuplicated: (CalendarEvent) -> Unit) {
        val source = _calendarEventState.value
        viewModelScope.launch {
            val copy = source.copy(eventId = 0)
            val newId = eventDetailsRepository.saveEvent(copy)
            val saved = copy.copy(eventId = newId)
            if (saved.eventTimeMillis > 0L && saved.scheduleBeforeMillis >= 0L) {
                eventsNotificationManager.rescheduleEvent(saved, saved.scheduleBeforeMillis)
            }
            onDuplicated(saved)
        }
    }

    fun removeEvent() {
        viewModelScope.launch {
            eventsNotificationManager.cancelEvent(baseEvent.eventId)
            eventDetailsRepository.removeEvent(baseEvent.eventId)
            onBackListener.invoke()
            onBackListener = {}
        }
    }
}
