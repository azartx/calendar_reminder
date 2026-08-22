package com.solo4.calendarreminder.data.database

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import com.solo4.calendarreminder.data.database.dao.EventsDao
import com.solo4.calendarreminder.data.database.dao.NotesDao
import com.solo4.calendarreminder.data.database.entity.DayEntity
import com.solo4.calendarreminder.data.database.entity.EventEntity
import com.solo4.calendarreminder.data.database.entity.NotesDraftEntity
import com.solo4.calendarreminder.data.database.entity.NotesHistoryEntity

@Database(
    entities = [
        DayEntity::class,
        EventEntity::class,
        NotesDraftEntity::class,
        NotesHistoryEntity::class,
    ],
    version = 3
)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class CalendarEventsDatabase : RoomDatabase() {
    abstract fun eventsDao(): EventsDao
    abstract fun notesDao(): NotesDao
}

@Suppress("KotlinNoActualForExpect")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<CalendarEventsDatabase> {
    override fun initialize(): CalendarEventsDatabase
}