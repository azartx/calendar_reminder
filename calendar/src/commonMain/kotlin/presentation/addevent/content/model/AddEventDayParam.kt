package com.solo4.calendarreminder.calendar.presentation.addevent.content.model

import com.solo4.core.calendar.model.CalendarEvent

data class AddEventDayParam(
    val dayId: Long?,
    val editingEvent: CalendarEvent? = null,
    val prefillTitle: String? = null,
    val prefillDescription: String? = null,
)
