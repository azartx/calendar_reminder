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

    suspend fun getHistoryPage(limit: Int, offset: Int): List<NotesHistory> {
        return withContext(Dispatchers.IO) {
            notesDao.getHistoryPage(limit = limit, offset = offset).map { it.toModel() }
        }
    }

    suspend fun saveToHistory(text: String, createdAtMillis: Long): NotesHistory {
        return withContext(Dispatchers.IO) {
            val entity = NotesHistoryEntity(
                title = historyTitleFrom(text),
                text = text,
                createdAtMillis = createdAtMillis,
            )
            val id = notesDao.insertHistory(entity)
            entity.copy(id = id).toModel()
        }
    }

    private fun NotesHistoryEntity.toModel(): NotesHistory {
        return NotesHistory(
            id = id,
            title = title,
            text = text,
            createdAtMillis = createdAtMillis,
        )
    }
}
