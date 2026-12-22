package com.solo4.calendarreminder.calendar.data.repository.search

import com.solo4.calendarreminder.calendar.data.model.NotesHistory
import com.solo4.calendarreminder.calendar.utils.parseTags
import com.solo4.calendarreminder.data.database.dao.EventsDao
import com.solo4.calendarreminder.data.database.dao.NotesDao
import com.solo4.calendarreminder.data.mapper.CalendarEventMapper
import com.solo4.core.calendar.model.CalendarEvent
import com.solo4.core.calendar.model.ItemColor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

data class SearchResults(
    val events: List<CalendarEvent>,
    val notes: List<NotesHistory>,
)

class SearchRepository(
    private val eventsDao: EventsDao,
    private val notesDao: NotesDao,
    private val mapper: CalendarEventMapper,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {

    suspend fun search(query: String): SearchResults {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return SearchResults(emptyList(), emptyList())
        return withContext(ioDispatcher) {
            val events = eventsDao.searchEvents(trimmed, SEARCH_LIMIT)
                .map(mapper::mapToCalendarEvent)
            val notes = notesDao.searchHistory(trimmed, SEARCH_LIMIT).map { entity ->
                NotesHistory(
                    id = entity.id,
                    title = entity.title,
                    text = entity.text,
                    createdAtMillis = entity.createdAtMillis,
                    isCompleted = entity.isCompleted,
                    dayId = entity.dayId,
                    isFavourite = entity.isFavourite,
                    tags = parseTags(entity.tags),
                    color = ItemColor.entries.firstOrNull { it.name == entity.color } ?: ItemColor.DEFAULT,
                )
            }
            SearchResults(events = events, notes = notes)
        }
    }

    private companion object {
        const val SEARCH_LIMIT = 50
    }
}
