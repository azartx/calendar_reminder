package com.solo4.calendarreminder.data.database

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import com.solo4.calendarreminder.data.database.dao.EventsDao
import com.solo4.calendarreminder.data.database.dao.NotesDao
import com.solo4.calendarreminder.data.database.dao.SettingsDao
import com.solo4.calendarreminder.data.database.dao.TemplatesDao
import com.solo4.calendarreminder.data.database.entity.DayEntity
import com.solo4.calendarreminder.data.database.entity.EventEntity
import com.solo4.calendarreminder.data.database.entity.EventTemplateEntity
import com.solo4.calendarreminder.data.database.entity.NotesDraftEntity
import com.solo4.calendarreminder.data.database.entity.NotesHistoryEntity
import com.solo4.calendarreminder.data.database.entity.SettingEntity

@Database(
    entities = [
        DayEntity::class,
        EventEntity::class,
        NotesDraftEntity::class,
        NotesHistoryEntity::class,
        SettingEntity::class,
        EventTemplateEntity::class,
    ],
    version = 12
)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class CalendarEventsDatabase : RoomDatabase() {
    abstract fun eventsDao(): EventsDao
    abstract fun notesDao(): NotesDao
    abstract fun settingsDao(): SettingsDao
    abstract fun templatesDao(): TemplatesDao
}

@Suppress("KotlinNoActualForExpect")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<CalendarEventsDatabase> {
    override fun initialize(): CalendarEventsDatabase
}