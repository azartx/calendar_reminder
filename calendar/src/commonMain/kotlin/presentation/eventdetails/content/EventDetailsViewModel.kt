package com.solo4.calendarreminder.calendar.presentation.eventdetails.content

import com.solo4.calendarreminder.calendar.data.repository.eventdetails.EventDetailsRepository
import com.solo4.calendarreminder.calendar.data.repository.templates.TemplatesRepository
import com.solo4.calendarreminder.calendar.utils.refreshHomeWidgets
import com.solo4.core.calendar.model.CalendarEvent
import com.solo4.core.mvi.decompose.ViewModel
import com.solo4.domain.eventmanager.EventsNotificationManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class EventDetailsViewModel(
    private val baseEvent: CalendarEvent,
    private val eventDetailsRepository: EventDetailsRepository,
    private val eventsNotificationManager: EventsNotificationManager,
    private val templatesRepository: TemplatesRepository,
) : ViewModel() {

    private val _calendarEventState = MutableStateFlow(baseEvent)
    val calendarEventState: StateFlow<CalendarEvent> = _calendarEventState.asStateFlow()

    private val _templateSavedToken = MutableStateFlow(0)
    val templateSavedToken = _templateSavedToken.asStateFlow()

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

    fun onFavouriteToggle() {
        val event = _calendarEventState.value
        if (event.eventId <= 0) return
        val newValue = !event.isFavourite
        viewModelScope.launch {
            eventDetailsRepository.setFavourite(event.eventId, newValue)
            _calendarEventState.update { it.copy(isFavourite = newValue) }
        }
    }

    fun saveAsTemplate() {
        val event = _calendarEventState.value
        viewModelScope.launch {
            templatesRepository.saveTemplate(
                title = event.title,
                description = event.description,
                scheduleBeforeMillis = event.reminderOffsets.firstOrNull() ?: -1L,
            )
            _templateSavedToken.update { it + 1 }
        }
    }

    fun duplicateEvent(onDuplicated: (CalendarEvent) -> Unit) {
        val source = _calendarEventState.value
        viewModelScope.launch {
            val copy = source.copy(eventId = 0)
            val newId = eventDetailsRepository.saveEvent(copy)
            val saved = copy.copy(eventId = newId)
            if (saved.eventTimeMillis > 0L && saved.hasReminders) {
                eventsNotificationManager.rescheduleReminders(saved, saved.reminderOffsets)
            }
            refreshHomeWidgets()
            onDuplicated(saved)
        }
    }

    fun removeEvent() {
        viewModelScope.launch {
            eventsNotificationManager.cancelEvent(baseEvent.eventId)
            eventDetailsRepository.removeEvent(baseEvent.eventId)
            refreshHomeWidgets()
            onBackListener.invoke()
            onBackListener = {}
        }
    }
}
