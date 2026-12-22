package com.solo4.calendarreminder.calendar.presentation.addevent.content.state

import com.solo4.core.calendar.model.ItemColor
import com.solo4.core.calendar.model.Millis
import com.solo4.core.calendar.model.RepeatFrequency
import com.solo4.core.mvi.errorscreenstate.ErrorDelegate
import com.solo4.core.mvi.screenstate.ScreenStateDelegate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AddEventScreenStateDelegate(
    initialSelectedDate: String,
    initialTitle: String = "",
    initialDescription: String = "",
    initialTimeEnabled: Boolean = true,
    initialNotificationEnabled: Boolean = false,
    initialScheduleBefore: Set<Millis> = setOf(Millis.MINUTES_15),
    initialRepeatFrequency: RepeatFrequency = RepeatFrequency.NONE,
    initialRepeatEndDayId: Long? = null,
    initialTags: String = "",
    initialColor: ItemColor = ItemColor.DEFAULT,
) : ScreenStateDelegate<AddEventScreenState, AddEventErrorState, AddEventScreenEvent> {

    private val _screenState = MutableStateFlow(
        AddEventScreenState(
            title = initialTitle,
            description = initialDescription,
            selectedDate = initialSelectedDate,
            isTimeEnabled = initialTimeEnabled,
            isNotificationEnabled = initialNotificationEnabled,
            selectedScheduleBeforeMillis = initialScheduleBefore,
            repeatFrequency = initialRepeatFrequency,
            repeatEndDayId = if (initialRepeatFrequency == RepeatFrequency.NONE) null else initialRepeatEndDayId,
            tagsText = initialTags,
            color = initialColor,
        )
    )
    override val screenState: StateFlow<AddEventScreenState> = _screenState.asStateFlow()

    override val errorDelegate: ErrorDelegate<AddEventScreenState, AddEventErrorState> = AddEventErrorDelegate()

    override suspend fun handleEvent(event: AddEventScreenEvent) {
        errorDelegate.clearErrors()
        when (event) {
            is AddEventScreenEvent.OnTitleTextChanged -> onTitleChanged(event.text)
            is AddEventScreenEvent.OnDescriptionTextChanged -> onDescriptionChanged(event.text)
            is AddEventScreenEvent.OnDatePickerButtonPressed -> onDatePickerButtonPressed(event.showOnlyTimePicker)
            is AddEventScreenEvent.OnDatePickerConfirmed -> onDatePickerConfirmed(event.selectedDate, event.showTimePicker)
            is AddEventScreenEvent.OnPickersDismissed -> onPickersDismissed()
            is AddEventScreenEvent.OnDateOnlySelected -> onDateOnlySelected(event.selectedDate)
            is AddEventScreenEvent.OnTimePickerDismissed -> onTimePickerDismissed(event.selectedDate)
            is AddEventScreenEvent.OnTimeEnabledChanged -> onTimeEnabledChanged(event.isEnabled, event.selectedDate)
            is AddEventScreenEvent.OnNotificationEnabledChanged -> onNotificationEnabledChanged(event.isEnabled)
            is AddEventScreenEvent.OnSchedulingFilterChipClicked -> onSchedulingFilterChipClicked(event.millis)
            is AddEventScreenEvent.OnSchedulingFilterChipsReplaced -> onSchedulingFilterChipsReplaced(event.millis)
            is AddEventScreenEvent.OnRepeatFrequencySelected -> onRepeatFrequencySelected(event.frequency)
            is AddEventScreenEvent.OnRepeatEndDaySelected -> onRepeatEndDaySelected(event.dayId)
            is AddEventScreenEvent.OnTagsChanged -> onTagsChanged(event.tagsText)
            is AddEventScreenEvent.OnColorSelected -> onColorSelected(event.color)
            AddEventScreenEvent.OnSaveFailed -> onSaveFailed()
        }
    }

    private suspend fun onTitleChanged(text: String) {
        _screenState.emit(
            _screenState.value.copy(
                title = text,
                isSaveError = false,
            )
        )
    }

    private suspend fun onDescriptionChanged(text: String) {
        _screenState.emit(
            _screenState.value.copy(
                description = text,
                isSaveError = false,
            )
        )
    }

    private suspend fun onDatePickerButtonPressed(showOnlyTimePicker: Boolean) {
        val state = _screenState.value
        _screenState.emit(
            state.copy(
                isDatePickerVisible = !showOnlyTimePicker,
                isTimePickerVisible = showOnlyTimePicker && state.isTimeEnabled
            )
        )
    }

    private fun onDatePickerConfirmed(selectedDate: String, showTimePicker: Boolean) {
        _screenState.tryEmit(
            _screenState.value.copy(
                selectedDate = selectedDate,
                isDatePickerVisible = false,
                isTimePickerVisible = showTimePicker,
            )
        )
    }

    private fun onPickersDismissed() {
        _screenState.tryEmit(
            _screenState.value.copy(
                isDatePickerVisible = false,
                isTimePickerVisible = false,
            )
        )
    }

    private fun onDateOnlySelected(selectedDate: String) {
        _screenState.tryEmit(
            _screenState.value.copy(
                isDatePickerVisible = false,
                isTimePickerVisible = false,
                selectedDate = selectedDate
            )
        )
    }

    private fun onTimePickerDismissed(selectedDate: String) {
        _screenState.tryEmit(
            _screenState.value.copy(
                isDatePickerVisible = false,
                isTimePickerVisible = false,
                selectedDate = selectedDate
            )
        )
    }

    private fun onTimeEnabledChanged(isEnabled: Boolean, selectedDate: String) {
        _screenState.tryEmit(
            _screenState.value.copy(
                isTimeEnabled = isEnabled,
                isNotificationEnabled = if (isEnabled) _screenState.value.isNotificationEnabled else false,
                selectedDate = selectedDate,
                isTimePickerVisible = false
            )
        )
    }

    private fun onNotificationEnabledChanged(isEnabled: Boolean) {
        _screenState.tryEmit(
            _screenState.value.copy(
                isNotificationEnabled = isEnabled,
                isTimeEnabled = if (isEnabled) true else _screenState.value.isTimeEnabled
            )
        )
    }

    private fun onSchedulingFilterChipClicked(millis: Millis) {
        val current = _screenState.value.selectedScheduleBeforeMillis
        val updated = if (millis in current) current - millis else current + millis
        // Keep at least one reminder option selected while notifications are enabled.
        if (updated.isEmpty()) return
        _screenState.tryEmit(
            _screenState.value.copy(
                selectedScheduleBeforeMillis = updated
            )
        )
    }

    private fun onSchedulingFilterChipsReplaced(millis: Set<Millis>) {
        _screenState.tryEmit(
            _screenState.value.copy(
                selectedScheduleBeforeMillis = millis.ifEmpty { setOf(Millis.MINUTES_15) }
            )
        )
    }

    private fun onRepeatFrequencySelected(frequency: RepeatFrequency) {
        _screenState.tryEmit(
            _screenState.value.copy(
                repeatFrequency = frequency,
                repeatEndDayId = if (frequency == RepeatFrequency.NONE) null else _screenState.value.repeatEndDayId,
            )
        )
    }

    private fun onRepeatEndDaySelected(dayId: Long?) {
        _screenState.tryEmit(
            _screenState.value.copy(repeatEndDayId = dayId)
        )
    }

    private fun onTagsChanged(tagsText: String) {
        _screenState.tryEmit(
            _screenState.value.copy(tagsText = tagsText)
        )
    }

    private fun onColorSelected(color: ItemColor) {
        _screenState.tryEmit(
            _screenState.value.copy(color = color)
        )
    }

    private fun onSaveFailed() {
        _screenState.tryEmit(
            _screenState.value.copy(isSaveError = true)
        )
    }
}
