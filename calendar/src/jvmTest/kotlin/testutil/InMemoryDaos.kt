package testutil

import com.solo4.calendarreminder.data.database.dao.EventsDao
import com.solo4.calendarreminder.data.database.dao.NotesDao
import com.solo4.calendarreminder.data.database.dao.SettingsDao
import com.solo4.calendarreminder.data.database.entity.DayEntity
import com.solo4.calendarreminder.data.database.entity.DayEventRelation
import com.solo4.calendarreminder.data.database.entity.EventEntity
import com.solo4.calendarreminder.data.database.entity.NotesDraftEntity
import com.solo4.calendarreminder.data.database.entity.NotesHistoryEntity
import com.solo4.calendarreminder.data.database.entity.SettingEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class InMemoryEventsDao : EventsDao {

    private val days = linkedSetOf<Long>()
    private val events = mutableListOf<EventEntity>()
    private var nextEventId = 1

    override suspend fun getDayById(dayId: Long): DayEventRelation? {
        if (dayId !in days) return null
        return DayEventRelation(
            day = DayEntity(dayId),
            events = events.filter { it.dayId == dayId }.sortedForDay(),
        )
    }

    override suspend fun getDayEventsById(id: Long): List<DayEventRelation> = emptyList()

    override suspend fun getAll(): List<DayEntity> = days.map(::DayEntity)

    override suspend fun getAllEvents(): List<EventEntity> = events.toList()

    override suspend fun getEventById(eventId: Int): EventEntity? = events.firstOrNull { it.id == eventId }

    override suspend fun searchEvents(query: String, limit: Int): List<EventEntity> {
        return events
            .filter {
                it.title.contains(query, ignoreCase = true) ||
                    it.description.contains(query, ignoreCase = true)
            }
            .sortedWith(compareBy<EventEntity> { it.dayId }.thenBy { if (it.eventTimeMillis == 0L) 0 else 1 }.thenBy { it.eventTimeMillis })
            .take(limit)
    }

    override suspend fun isDayExists(dayId: Long): Boolean = dayId in days

    override suspend fun hasEvents(dayId: Long): Boolean = events.any { it.dayId == dayId }

    override suspend fun getDayIdsWithEvents(startDayId: Long, endDayId: Long): List<Long> {
        return events.filter { it.dayId in startDayId..endDayId }.map { it.dayId }.distinct()
    }

    override suspend fun getEventsBetweenDays(startDayId: Long, endDayId: Long): List<EventEntity> {
        return eventsInRange(startDayId, endDayId)
    }

    override fun observeEventsBetweenDays(startDayId: Long, endDayId: Long): Flow<List<EventEntity>> {
        return flowOf(eventsInRange(startDayId, endDayId))
    }

    override fun observeDayEvents(dayId: Long): Flow<List<EventEntity>> {
        return flowOf(eventsForDay(dayId))
    }

    private fun eventsInRange(startDayId: Long, endDayId: Long): List<EventEntity> {
        return events
            .filter { entity -> matchesRange(entity, startDayId, endDayId) }
            .sortedWith(compareBy<EventEntity> { it.dayId }.thenBy { if (it.eventTimeMillis == 0L) 0 else 1 }.thenBy { it.eventTimeMillis })
    }

    private fun eventsForDay(dayId: Long): List<EventEntity> {
        return events
            .filter { entity -> matchesRange(entity, dayId, dayId) }
            .sortedForDay()
    }

    private fun matchesRange(entity: EventEntity, startDayId: Long, endDayId: Long): Boolean {
        if (entity.dayId in startDayId..endDayId) return true
        if (entity.repeatFrequency == "NONE") return false
        if (entity.dayId > endDayId) return false
        val end = entity.repeatEndDayId
        return end == null || end >= startDayId
    }

    override suspend fun setDay(dayEntity: DayEntity) {
        days.add(dayEntity.yearMonthDaySum)
    }

    override suspend fun setEvent(eventEntity: EventEntity): Long {
        val id = if (eventEntity.id == 0) nextEventId++ else eventEntity.id
        if (id >= nextEventId) nextEventId = id + 1
        val stored = eventEntity.copy(id = id)
        events.removeAll { it.id == id }
        events.add(stored)
        return id.toLong()
    }

    override suspend fun setEvents(eventEntity: List<EventEntity>) {
        eventEntity.forEach { setEvent(it) }
    }

    override suspend fun setEventFavourite(eventId: Int, isFavourite: Boolean) {
        val index = events.indexOfFirst { it.id == eventId }
        if (index >= 0) events[index] = events[index].copy(isFavourite = isFavourite)
    }

    override suspend fun removeEventById(eventId: Int) {
        events.removeAll { it.id == eventId }
    }

    override suspend fun clearEvents() {
        events.clear()
    }

    override suspend fun clearDays() {
        days.clear()
    }

    private fun List<EventEntity>.sortedForDay(): List<EventEntity> =
        sortedWith(compareBy<EventEntity> { if (it.eventTimeMillis == 0L) 0 else 1 }.thenBy { it.eventTimeMillis })
}

class InMemoryNotesDao : NotesDao {

    private val drafts = mutableMapOf<Int, String>()
    private val history = mutableListOf<NotesHistoryEntity>()
    private var nextHistoryId = 1L

    override suspend fun getDraftText(id: Int): String? = drafts[id]

    override suspend fun upsertDraft(draft: NotesDraftEntity) {
        drafts[draft.id] = draft.text
    }

    override suspend fun getHistoryPage(
        query: String,
        isCompleted: Boolean?,
        limit: Int,
        offset: Int,
    ): List<NotesHistoryEntity> {
        return history
            .filterBy(query, isCompleted)
            .sortedWith(compareByDescending<NotesHistoryEntity> { it.createdAtMillis }.thenByDescending { it.id })
            .drop(offset)
            .take(limit)
    }

    override fun observeHistoryPage(
        query: String,
        isCompleted: Boolean?,
        limit: Int,
    ): Flow<List<NotesHistoryEntity>> {
        return flowOf(
            history
                .filterBy(query, isCompleted)
                .sortedWith(compareByDescending<NotesHistoryEntity> { it.createdAtMillis }.thenByDescending { it.id })
                .take(limit)
        )
    }

    override suspend fun insertHistory(entity: NotesHistoryEntity): Long {
        val id = if (entity.id == 0L) nextHistoryId++ else entity.id
        if (id >= nextHistoryId) nextHistoryId = id + 1
        val stored = entity.copy(id = id)
        history.removeAll { it.id == id }
        history.add(stored)
        return id
    }

    override suspend fun insertHistoryWithId(entity: NotesHistoryEntity): Long = insertHistory(entity)

    override suspend fun getHistoryById(id: Long): NotesHistoryEntity? = history.firstOrNull { it.id == id }

    override suspend fun getAllHistory(): List<NotesHistoryEntity> {
        return history.sortedWith(compareByDescending<NotesHistoryEntity> { it.createdAtMillis }.thenByDescending { it.id })
    }

    override suspend fun searchHistory(query: String, limit: Int): List<NotesHistoryEntity> {
        return history
            .filter { it.title.contains(query, ignoreCase = true) || it.text.contains(query, ignoreCase = true) }
            .sortedWith(compareByDescending<NotesHistoryEntity> { it.createdAtMillis }.thenByDescending { it.id })
            .take(limit)
    }

    override suspend fun updateHistory(
        id: Long,
        title: String,
        text: String,
        isCompleted: Boolean,
        dayId: Long?,
        tags: String,
        color: String,
    ) {
        val index = history.indexOfFirst { it.id == id }
        if (index >= 0) {
            history[index] = history[index].copy(
                title = title,
                text = text,
                isCompleted = isCompleted,
                dayId = dayId,
                tags = tags,
                color = color,
            )
        }
    }

    override fun observeHistoryByDay(dayId: Long): Flow<List<NotesHistoryEntity>> {
        return flowOf(
            history
                .filter { it.dayId == dayId }
                .sortedWith(compareByDescending<NotesHistoryEntity> { it.createdAtMillis }.thenByDescending { it.id })
        )
    }

    override suspend fun setHistoryCompleted(id: Long, isCompleted: Boolean) {
        val index = history.indexOfFirst { it.id == id }
        if (index >= 0) history[index] = history[index].copy(isCompleted = isCompleted)
    }

    override suspend fun setHistoryFavourite(id: Long, isFavourite: Boolean) {
        val index = history.indexOfFirst { it.id == id }
        if (index >= 0) history[index] = history[index].copy(isFavourite = isFavourite)
    }

    override suspend fun deleteHistory(id: Long) {
        history.removeAll { it.id == id }
    }

    override suspend fun clearHistory() {
        history.clear()
    }

    override suspend fun clearDraft() {
        drafts.clear()
    }

    private fun List<NotesHistoryEntity>.filterBy(
        query: String,
        isCompleted: Boolean?,
    ): List<NotesHistoryEntity> {
        return filter { entity ->
            val matchesQuery = query.isEmpty() ||
                entity.title.contains(query, ignoreCase = true) ||
                entity.text.contains(query, ignoreCase = true)
            val matchesCompleted = isCompleted == null || entity.isCompleted == isCompleted
            matchesQuery && matchesCompleted
        }
    }
}

class InMemorySettingsDao : SettingsDao {
    val values = mutableMapOf<String, String>()

    override suspend fun getValue(key: String): String? = values[key]

    override suspend fun setValue(entity: SettingEntity) {
        values[entity.key] = entity.value
    }
}
