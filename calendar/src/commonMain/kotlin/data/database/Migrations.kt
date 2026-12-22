package com.solo4.calendarreminder.data.database

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE events_table ADD COLUMN schedule_before_millis INTEGER NOT NULL DEFAULT 0"
        )
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS notes_draft_table (id INTEGER NOT NULL, text TEXT NOT NULL, PRIMARY KEY(id))"
        )
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS notes_history_table (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                title TEXT NOT NULL,
                text TEXT NOT NULL,
                created_at_millis INTEGER NOT NULL
            )
            """.trimIndent()
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS index_notes_history_table_created_at_millis ON notes_history_table (created_at_millis)"
        )
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE notes_history_table ADD COLUMN is_completed INTEGER NOT NULL DEFAULT 0"
        )
    }
}

/**
 * Reminder semantics changed: -1 now means "no reminder", 0 means "at event time".
 * Existing rows with 0 had no reminder, so migrate them to -1.
 */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "UPDATE events_table SET schedule_before_millis = -1 WHERE schedule_before_millis = 0"
        )
    }
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS settings_table (
                `key` TEXT NOT NULL,
                `value` TEXT NOT NULL,
                PRIMARY KEY(`key`)
            )
            """.trimIndent()
        )
    }
}

val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS event_templates_table (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `title` TEXT NOT NULL,
                `description` TEXT NOT NULL,
                `schedule_before_millis` INTEGER NOT NULL DEFAULT 0,
                `created_at_millis` INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }
}

val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE notes_history_table ADD COLUMN day_id INTEGER")
    }
}

/**
 * Multiple reminders per event: store comma-separated offsets in a new column.
 * Legacy rows with a single enabled reminder populate the new column from
 * schedule_before_millis; disabled reminders (-1) stay empty.
 */
val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE events_table ADD COLUMN reminder_offsets TEXT NOT NULL DEFAULT ''"
        )
        connection.execSQL(
            "UPDATE events_table SET reminder_offsets = CAST(schedule_before_millis AS TEXT) WHERE schedule_before_millis >= 0"
        )
    }
}

/**
 * Recurring events: rule string and optional inclusive end day (YYYYMMDD).
 */
val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE events_table ADD COLUMN repeat_frequency TEXT NOT NULL DEFAULT 'NONE'"
        )
        connection.execSQL(
            "ALTER TABLE events_table ADD COLUMN repeat_end_day_id INTEGER"
        )
    }
}

/**
 * Favourites for events and notes.
 */
val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE events_table ADD COLUMN is_favourite INTEGER NOT NULL DEFAULT 0"
        )
        connection.execSQL(
            "ALTER TABLE notes_history_table ADD COLUMN is_favourite INTEGER NOT NULL DEFAULT 0"
        )
    }
}

/**
 * Tags and colour labels for events and notes.
 */
val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE events_table ADD COLUMN tags TEXT NOT NULL DEFAULT ''"
        )
        connection.execSQL(
            "ALTER TABLE events_table ADD COLUMN color TEXT NOT NULL DEFAULT 'DEFAULT'"
        )
        connection.execSQL(
            "ALTER TABLE notes_history_table ADD COLUMN tags TEXT NOT NULL DEFAULT ''"
        )
        connection.execSQL(
            "ALTER TABLE notes_history_table ADD COLUMN color TEXT NOT NULL DEFAULT 'DEFAULT'"
        )
    }
}
