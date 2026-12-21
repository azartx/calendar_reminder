package com.solo4.calendarreminder.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.solo4.calendarreminder.data.database.entity.SettingEntity

@Dao
interface SettingsDao {

    @Query("SELECT value FROM settings_table WHERE key = :key")
    suspend fun getValue(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setValue(entity: SettingEntity)
}
