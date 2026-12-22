package com.solo4.calendarreminder.data.mapper

import com.solo4.calendarreminder.data.database.entity.EventEntity
import com.solo4.core.calendar.model.CalendarEvent
import com.solo4.core.calendar.model.ItemColor
import com.solo4.core.calendar.model.RepeatFrequency
import kotlin.test.Test
import kotlin.test.assertEquals

class CalendarEventMapperTest {

    private val mapper = CalendarEventMapper()

    @Test
    fun encodesAndDecodesMultipleRemindersSortedAndDistinct() {
        assertEquals("0,900000,3600000", CalendarEventMapper.encodeReminderOffsets(listOf(3_600_000L, 0L, 900_000L, 0L, -1L)))
        assertEquals(listOf(0L, 900_000L, 3_600_000L), CalendarEventMapper.decodeReminderOffsets("3600000, 0,abc,900000,0,-5"))
        assertEquals(emptyList(), CalendarEventMapper.decodeReminderOffsets(""))
    }

    @Test
    fun mapsMultipleRemindersToEntityAndBack() {
        val event = CalendarEvent(
            eventId = 7,
            dayMillis = 20261222L,
            title = "Event",
            description = "Description",
            eventTimeMillis = 10_000L,
            scheduleBeforeMillis = 900_000L,
            reminderOffsetsMillis = listOf(3_600_000L, 0L, 900_000L),
        )

        val entity = mapper.mapToDayEventRelation(event)
        assertEquals("0,900000,3600000", entity.reminderOffsets)
        assertEquals(0L, entity.scheduleBeforeMillis)

        val restored = mapper.mapToCalendarEvent(entity)
        assertEquals(listOf(0L, 900_000L, 3_600_000L), restored.reminderOffsets)
        assertEquals(listOf(0L, 900_000L, 3_600_000L), restored.reminderOffsetsMillis)
        assertEquals(0L, restored.scheduleBeforeMillis)
    }

    @Test
    fun mapsLegacyEntityWithOnlySingleReminder() {
        val entity = EventEntity(
            id = 3,
            dayId = 20261222L,
            title = "Legacy",
            description = "",
            eventTimeMillis = 10_000L,
            scheduleBeforeMillis = 900_000L,
        )

        val restored = mapper.mapToCalendarEvent(entity)

        assertEquals(listOf(900_000L), restored.reminderOffsets)
        assertEquals(900_000L, restored.scheduleBeforeMillis)
    }

    @Test
    fun mapsRepeatFieldsToEntityAndBack() {
        val event = CalendarEvent(
            eventId = 9,
            dayMillis = 20261222L,
            title = "Weekly",
            description = "",
            eventTimeMillis = 10_000L,
            repeatFrequency = RepeatFrequency.WEEKLY,
            repeatEndDayId = 20270131L,
        )

        val entity = mapper.mapToDayEventRelation(event)
        assertEquals("WEEKLY", entity.repeatFrequency)
        assertEquals(20270131L, entity.repeatEndDayId)

        val restored = mapper.mapToCalendarEvent(entity)
        assertEquals(RepeatFrequency.WEEKLY, restored.repeatFrequency)
        assertEquals(20270131L, restored.repeatEndDayId)

        val unknown = mapper.mapToCalendarEvent(entity.copy(repeatFrequency = "SOMETHING_ELSE"))
        assertEquals(RepeatFrequency.NONE, unknown.repeatFrequency)
    }

    @Test
    fun mapsFavouriteFlagToEntityAndBack() {
        val event = CalendarEvent(
            eventId = 11,
            dayMillis = 20261222L,
            title = "Favourite",
            description = "",
            eventTimeMillis = 10_000L,
            isFavourite = true,
        )

        val entity = mapper.mapToDayEventRelation(event)
        assertEquals(true, entity.isFavourite)
        assertEquals(true, mapper.mapToCalendarEvent(entity).isFavourite)
        assertEquals(false, mapper.mapToCalendarEvent(entity.copy(isFavourite = false)).isFavourite)
    }

    @Test
    fun mapsTagsAndColorToEntityAndBack() {
        val event = CalendarEvent(
            eventId = 12,
            dayMillis = 20261222L,
            title = "Tagged",
            description = "",
            eventTimeMillis = 10_000L,
            tags = listOf("work", "important"),
            color = ItemColor.GREEN,
        )

        val entity = mapper.mapToDayEventRelation(event)
        assertEquals("work,important", entity.tags)
        assertEquals("GREEN", entity.color)

        val restored = mapper.mapToCalendarEvent(entity)
        assertEquals(listOf("work", "important"), restored.tags)
        assertEquals(ItemColor.GREEN, restored.color)

        val unknownColor = mapper.mapToCalendarEvent(entity.copy(color = "UNKNOWN"))
        assertEquals(ItemColor.DEFAULT, unknownColor.color)
    }

    @Test
    fun mapsLegacySerializedEventWithoutOffsetsList() {
        val legacy = CalendarEvent(
            eventId = 5,
            dayMillis = 20261222L,
            title = "Legacy",
            description = "",
            eventTimeMillis = 10_000L,
            scheduleBeforeMillis = 1_800_000L,
        )

        assertEquals(listOf(1_800_000L), legacy.reminderOffsets)
    }
}
