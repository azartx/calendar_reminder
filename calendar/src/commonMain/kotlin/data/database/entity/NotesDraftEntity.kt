package com.solo4.calendarreminder.data.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notes_draft_table")
data class NotesDraftEntity(

    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: Int = DRAFT_ID,

    @ColumnInfo(name = "text")
    val text: String,
) {
    companion object {
        const val DRAFT_ID = 1
    }
}
