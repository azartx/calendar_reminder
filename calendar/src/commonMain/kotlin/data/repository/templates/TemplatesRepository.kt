package com.solo4.calendarreminder.calendar.data.repository.templates

import com.solo4.calendarreminder.calendar.data.model.EventTemplate
import com.solo4.calendarreminder.data.database.dao.TemplatesDao
import com.solo4.calendarreminder.data.database.entity.EventTemplateEntity
import com.solo4.core.calendar.CalendarWrapper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TemplatesRepository(
    private val templatesDao: TemplatesDao,
    private val calendar: CalendarWrapper,
) {

    fun observeTemplates(): Flow<List<EventTemplate>> {
        return templatesDao.observeTemplates().map { entities ->
            entities.map { entity ->
                EventTemplate(
                    id = entity.id,
                    title = entity.title,
                    description = entity.description,
                    scheduleBeforeMillis = entity.scheduleBeforeMillis,
                    createdAtMillis = entity.createdAtMillis,
                )
            }
        }
    }

    suspend fun saveTemplate(title: String, description: String, scheduleBeforeMillis: Long): Long {
        if (title.isBlank()) return -1L
        return templatesDao.insertTemplate(
            EventTemplateEntity(
                title = title,
                description = description,
                scheduleBeforeMillis = scheduleBeforeMillis,
                createdAtMillis = calendar.millisNow,
            )
        )
    }

    suspend fun deleteTemplate(id: Long) {
        templatesDao.deleteTemplate(id)
    }
}
