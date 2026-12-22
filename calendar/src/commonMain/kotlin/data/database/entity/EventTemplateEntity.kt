package com.solo4.calendarreminder.data.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "event_templates_table")
data class EventTemplateEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,

    @ColumnInfo(name = "title")
    val title: String,

    @ColumnInfo(name = "description")
    val description: String,

    @ColumnInfo(name = "schedule_before_millis", defaultValue = "0")
    val scheduleBeforeMillis: Long = -1L,

    @ColumnInfo(name = "created_at_millis")
    val createdAtMillis: Long,
)
