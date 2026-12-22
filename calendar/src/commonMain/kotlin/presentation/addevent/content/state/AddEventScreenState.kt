package com.solo4.calendarreminder.calendar.presentation.addevent.content.state

import com.solo4.core.calendar.model.ItemColor
import com.solo4.core.calendar.model.Millis
import com.solo4.core.calendar.model.RepeatFrequency
import com.solo4.core.mvi.screenstate.ScreenState

data class AddEventScreenState(
    val title: String = "",
    val description: String = "",
    val isDatePickerVisible: Boolean = false,
    val isTimePickerVisible: Boolean = false,
    val selectedDate: String = "Date is not selected",
    val isTimeEnabled: Boolean = true,
    val isNotificationEnabled: Boolean = false,
    val selectedScheduleBeforeMillis: Set<Millis> = setOf(Millis.MINUTES_15),
    val repeatFrequency: RepeatFrequency = RepeatFrequency.NONE,
    val repeatEndDayId: Long? = null,
    val tagsText: String = "",
    val color: ItemColor = ItemColor.DEFAULT,
    val isSaveError: Boolean = false,
) : ScreenState
