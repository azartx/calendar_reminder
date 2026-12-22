package com.solo4.calendarreminder.calendar.presentation.addevent.content.state

import com.solo4.core.calendar.model.ItemColor
import com.solo4.core.calendar.model.Millis
import com.solo4.core.calendar.model.RepeatFrequency
import com.solo4.core.mvi.screenevent.ScreenEvent

sealed interface AddEventScreenEvent : ScreenEvent<AddEventScreenState> {

    data class OnTitleTextChanged(val text: String) : AddEventScreenEvent
    data class OnDescriptionTextChanged(val text: String) : AddEventScreenEvent
    data class OnDatePickerButtonPressed(val showOnlyTimePicker: Boolean) : AddEventScreenEvent
    data class OnDatePickerConfirmed(val selectedDate: String, val showTimePicker: Boolean) : AddEventScreenEvent
    data object OnPickersDismissed : AddEventScreenEvent
    data class OnDateOnlySelected(val selectedDate: String) : AddEventScreenEvent
    data class OnTimePickerDismissed(val selectedDate: String) : AddEventScreenEvent
    data class OnTimeEnabledChanged(val isEnabled: Boolean, val selectedDate: String) : AddEventScreenEvent
    data class OnNotificationEnabledChanged(val isEnabled: Boolean) : AddEventScreenEvent
    data class OnSchedulingFilterChipClicked(val millis: Millis) : AddEventScreenEvent
    data class OnSchedulingFilterChipsReplaced(val millis: Set<Millis>) : AddEventScreenEvent
    data class OnRepeatFrequencySelected(val frequency: RepeatFrequency) : AddEventScreenEvent
    data class OnRepeatEndDaySelected(val dayId: Long?) : AddEventScreenEvent
    data class OnTagsChanged(val tagsText: String) : AddEventScreenEvent
    data class OnColorSelected(val color: ItemColor) : AddEventScreenEvent
    data object OnSaveFailed : AddEventScreenEvent
}
