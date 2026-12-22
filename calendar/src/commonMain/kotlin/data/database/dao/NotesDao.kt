package com.solo4.calendarreminder.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.solo4.calendarreminder.data.database.entity.NotesDraftEntity
import com.solo4.calendarreminder.data.database.entity.NotesHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NotesDao {

    @Query("SELECT text FROM notes_draft_table WHERE id = :id")
    suspend fun getDraftText(id: Int = NotesDraftEntity.DRAFT_ID): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDraft(draft: NotesDraftEntity)

    @Query(
        """
        SELECT * FROM notes_history_table
        WHERE (:query = '' OR title LIKE '%' || :query || '%' OR text LIKE '%' || :query || '%' OR tags LIKE '%' || :query || '%')
          AND (:isCompleted IS NULL OR is_completed = :isCompleted)
        ORDER BY created_at_millis DESC, id DESC
        LIMIT :limit OFFSET :offset
        """
    )
    suspend fun getHistoryPage(
        query: String,
        isCompleted: Boolean?,
        limit: Int,
        offset: Int,
    ): List<NotesHistoryEntity>

    @Query(
        """
        SELECT * FROM notes_history_table
        WHERE (:query = '' OR title LIKE '%' || :query || '%' OR text LIKE '%' || :query || '%' OR tags LIKE '%' || :query || '%')
          AND (:isCompleted IS NULL OR is_completed = :isCompleted)
        ORDER BY created_at_millis DESC, id DESC
        LIMIT :limit OFFSET 0
        """
    )
    fun observeHistoryPage(
        query: String,
        isCompleted: Boolean?,
        limit: Int,
    ): Flow<List<NotesHistoryEntity>>

    @Insert
    suspend fun insertHistory(entity: NotesHistoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistoryWithId(entity: NotesHistoryEntity): Long

    @Query("SELECT * FROM notes_history_table WHERE id = :id")
    suspend fun getHistoryById(id: Long): NotesHistoryEntity?

    @Query("SELECT * FROM notes_history_table ORDER BY created_at_millis DESC, id DESC")
    suspend fun getAllHistory(): List<NotesHistoryEntity>

    @Query(
        """
        SELECT * FROM notes_history_table
        WHERE title LIKE '%' || :query || '%'
           OR text LIKE '%' || :query || '%'
           OR tags LIKE '%' || :query || '%'
        ORDER BY created_at_millis DESC, id DESC
        LIMIT :limit
        """
    )
    suspend fun searchHistory(query: String, limit: Int): List<NotesHistoryEntity>

    @Query(
        """
        UPDATE notes_history_table
        SET title = :title,
            text = :text,
            is_completed = :isCompleted,
            day_id = :dayId,
            tags = :tags,
            color = :color
        WHERE id = :id
        """
    )
    suspend fun updateHistory(
        id: Long,
        title: String,
        text: String,
        isCompleted: Boolean,
        dayId: Long?,
        tags: String = "",
        color: String = "DEFAULT",
    )

    @Query("SELECT * FROM notes_history_table WHERE day_id = :dayId ORDER BY created_at_millis DESC, id DESC")
    fun observeHistoryByDay(dayId: Long): Flow<List<NotesHistoryEntity>>

    @Query("UPDATE notes_history_table SET is_completed = :isCompleted WHERE id = :id")
    suspend fun setHistoryCompleted(id: Long, isCompleted: Boolean)

    @Query("UPDATE notes_history_table SET is_favourite = :isFavourite WHERE id = :id")
    suspend fun setHistoryFavourite(id: Long, isFavourite: Boolean)

    @Query("DELETE FROM notes_history_table WHERE id = :id")
    suspend fun deleteHistory(id: Long)

    @Query("DELETE FROM notes_history_table")
    suspend fun clearHistory()

    @Query("DELETE FROM notes_draft_table")
    suspend fun clearDraft()
}
