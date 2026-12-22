package com.solo4.calendarreminder.calendar.data.repository.notes

import com.solo4.calendarreminder.calendar.data.model.NotesHistory
import com.solo4.calendarreminder.calendar.utils.encodeTags
import com.solo4.calendarreminder.calendar.utils.parseTags
import com.solo4.calendarreminder.data.database.dao.NotesDao
import com.solo4.calendarreminder.data.database.entity.NotesDraftEntity
import com.solo4.calendarreminder.data.database.entity.NotesHistoryEntity
import com.solo4.core.calendar.model.ItemColor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class NotesRepository(
    private val notesDao: NotesDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {

    suspend fun getDraftText(): String {
        return withContext(ioDispatcher) {
            notesDao.getDraftText().orEmpty()
        }
    }

    suspend fun saveDraft(text: String) {
        withContext(ioDispatcher) {
            notesDao.upsertDraft(NotesDraftEntity(text = text))
        }
    }

    suspend fun getHistoryPage(
        limit: Int,
        offset: Int,
        query: String = "",
        isCompleted: Boolean? = null,
    ): List<NotesHistory> {
        return withContext(ioDispatcher) {
            notesDao.getHistoryPage(
                query = query,
                isCompleted = isCompleted,
                limit = limit,
                offset = offset,
            ).map { it.toModel() }
        }
    }

    fun observeHistoryByDay(dayId: Long): Flow<List<NotesHistory>> {
        return notesDao.observeHistoryByDay(dayId).map { entities -> entities.map { it.toModel() } }
    }

    fun observeHistory(
        limit: Int,
        query: String = "",
        isCompleted: Boolean? = null,
    ): Flow<List<NotesHistory>> {
        return notesDao.observeHistoryPage(
            query = query,
            isCompleted = isCompleted,
            limit = limit,
        ).map { entities -> entities.map { it.toModel() } }
    }

    suspend fun saveToHistory(text: String, createdAtMillis: Long): NotesHistory {
        return withContext(ioDispatcher) {
            val entity = NotesHistoryEntity(
                title = historyTitleFrom(text),
                text = text,
                createdAtMillis = createdAtMillis,
                isCompleted = false,
            )
            val id = notesDao.insertHistory(entity)
            entity.copy(id = id).toModel()
        }
    }

    suspend fun restoreToHistory(note: NotesHistory) {
        withContext(ioDispatcher) {
            notesDao.insertHistoryWithId(
                NotesHistoryEntity(
                    id = note.id,
                    title = note.title,
                    text = note.text,
                    createdAtMillis = note.createdAtMillis,
                    isCompleted = note.isCompleted,
                    dayId = note.dayId,
                    isFavourite = note.isFavourite,
                    tags = encodeTags(note.tags),
                    color = note.color.name,
                )
            )
        }
    }

    suspend fun getHistoryById(id: Long): NotesHistory? {
        return withContext(ioDispatcher) {
            notesDao.getHistoryById(id)?.toModel()
        }
    }

    suspend fun updateHistory(note: NotesHistory) {
        withContext(ioDispatcher) {
            notesDao.updateHistory(
                id = note.id,
                title = note.title,
                text = note.text,
                isCompleted = note.isCompleted,
                dayId = note.dayId,
                tags = encodeTags(note.tags),
                color = note.color.name,
            )
        }
    }

    suspend fun setHistoryCompleted(id: Long, isCompleted: Boolean) {
        withContext(ioDispatcher) {
            notesDao.setHistoryCompleted(id, isCompleted)
        }
    }

    suspend fun setHistoryFavourite(id: Long, isFavourite: Boolean) {
        withContext(ioDispatcher) {
            notesDao.setHistoryFavourite(id, isFavourite)
        }
    }

    suspend fun deleteHistory(id: Long) {
        withContext(ioDispatcher) {
            notesDao.deleteHistory(id)
        }
    }

    private fun NotesHistoryEntity.toModel(): NotesHistory {
        return NotesHistory(
            id = id,
            title = title,
            text = text,
            createdAtMillis = createdAtMillis,
            isCompleted = isCompleted,
            dayId = dayId,
            isFavourite = isFavourite,
            tags = parseTags(tags),
            color = ItemColor.entries.firstOrNull { it.name == color } ?: ItemColor.DEFAULT,
        )
    }
}
