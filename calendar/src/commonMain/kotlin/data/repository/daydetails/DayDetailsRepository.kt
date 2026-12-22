package com.solo4.calendarreminder.calendar.data.repository.daydetails

import com.solo4.calendarreminder.data.database.dao.EventsDao
import com.solo4.calendarreminder.data.mapper.CalendarEventMapper
import com.solo4.core.calendar.model.CalendarEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

class DayDetailsRepository(
    private val eventsDao: EventsDao,
    private val mapper: CalendarEventMapper,
) {

    suspend fun getEventById(eventId: Int): CalendarEvent? {
        return withContext(Dispatchers.IO) {
            eventsDao.getEventById(eventId)?.let(mapper::mapToCalendarEvent)
        }
    }

    suspend fun removeEvent(eventId: Int) {
        withContext(Dispatchers.IO) {
            eventsDao.removeEventById(eventId)
        }
    }

    suspend fun saveEvent(event: CalendarEvent): Int {
        return withContext(Dispatchers.IO) {
            eventsDao.setDayEvent(mapper.mapToDayEventRelation(event)).toInt()
        }
    }
}
