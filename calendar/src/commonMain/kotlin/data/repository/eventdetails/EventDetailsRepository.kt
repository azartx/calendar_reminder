package com.solo4.calendarreminder.calendar.data.repository.eventdetails

import com.solo4.calendarreminder.data.database.dao.EventsDao
import com.solo4.calendarreminder.data.mapper.CalendarEventMapper
import com.solo4.core.calendar.model.CalendarEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

class EventDetailsRepository(
    private val eventsDao: EventsDao,
    private val eventMapper: CalendarEventMapper,
) {

    suspend fun getEventById(eventId: Int): CalendarEvent? {
        return withContext(Dispatchers.IO) {
            eventsDao.getEventById(eventId)?.let(eventMapper::mapToCalendarEvent)
        }
    }

    suspend fun saveEvent(event: CalendarEvent): Int {
        return withContext(Dispatchers.IO) {
            eventsDao.setDayEvent(eventMapper.mapToDayEventRelation(event)).toInt()
        }
    }

    suspend fun setFavourite(eventId: Int, isFavourite: Boolean) {
        withContext(Dispatchers.IO) {
            eventsDao.setEventFavourite(eventId, isFavourite)
        }
    }

    suspend fun removeEvent(eventId: Int) {
        withContext(Dispatchers.IO) {
            eventsDao.removeEventById(eventId)
        }
    }
}
