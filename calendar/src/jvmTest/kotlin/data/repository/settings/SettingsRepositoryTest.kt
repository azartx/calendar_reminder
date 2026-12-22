package com.solo4.calendarreminder.calendar.data.repository.settings

import com.solo4.calendarreminder.calendar.utils.AppLanguage
import com.solo4.calendarreminder.data.database.dao.SettingsDao
import com.solo4.calendarreminder.data.database.entity.SettingEntity
import kotlinx.coroutines.runBlocking
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsRepositoryTest {

    private lateinit var originalLocale: Locale

    @BeforeTest
    fun setUp() {
        originalLocale = Locale.getDefault()
    }

    @AfterTest
    fun tearDown() {
        Locale.setDefault(originalLocale)
    }

    @Test
    fun defaultsWhenNothingStored() = runBlocking {
        val dao = FakeSettingsDao()
        val repository = SettingsRepository(dao)

        repository.load()

        assertEquals(AppSettings(), repository.settings.value)
        assertEquals(AppLanguage.System, repository.settings.value.language)
    }

    @Test
    fun loadRestoresStoredLanguageAndAppliesIt() = runBlocking {
        val dao = FakeSettingsDao().apply {
            values["language"] = AppLanguage.Russian.name
        }
        val repository = SettingsRepository(dao)

        repository.load()

        assertEquals(AppLanguage.Russian, repository.settings.value.language)
        assertEquals("ru", Locale.getDefault().language)
    }

    @Test
    fun setLanguagePersistsAndUpdatesLocale() = runBlocking {
        val dao = FakeSettingsDao()
        val repository = SettingsRepository(dao)
        repository.load()

        repository.setLanguage(AppLanguage.English)

        assertEquals(AppLanguage.English, repository.settings.value.language)
        assertEquals(AppLanguage.English.name, dao.values["language"])
        assertEquals("en", Locale.getDefault().language)

        repository.setLanguage(AppLanguage.Russian)

        assertEquals(AppLanguage.Russian, repository.settings.value.language)
        assertEquals("ru", Locale.getDefault().language)
    }

    private class FakeSettingsDao : SettingsDao {
        val values = mutableMapOf<String, String>()

        override suspend fun getValue(key: String): String? = values[key]

        override suspend fun setValue(entity: SettingEntity) {
            values[entity.key] = entity.value
        }
    }
}
