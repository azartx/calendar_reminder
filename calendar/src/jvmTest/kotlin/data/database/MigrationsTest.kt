package com.solo4.calendarreminder.data.database

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MigrationsTest {

    private lateinit var connection: SQLiteConnection

    @BeforeTest
    fun setUp() {
        connection = BundledSQLiteDriver().open(":memory:")
    }

    @AfterTest
    fun tearDown() {
        connection.close()
    }

    @Test
    fun migration4to5_convertsZeroReminderToNoReminder() {
        connection.execSQL(
            """
            CREATE TABLE events_table (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                day_id INTEGER NOT NULL,
                title TEXT NOT NULL,
                description TEXT NOT NULL,
                event_time_millis INTEGER NOT NULL,
                schedule_before_millis INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        connection.execSQL(
            """
            INSERT INTO events_table (id, day_id, title, description, event_time_millis, schedule_before_millis)
            VALUES
                (1, 20261221, 'Old no reminder', '', 2000, 0),
                (2, 20261221, 'Reminder', '', 2000, 900000),
                (3, 20261221, 'Already migrated', '', 2000, -1)
            """.trimIndent()
        )

        MIGRATION_4_5.migrate(connection)

        assertEquals(-1L, queryLong("SELECT schedule_before_millis FROM events_table WHERE id = 1"))
        assertEquals(900000L, queryLong("SELECT schedule_before_millis FROM events_table WHERE id = 2"))
        assertEquals(-1L, queryLong("SELECT schedule_before_millis FROM events_table WHERE id = 3"))
    }

    @Test
    fun migration5to6_createsSettingsTable() {
        MIGRATION_5_6.migrate(connection)
        MIGRATION_5_6.migrate(connection) // idempotent

        connection.execSQL("INSERT INTO settings_table (`key`, `value`) VALUES ('theme_mode', 'Dark')")

        assertEquals(1L, queryLong("SELECT COUNT(*) FROM settings_table"))
        val statement = connection.prepare("SELECT `value` FROM settings_table WHERE `key` = 'theme_mode'")
        try {
            assertTrue(statement.step())
            assertEquals("Dark", statement.getText(0))
        } finally {
            statement.close()
        }
    }

    @Test
    fun migration6to7_createsTemplatesTable() {
        MIGRATION_6_7.migrate(connection)
        MIGRATION_6_7.migrate(connection) // idempotent

        connection.execSQL(
            """
            INSERT INTO event_templates_table (title, description, schedule_before_millis, created_at_millis)
            VALUES ('Template', 'Description', 900000, 1000)
            """.trimIndent()
        )

        assertEquals(1L, queryLong("SELECT COUNT(*) FROM event_templates_table"))
        val statement = connection.prepare(
            "SELECT schedule_before_millis FROM event_templates_table WHERE title = 'Template'"
        )
        try {
            assertTrue(statement.step())
            assertEquals(900000L, statement.getLong(0))
        } finally {
            statement.close()
        }
    }

    @Test
    fun migration7to8_addsNullableDayIdToNotesHistory() {
        connection.execSQL(
            """
            CREATE TABLE notes_history_table (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                title TEXT NOT NULL,
                text TEXT NOT NULL,
                created_at_millis INTEGER NOT NULL,
                is_completed INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        connection.execSQL(
            "INSERT INTO notes_history_table (title, text, created_at_millis) VALUES ('Note', 'Text', 1000)"
        )

        MIGRATION_7_8.migrate(connection)

        assertEquals(1L, queryLong("SELECT COUNT(*) FROM notes_history_table WHERE day_id IS NULL"))
        connection.execSQL("UPDATE notes_history_table SET day_id = 20261222 WHERE id = 1")
        assertEquals(20261222L, queryLong("SELECT day_id FROM notes_history_table WHERE id = 1"))
    }

    @Test
    fun migration8to9_addsReminderOffsetsAndMigratesLegacyReminder() {
        connection.execSQL(
            """
            CREATE TABLE events_table (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                day_id INTEGER NOT NULL,
                title TEXT NOT NULL,
                description TEXT NOT NULL,
                event_time_millis INTEGER NOT NULL,
                schedule_before_millis INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        connection.execSQL(
            """
            INSERT INTO events_table (id, day_id, title, description, event_time_millis, schedule_before_millis)
            VALUES
                (1, 20261221, 'With reminder', '', 2000, 900000),
                (2, 20261221, 'At time', '', 2000, 0),
                (3, 20261221, 'No reminder', '', 2000, -1)
            """.trimIndent()
        )

        MIGRATION_8_9.migrate(connection)

        assertEquals("900000", queryString("SELECT reminder_offsets FROM events_table WHERE id = 1"))
        assertEquals("0", queryString("SELECT reminder_offsets FROM events_table WHERE id = 2"))
        assertEquals("", queryString("SELECT reminder_offsets FROM events_table WHERE id = 3"))
        connection.execSQL(
            "INSERT INTO events_table (day_id, title, description, event_time_millis) VALUES (20261221, 'New', '', 1000)"
        )
        assertEquals("", queryString("SELECT reminder_offsets FROM events_table WHERE title = 'New'"))
    }

    @Test
    fun migration9to10_addsRepeatColumnsWithDefaults() {
        connection.execSQL(
            """
            CREATE TABLE events_table (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                day_id INTEGER NOT NULL,
                title TEXT NOT NULL,
                description TEXT NOT NULL,
                event_time_millis INTEGER NOT NULL,
                schedule_before_millis INTEGER NOT NULL DEFAULT 0,
                reminder_offsets TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
        connection.execSQL(
            """
            INSERT INTO events_table (id, day_id, title, description, event_time_millis, schedule_before_millis, reminder_offsets)
            VALUES (1, 20261221, 'Existing', '', 2000, 900000, '900000')
            """.trimIndent()
        )

        MIGRATION_9_10.migrate(connection)

        assertEquals("NONE", queryString("SELECT repeat_frequency FROM events_table WHERE id = 1"))
        assertEquals(true, queryIsNull("SELECT repeat_end_day_id FROM events_table WHERE id = 1"))
        connection.execSQL(
            "INSERT INTO events_table (day_id, title, description, event_time_millis, repeat_frequency, repeat_end_day_id) " +
                "VALUES (20261221, 'Repeating', '', 1000, 'DAILY', 20261231)"
        )
        assertEquals("DAILY", queryString("SELECT repeat_frequency FROM events_table WHERE title = 'Repeating'"))
        assertEquals(20261231L, queryLong("SELECT repeat_end_day_id FROM events_table WHERE title = 'Repeating'"))
    }

    @Test
    fun migration10to11_addsFavouriteColumns() {
        connection.execSQL(
            """
            CREATE TABLE events_table (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                day_id INTEGER NOT NULL,
                title TEXT NOT NULL,
                description TEXT NOT NULL,
                event_time_millis INTEGER NOT NULL,
                schedule_before_millis INTEGER NOT NULL DEFAULT 0,
                reminder_offsets TEXT NOT NULL DEFAULT '',
                repeat_frequency TEXT NOT NULL DEFAULT 'NONE',
                repeat_end_day_id INTEGER
            )
            """.trimIndent()
        )
        connection.execSQL(
            """
            CREATE TABLE notes_history_table (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                title TEXT NOT NULL,
                text TEXT NOT NULL,
                created_at_millis INTEGER NOT NULL,
                is_completed INTEGER NOT NULL DEFAULT 0,
                day_id INTEGER
            )
            """.trimIndent()
        )
        connection.execSQL(
            "INSERT INTO events_table (day_id, title, description, event_time_millis) VALUES (20261221, 'Event', '', 1000)"
        )
        connection.execSQL(
            "INSERT INTO notes_history_table (title, text, created_at_millis) VALUES ('Note', 'Text', 1000)"
        )

        MIGRATION_10_11.migrate(connection)

        assertEquals(0L, queryLong("SELECT is_favourite FROM events_table"))
        assertEquals(0L, queryLong("SELECT is_favourite FROM notes_history_table"))
        connection.execSQL("UPDATE events_table SET is_favourite = 1 WHERE id = 1")
        connection.execSQL("UPDATE notes_history_table SET is_favourite = 1 WHERE id = 1")
        assertEquals(1L, queryLong("SELECT is_favourite FROM events_table WHERE id = 1"))
        assertEquals(1L, queryLong("SELECT is_favourite FROM notes_history_table WHERE id = 1"))
    }

    @Test
    fun migration11to12_addsTagsAndColorColumns() {
        connection.execSQL(
            """
            CREATE TABLE events_table (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                day_id INTEGER NOT NULL,
                title TEXT NOT NULL,
                description TEXT NOT NULL,
                event_time_millis INTEGER NOT NULL,
                schedule_before_millis INTEGER NOT NULL DEFAULT 0,
                reminder_offsets TEXT NOT NULL DEFAULT '',
                repeat_frequency TEXT NOT NULL DEFAULT 'NONE',
                repeat_end_day_id INTEGER,
                is_favourite INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        connection.execSQL(
            """
            CREATE TABLE notes_history_table (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                title TEXT NOT NULL,
                text TEXT NOT NULL,
                created_at_millis INTEGER NOT NULL,
                is_completed INTEGER NOT NULL DEFAULT 0,
                day_id INTEGER,
                is_favourite INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        connection.execSQL(
            "INSERT INTO events_table (day_id, title, description, event_time_millis) VALUES (20261221, 'Event', '', 1000)"
        )
        connection.execSQL(
            "INSERT INTO notes_history_table (title, text, created_at_millis) VALUES ('Note', 'Text', 1000)"
        )

        MIGRATION_11_12.migrate(connection)

        assertEquals("", queryString("SELECT tags FROM events_table"))
        assertEquals("DEFAULT", queryString("SELECT color FROM events_table"))
        assertEquals("", queryString("SELECT tags FROM notes_history_table"))
        assertEquals("DEFAULT", queryString("SELECT color FROM notes_history_table"))
    }

    private fun queryIsNull(sql: String): Boolean {
        val statement = connection.prepare(sql)
        return try {
            assertTrue(statement.step())
            statement.isNull(0)
        } finally {
            statement.close()
        }
    }

    private fun queryString(sql: String): String {
        val statement = connection.prepare(sql)
        return try {
            assertTrue(statement.step())
            statement.getText(0)
        } finally {
            statement.close()
        }
    }

    private fun queryLong(sql: String): Long {
        val statement = connection.prepare(sql)
        return try {
            assertTrue(statement.step())
            statement.getLong(0)
        } finally {
            statement.close()
        }
    }
}
