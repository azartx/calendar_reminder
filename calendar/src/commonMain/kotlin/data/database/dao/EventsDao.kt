package com.solo4.calendarreminder.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.solo4.calendarreminder.data.database.entity.DayEntity
import com.solo4.calendarreminder.data.database.entity.DayEventRelation
import com.solo4.calendarreminder.data.database.entity.EventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EventsDao {

    @Transaction
    @Query("SELECT * FROM days_table WHERE id = :dayId")
    suspend fun getDayById(dayId: Long): DayEventRelation?

    @Transaction
    @Query("SELECT * FROM days_table WHERE id = :id")
    suspend fun getDayEventsById(id: Long): List<DayEventRelation>

    @Query("SELECT * FROM days_table")
    suspend fun getAll(): List<DayEntity>

    @Query("SELECT * FROM events_table")
    suspend fun getAllEvents(): List<EventEntity>

    @Query("SELECT * FROM events_table WHERE id = :eventId")
    suspend fun getEventById(eventId: Int): EventEntity?

    @Query(
        """
        SELECT * FROM events_table
        WHERE title LIKE '%' || :query || '%'
           OR description LIKE '%' || :query || '%'
           OR tags LIKE '%' || :query || '%'
        ORDER BY day_id ASC,
                 CASE WHEN event_time_millis = 0 THEN 0 ELSE 1 END,
                 event_time_millis ASC
        LIMIT :limit
        """
    )
    suspend fun searchEvents(query: String, limit: Int): List<EventEntity>

    @Query("SELECT EXISTS(SELECT * FROM days_table WHERE id = :dayId)")
    suspend fun isDayExists(dayId: Long): Boolean

    @Query("SELECT EXISTS(SELECT * FROM events_table WHERE day_id = :dayId)")
    suspend fun hasEvents(dayId: Long): Boolean

    @Query("SELECT DISTINCT day_id FROM events_table WHERE day_id BETWEEN :startDayId AND :endDayId")
    suspend fun getDayIdsWithEvents(startDayId: Long, endDayId: Long): List<Long>

    @Query(
        """
        SELECT * FROM events_table
        WHERE (day_id BETWEEN :startDayId AND :endDayId)
           OR (
               repeat_frequency != 'NONE'
               AND day_id <= :endDayId
               AND (repeat_end_day_id IS NULL OR repeat_end_day_id >= :startDayId)
           )
        ORDER BY day_id ASC,
                 CASE WHEN event_time_millis = 0 THEN 0 ELSE 1 END,
                 event_time_millis ASC
        """
    )
    suspend fun getEventsBetweenDays(startDayId: Long, endDayId: Long): List<EventEntity>

    @Query(
        """
        SELECT * FROM events_table
        WHERE (day_id BETWEEN :startDayId AND :endDayId)
           OR (
               repeat_frequency != 'NONE'
               AND day_id <= :endDayId
               AND (repeat_end_day_id IS NULL OR repeat_end_day_id >= :startDayId)
           )
        ORDER BY day_id ASC,
                 CASE WHEN event_time_millis = 0 THEN 0 ELSE 1 END,
                 event_time_millis ASC
        """
    )
    fun observeEventsBetweenDays(startDayId: Long, endDayId: Long): Flow<List<EventEntity>>

    @Query(
        """
        SELECT * FROM events_table
        WHERE day_id = :dayId
           OR (
               repeat_frequency != 'NONE'
               AND day_id <= :dayId
               AND (repeat_end_day_id IS NULL OR repeat_end_day_id >= :dayId)
           )
        ORDER BY CASE WHEN event_time_millis = 0 THEN 0 ELSE 1 END,
                 event_time_millis ASC
        """
    )
    fun observeDayEvents(dayId: Long): Flow<List<EventEntity>>

    @Insert(entity = DayEntity::class, onConflict = OnConflictStrategy.IGNORE)
    suspend fun setDay(dayEntity: DayEntity)

    @Insert(entity = EventEntity::class, onConflict = OnConflictStrategy.REPLACE)
    suspend fun setEvent(eventEntity: EventEntity): Long

    @Insert(entity = EventEntity::class, onConflict = OnConflictStrategy.REPLACE)
    suspend fun setEvents(eventEntity: List<EventEntity>)

    @Query("UPDATE events_table SET is_favourite = :isFavourite WHERE id = :eventId")
    suspend fun setEventFavourite(eventId: Int, isFavourite: Boolean)

    @Query("DELETE FROM events_table WHERE id = :eventId")
    suspend fun removeEventById(eventId: Int)

    @Query("DELETE FROM events_table")
    suspend fun clearEvents()

    @Query("DELETE FROM days_table")
    suspend fun clearDays()

    @Transaction
    suspend fun setDayEvent(dayEvent: DayEventRelation) {
        if (!isDayExists(dayEvent.day.yearMonthDaySum)) {
            setDay(dayEvent.day)
        }

        setEvents(dayEvent.events)
    }

    @Transaction
    suspend fun setDayEvent(eventEntity: EventEntity): Long {
        if (!isDayExists(eventEntity.dayId)) {
            setDay(DayEntity(eventEntity.dayId))
        }

        return setEvent(eventEntity)
    }
}