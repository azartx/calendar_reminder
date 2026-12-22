package com.solo4.calendarreminder.calendar.data.model

data class EventTemplate(
    val id: Long,
    val title: String,
    val description: String,
    val scheduleBeforeMillis: Long,
    val createdAtMillis: Long,
)
