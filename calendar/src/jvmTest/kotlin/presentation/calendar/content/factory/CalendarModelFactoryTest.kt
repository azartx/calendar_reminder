package com.solo4.calendarreminder.calendar.presentation.calendar.content.factory

import com.solo4.calendarreminder.calendar.data.repository.settings.SettingsRepository
import com.solo4.calendarreminder.calendar.data.repository.settings.WeekStart
import com.solo4.calendarreminder.data.database.dao.SettingsDao
import com.solo4.calendarreminder.data.database.entity.SettingEntity
import com.solo4.core.calendar.JvmCalendar
import kotlinx.coroutines.runBlocking
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CalendarModelFactoryTest {

    private val calendar = JvmCalendar()

    @Test
    fun mondayStart_december2026() = runBlocking {
        val settingsRepository = SettingsRepository(FakeSettingsDao())
        val factory = CalendarModelFactory(calendar, settingsRepository)

        val model = factory.createMonthModels(2026, 12)

        assertFalse(model.weekStartsOnSunday)
        assertEquals(5, model.rows.size)
        val firstRow = model.rows.first().rowItems
        assertEquals(listOf(30, 1, 2, 3, 4, 5, 6), firstRow.map { it.day })
        assertEquals(11, firstRow.first().month)
        assertEquals(2026, firstRow.first().year)
        val lastRow = model.rows.last().rowItems
        assertEquals(listOf(28, 29, 30, 31, 1, 2, 3), lastRow.map { it.day })
        assertEquals(1, lastRow.last().month)
        assertEquals(2027, lastRow.last().year)
    }

    @Test
    fun sundayStart_december2026() = runBlocking {
        val settingsRepository = SettingsRepository(FakeSettingsDao())
        settingsRepository.setWeekStart(WeekStart.Sunday)
        val factory = CalendarModelFactory(calendar, settingsRepository)

        val model = factory.createMonthModels(2026, 12)

        assertTrue(model.weekStartsOnSunday)
        assertEquals(5, model.rows.size)
        val firstRow = model.rows.first().rowItems
        assertEquals(listOf(29, 30, 1, 2, 3, 4, 5), firstRow.map { it.day })
        assertEquals(11, firstRow.first().month)
        assertEquals(12, firstRow.last().month)
        val lastRow = model.rows.last().rowItems
        assertEquals(listOf(27, 28, 29, 30, 31, 1, 2), lastRow.map { it.day })
        assertEquals(1, lastRow.last().month)
    }

    @Test
    fun monthNameIsCapitalizedInRussian() = runBlocking {
        val originalLocale = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("ru-RU"))
            val factory = CalendarModelFactory(calendar, SettingsRepository(FakeSettingsDao()))

            val model = factory.createMonthModels(2026, 12)

            assertEquals("Декабрь 2026", model.modelFormattedDate)
        } finally {
            Locale.setDefault(originalLocale)
        }
    }

    private class FakeSettingsDao : SettingsDao {
        private val values = mutableMapOf<String, String>()

        override suspend fun getValue(key: String): String? = values[key]

        override suspend fun setValue(entity: SettingEntity) {
            values[entity.key] = entity.value
        }
    }
}
