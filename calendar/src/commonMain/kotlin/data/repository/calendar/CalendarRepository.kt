package com.solo4.calendarreminder.calendar.data.repository.calendar

import com.solo4.calendarreminder.data.database.dao.EventsDao
import com.solo4.calendarreminder.data.database.entity.EventEntity
import com.solo4.calendarreminder.data.mapper.CalendarEventMapper
import com.solo4.core.calendar.model.CalendarEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class CalendarRepository(
    private val mapper: CalendarEventMapper,
    private val eventsDao: EventsDao
) {

    suspend fun getMonthEvents(yearMonthDay: Long): List<CalendarEvent> {
        return withContext(Dispatchers.IO) {
            mapper.mapToCalendarEvents(
                dayEventRelation = eventsDao.getDayById(yearMonthDay) ?: return@withContext emptyList()
            ).sortedWith(dayEventComparator)
        }
    }

    fun observeMonthEvents(startDayId: Long, endDayId: Long): Flow<List<CalendarEvent>> {
        return eventsDao.observeEventsBetweenDays(startDayId, endDayId)
            .map { entities -> entities.map(mapper::mapToCalendarEvent) }
    }

    fun observeDayEvents(dayId: Long): Flow<List<CalendarEvent>> {
        return eventsDao.observeDayEvents(dayId)
            .map { entities -> entities.map(mapper::mapToCalendarEvent) }
    }

    suspend fun hasDayEvents(dayId: Long): Boolean {
        return withContext(Dispatchers.IO) {
            eventsDao.hasEvents(dayId)
        }
    }

    suspend fun getDayIdsWithEvents(startDayId: Long, endDayId: Long): Set<Long> {
        return withContext(Dispatchers.IO) {
            eventsDao.getDayIdsWithEvents(startDayId, endDayId).toSet()
        }
    }

    private companion object {
        val dayEventComparator = compareBy<CalendarEvent> { if (it.eventTimeMillis == 0L) 0 else 1 }
            .thenBy { it.eventTimeMillis }
    }
}
