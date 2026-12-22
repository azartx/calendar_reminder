package com.solo4.calendarreminder.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.solo4.calendarreminder.data.database.entity.EventTemplateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TemplatesDao {

    @Query("SELECT * FROM event_templates_table ORDER BY created_at_millis DESC, id DESC")
    fun observeTemplates(): Flow<List<EventTemplateEntity>>

    @Insert
    suspend fun insertTemplate(entity: EventTemplateEntity): Long

    @Query("DELETE FROM event_templates_table WHERE id = :id")
    suspend fun deleteTemplate(id: Long)
}
