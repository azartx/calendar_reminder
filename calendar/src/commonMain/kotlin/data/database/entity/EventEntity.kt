package com.solo4.calendarreminder.data.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "events_table")
data class EventEntity(

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Int,

    @ColumnInfo(name = "day_id")
    val dayId: Long,

    @ColumnInfo(name = "title")
    val title: String,

    @ColumnInfo(name = "description")
    val description: String,

    @ColumnInfo(name = "event_time_millis")
    val eventTimeMillis: Long,

    @ColumnInfo(name = "schedule_before_millis", defaultValue = "0")
    val scheduleBeforeMillis: Long = -1L,

    @ColumnInfo(name = "reminder_offsets", defaultValue = "''")
    val reminderOffsets: String = "",

    @ColumnInfo(name = "repeat_frequency", defaultValue = "'NONE'")
    val repeatFrequency: String = "NONE",

    @ColumnInfo(name = "repeat_end_day_id")
    val repeatEndDayId: Long? = null,

    @ColumnInfo(name = "is_favourite", defaultValue = "0")
    val isFavourite: Boolean = false,

    @ColumnInfo(name = "tags", defaultValue = "''")
    val tags: String = "",

    @ColumnInfo(name = "color", defaultValue = "'DEFAULT'")
    val color: String = "DEFAULT",
)
