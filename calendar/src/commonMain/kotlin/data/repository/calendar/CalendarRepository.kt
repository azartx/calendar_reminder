package com.solo4.calendarreminder.calendar.data.repository.calendar

import com.solo4.calendarreminder.data.database.dao.EventsDao
import com.solo4.calendarreminder.data.database.entity.EventEntity
import com.solo4.calendarreminder.data.mapper.CalendarEventMapper
import com.solo4.core.calendar.CalendarWrapper
import com.solo4.core.calendar.model.CalendarEvent
import com.solo4.core.calendar.model.RepeatFrequency
import com.solo4.core.calendar.recurrence.expandOccurrences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class CalendarRepository(
    private val mapper: CalendarEventMapper,
    private val eventsDao: EventsDao,
    private val calendar: CalendarWrapper,
) {

    suspend fun getMonthEvents(yearMonthDay: Long): List<CalendarEvent> {
        return withContext(Dispatchers.IO) {
            val relation = eventsDao.getDayById(yearMonthDay) ?: return@withContext emptyList()
            val events = mapper.mapToCalendarEvents(dayEventRelation = relation)
            events.flatMap { event ->
                event.expandOccurrences(yearMonthDay, yearMonthDay, calendar)
            }.sortedWith(dayEventComparator)
        }
    }

    fun observeMonthEvents(startDayId: Long, endDayId: Long): Flow<List<CalendarEvent>> {
        return eventsDao.observeEventsBetweenDays(startDayId, endDayId)
            .map { entities ->
                expandEntities(entities, startDayId, endDayId)
            }
    }

    fun observeDayEvents(dayId: Long): Flow<List<CalendarEvent>> {
        return eventsDao.observeDayEvents(dayId)
            .map { entities ->
                expandEntities(entities, dayId, dayId)
            }
    }

    suspend fun moveEventToDay(event: CalendarEvent, targetDayId: Long): CalendarEvent {
        if (event.repeatFrequency != RepeatFrequency.NONE) return event
        return withContext(Dispatchers.IO) {
            val newEventTime = if (event.eventTimeMillis > 0L) {
                val baseStart = dayStartMillis(event.dayMillis)
                val timeOfDay = event.eventTimeMillis - baseStart
                dayStartMillis(targetDayId) + timeOfDay
            } else {
                0L
            }
            val updated = event.copy(
                dayMillis = targetDayId,
                eventTimeMillis = newEventTime,
            )
            eventsDao.setDayEvent(mapper.mapToDayEventRelation(updated))
            updated
        }
    }

    private fun dayStartMillis(dayId: Long): Long {
        return calendar.millisOf(
            year = (dayId / 10_000L).toInt(),
            month = ((dayId / 100L) % 100L).toInt(),
            day = (dayId % 100L).toInt(),
        )
    }

    suspend fun hasDayEvents(dayId: Long): Boolean {
        return withContext(Dispatchers.IO) {
            eventsDao.hasEvents(dayId)
        }
    }

    suspend fun getDayIdsWithEvents(startDayId: Long, endDayId: Long): Set<Long> {
        return withContext(Dispatchers.IO) {
            val events = eventsDao.getEventsBetweenDays(startDayId, endDayId)
                .map(mapper::mapToCalendarEvent)
            events.flatMap { event ->
                event.expandOccurrences(startDayId, endDayId, calendar)
            }.map { it.dayMillis }.toSet()
        }
    }

    private fun expandEntities(
        entities: List<EventEntity>,
        startDayId: Long,
        endDayId: Long,
    ): List<CalendarEvent> {
        return entities
            .flatMap { entity ->
                mapper.mapToCalendarEvent(entity)
                    .expandOccurrences(startDayId, endDayId, calendar)
            }
            .sortedWith(dayEventComparator)
    }

    private companion object {
        val dayEventComparator = compareBy<CalendarEvent> { it.dayMillis }
            .thenBy { if (it.eventTimeMillis == 0L) 0 else 1 }
            .thenBy { it.eventTimeMillis }
    }
}
