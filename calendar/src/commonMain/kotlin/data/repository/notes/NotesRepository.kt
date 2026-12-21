package com.solo4.calendarreminder.calendar.data.repository.notes

import com.solo4.calendarreminder.calendar.data.model.NotesHistory
import com.solo4.calendarreminder.data.database.dao.NotesDao
import com.solo4.calendarreminder.data.database.entity.NotesDraftEntity
import com.solo4.calendarreminder.data.database.entity.NotesHistoryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

class NotesRepository(
    private val notesDao: NotesDao,
) {

    suspend fun getDraftText(): String {
        return withContext(Dispatchers.IO) {
            notesDao.getDraftText().orEmpty()
        }
    }

    suspend fun saveDraft(text: String) {
        withContext(Dispatchers.IO) {
            notesDao.upsertDraft(NotesDraftEntity(text = text))
        }
    }

    suspend fun getHistoryPage(
        limit: Int,
        offset: Int,
        query: String = "",
        isCompleted: Boolean? = null,
    ): List<NotesHistory> {
        return withContext(Dispatchers.IO) {
            notesDao.getHistoryPage(
                query = query,
                isCompleted = isCompleted,
                limit = limit,
                offset = offset,
            ).map { it.toModel() }
        }
    }

    suspend fun saveToHistory(text: String, createdAtMillis: Long): NotesHistory {
        return withContext(Dispatchers.IO) {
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
        withContext(Dispatchers.IO) {
            notesDao.insertHistoryWithId(
                NotesHistoryEntity(
                    id = note.id,
                    title = note.title,
                    text = note.text,
                    createdAtMillis = note.createdAtMillis,
                    isCompleted = note.isCompleted,
                )
            )
        }
    }

    suspend fun getHistoryById(id: Long): NotesHistory? {
        return withContext(Dispatchers.IO) {
            notesDao.getHistoryById(id)?.toModel()
        }
    }

    suspend fun updateHistory(note: NotesHistory) {
        withContext(Dispatchers.IO) {
            notesDao.updateHistory(
                id = note.id,
                title = note.title,
                text = note.text,
                isCompleted = note.isCompleted,
            )
        }
    }

    suspend fun setHistoryCompleted(id: Long, isCompleted: Boolean) {
        withContext(Dispatchers.IO) {
            notesDao.setHistoryCompleted(id, isCompleted)
        }
    }

    suspend fun deleteHistory(id: Long) {
        withContext(Dispatchers.IO) {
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
        )
    }
}
