package com.solo4.calendarreminder.calendar.presentation.addevent.content.state

import com.solo4.core.calendar.model.ItemColor
import com.solo4.core.calendar.model.Millis
import com.solo4.core.calendar.model.RepeatFrequency
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AddEventScreenStateDelegateTest {

    @Test
    fun togglesMultipleReminderOptionsButKeepsAtLeastOne() = runBlocking {
        val delegate = AddEventScreenStateDelegate(
            initialSelectedDate = "22.12.2026 10:00",
            initialScheduleBefore = setOf(Millis.MINUTES_15),
        )

        delegate.handleEvent(AddEventScreenEvent.OnSchedulingFilterChipClicked(Millis.HOUR_1))
        assertEquals(
            setOf(Millis.MINUTES_15, Millis.HOUR_1),
            delegate.screenState.value.selectedScheduleBeforeMillis,
        )

        delegate.handleEvent(AddEventScreenEvent.OnSchedulingFilterChipClicked(Millis.MINUTES_15))
        assertEquals(
            setOf(Millis.HOUR_1),
            delegate.screenState.value.selectedScheduleBeforeMillis,
        )

        // Deselecting the last option is ignored.
        delegate.handleEvent(AddEventScreenEvent.OnSchedulingFilterChipClicked(Millis.HOUR_1))
        assertEquals(setOf(Millis.HOUR_1), delegate.screenState.value.selectedScheduleBeforeMillis)
    }

    @Test
    fun replacesSelectionAndErrorsClear() = runBlocking {
        val delegate = AddEventScreenStateDelegate(
            initialSelectedDate = "22.12.2026 10:00",
            initialScheduleBefore = setOf(Millis.MINUTES_15, Millis.HOUR_1),
            initialNotificationEnabled = true,
        )

        delegate.handleEvent(AddEventScreenEvent.OnSchedulingFilterChipsReplaced(setOf(Millis.AT_TIME)))
        assertEquals(setOf(Millis.AT_TIME), delegate.screenState.value.selectedScheduleBeforeMillis)

        delegate.handleEvent(AddEventScreenEvent.OnSchedulingFilterChipsReplaced(emptySet()))
        assertEquals(setOf(Millis.MINUTES_15), delegate.screenState.value.selectedScheduleBeforeMillis)
    }

    @Test
    fun repeatSelectionClearsEndDateWhenDisabled() = runBlocking {
        val delegate = AddEventScreenStateDelegate(
            initialSelectedDate = "22.12.2026 10:00",
        )

        delegate.handleEvent(AddEventScreenEvent.OnRepeatFrequencySelected(RepeatFrequency.WEEKLY))
        delegate.handleEvent(AddEventScreenEvent.OnRepeatEndDaySelected(20270131L))
        assertEquals(RepeatFrequency.WEEKLY, delegate.screenState.value.repeatFrequency)
        assertEquals(20270131L, delegate.screenState.value.repeatEndDayId)

        delegate.handleEvent(AddEventScreenEvent.OnRepeatFrequencySelected(RepeatFrequency.NONE))
        assertEquals(RepeatFrequency.NONE, delegate.screenState.value.repeatFrequency)
        assertNull(delegate.screenState.value.repeatEndDayId)
    }

    @Test
    fun tagsAndColorAreUpdated() = runBlocking {
        val delegate = AddEventScreenStateDelegate(
            initialSelectedDate = "22.12.2026 10:00",
            initialTags = "old",
        )

        delegate.handleEvent(AddEventScreenEvent.OnTagsChanged("work, home"))
        delegate.handleEvent(AddEventScreenEvent.OnColorSelected(ItemColor.GREEN))

        assertEquals("work, home", delegate.screenState.value.tagsText)
        assertEquals(ItemColor.GREEN, delegate.screenState.value.color)
    }
}
