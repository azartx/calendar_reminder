package com.solo4.calendarreminder.calendar.presentation.addevent.content

import androidx.compose.material3.DatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TimePickerState
import com.solo4.calendarreminder.calendar.data.model.EventTemplate
import com.solo4.calendarreminder.calendar.data.repository.addevent.AddEventRepository
import com.solo4.calendarreminder.calendar.data.repository.settings.SettingsRepository
import com.solo4.calendarreminder.calendar.data.repository.templates.TemplatesRepository
import com.solo4.calendarreminder.calendar.domain.QuickInputParser
import com.solo4.calendarreminder.calendar.presentation.addevent.content.state.AddEventErrorState
import com.solo4.calendarreminder.calendar.presentation.addevent.content.state.AddEventScreenEvent
import com.solo4.calendarreminder.calendar.presentation.addevent.content.state.AddEventScreenState
import com.solo4.calendarreminder.calendar.presentation.addevent.content.state.AddEventScreenStateDelegate
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.DATE_PATTERN
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.formatDateIdToDayMillis
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.getFormattedDateId
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.removeTimezoneOffset
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.toDateByPattern
import com.solo4.calendarreminder.calendar.utils.getDefaultLocale
import com.solo4.calendarreminder.calendar.utils.parseTags
import com.solo4.calendarreminder.calendar.utils.refreshHomeWidgets
import com.solo4.core.calendar.CalendarWrapper
import com.solo4.core.calendar.getDateFormatter
import com.solo4.core.calendar.model.CalendarEvent
import com.solo4.core.calendar.model.ItemColor
import com.solo4.core.calendar.model.Millis
import com.solo4.core.calendar.model.RepeatFrequency
import com.solo4.core.calendar.recurrence.RecurrenceCalculator
import com.solo4.core.mvi.screenstate.ScreenStateDelegate
import com.solo4.core.mvi.decompose.ViewModel
import com.solo4.core.permissions.Notifications
import com.solo4.core.permissions.PermissionHandlerProvider
import com.solo4.domain.eventmanager.EventsNotificationManager
import com.solo4.domain.eventmanager.MAX_REMINDERS_PER_EVENT
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class InitialSelection(
    val dayStartMillis: Long,
    val hour: Int,
    val minute: Int,
    val formattedDate: String,
    val isTimeEnabled: Boolean = true,
    val isNotificationEnabled: Boolean = false,
    val scheduleBefore: Set<Millis> = setOf(Millis.MINUTES_15),
    val repeatFrequency: RepeatFrequency = RepeatFrequency.NONE,
    val repeatEndDayId: Long? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
class AddEventViewModel(
    private val addEventRepository: AddEventRepository,
    private val calendar: CalendarWrapper,
    private val eventsNotificationManager: EventsNotificationManager,
    private val concreteDay: Long?,
    private val settingsRepository: SettingsRepository,
    private val templatesRepository: TemplatesRepository,
    private val editingEvent: CalendarEvent? = null,
    private val initialTitle: String? = null,
    private val initialDescription: String? = null,
    private val initialSelection: InitialSelection = computeInitialSelection(
        calendar = calendar,
        concreteDay = concreteDay,
        editingEvent = editingEvent,
        defaultReminder = settingsRepository.settings.value.defaultReminder,
    ),
) : ViewModel(),
    ScreenStateDelegate<AddEventScreenState, AddEventErrorState, AddEventScreenEvent> by AddEventScreenStateDelegate(
        initialSelectedDate = initialSelection.formattedDate,
        initialTitle = editingEvent?.title ?: initialTitle.orEmpty(),
        initialDescription = editingEvent?.description ?: initialDescription.orEmpty(),
        initialTimeEnabled = initialSelection.isTimeEnabled,
        initialNotificationEnabled = initialSelection.isNotificationEnabled,
        initialScheduleBefore = initialSelection.scheduleBefore,
        initialRepeatFrequency = initialSelection.repeatFrequency,
        initialRepeatEndDayId = initialSelection.repeatEndDayId,
        initialTags = editingEvent?.tags?.joinToString(", ").orEmpty(),
        initialColor = editingEvent?.color ?: ItemColor.DEFAULT,
    ) {

    val isEditMode: Boolean = editingEvent != null

    val templates = templatesRepository.observeTemplates()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val scheduleBeforeMillis = Millis.entries
        .filter { it != Millis.NONE }
        .sortedBy { it.millis }

    private var confirmedDayStartMillis: Long = initialSelection.dayStartMillis
    private var confirmedHour: Int = initialSelection.hour
    private var confirmedMinute: Int = initialSelection.minute

    private val _datePickerState = MutableStateFlow(
        DatePickerState(
            getDefaultLocale(),
            initialSelectedDateMillis = calendar.toDatePickerMillis(initialSelection.dayStartMillis)
        )
    )
    val datePickerState = _datePickerState.asStateFlow()

    private val _timePickerState = MutableStateFlow(
        TimePickerState(initialSelection.hour, initialSelection.minute, true)
    )
    val timePickerState = _timePickerState.asStateFlow()

    private val _repeatEndDatePickerState = MutableStateFlow(
        DatePickerState(
            getDefaultLocale(),
            initialSelectedDateMillis = initialSelection.repeatEndDayId?.let { dayId ->
                calendar.toDatePickerMillis(calendar.formatDateIdToDayMillis(dayId))
            },
        )
    )
    val repeatEndDatePickerState = _repeatEndDatePickerState.asStateFlow()

    private val _navigationState = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val navigationState = _navigationState.asSharedFlow()

    fun onTitleTextFieldChanged(value: String) {
        viewModelScope.launch {
            handleEvent(AddEventScreenEvent.OnTitleTextChanged(value))
        }
    }

    fun onDescriptionTextFieldChanged(value: String) {
        viewModelScope.launch {
            handleEvent(AddEventScreenEvent.OnDescriptionTextChanged(value))
        }
    }

    fun onDatePickerButtonPressed() {
        viewModelScope.launch {
            handleEvent(AddEventScreenEvent.OnDatePickerButtonPressed(showOnlyTimePicker = false))
        }
    }

    fun onDatePickerConfirmed() {
        viewModelScope.launch {
            confirmedDayStartMillis = getDateFromPicker()
            val isTimeEnabled = screenState.value.isTimeEnabled
            handleEvent(
                AddEventScreenEvent.OnDatePickerConfirmed(
                    selectedDate = formattedSelectedDate(isTimeEnabled),
                    showTimePicker = isTimeEnabled,
                )
            )
        }
    }

    fun onDatePickerCancelled() {
        viewModelScope.launch {
            _datePickerState.value.selectedDateMillis =
                calendar.toDatePickerMillis(confirmedDayStartMillis)
            handleEvent(AddEventScreenEvent.OnPickersDismissed)
        }
    }

    fun onTimePickerConfirmed() {
        viewModelScope.launch {
            confirmedHour = _timePickerState.value.hour
            confirmedMinute = _timePickerState.value.minute
            handleEvent(
                AddEventScreenEvent.OnTimePickerDismissed(
                    selectedDate = formattedSelectedDate(isTimeEnabled = true)
                )
            )
        }
    }

    fun onTimePickerCancelled() {
        viewModelScope.launch {
            _timePickerState.value = TimePickerState(confirmedHour, confirmedMinute, true)
            handleEvent(AddEventScreenEvent.OnPickersDismissed)
        }
    }

    fun onTimeEnabledChanged(isEnabled: Boolean) {
        viewModelScope.launch {
            handleEvent(
                AddEventScreenEvent.OnTimeEnabledChanged(
                    isEnabled = isEnabled,
                    selectedDate = formattedSelectedDate(isTimeEnabled = isEnabled)
                )
            )
        }
    }

    fun onNotificationEnabledChanged(isEnabled: Boolean) {
        viewModelScope.launch {
            if (isEnabled) {
                val permissionHandler = PermissionHandlerProvider.handler
                if (permissionHandler != null && !permissionHandler.hasPermission(Notifications)) {
                    val granted = permissionHandler.askPermission(Notifications)
                    if (!granted) return@launch
                }
            }
            if (isEnabled && !screenState.value.isTimeEnabled) {
                handleEvent(
                    AddEventScreenEvent.OnTimeEnabledChanged(
                        isEnabled = true,
                        selectedDate = formattedSelectedDate(isTimeEnabled = true)
                    )
                )
            }
            handleEvent(AddEventScreenEvent.OnNotificationEnabledChanged(isEnabled))
        }
    }

    fun onTagsChanged(tagsText: String) {
        viewModelScope.launch {
            handleEvent(AddEventScreenEvent.OnTagsChanged(tagsText))
        }
    }

    fun onColorSelected(color: ItemColor) {
        viewModelScope.launch {
            handleEvent(AddEventScreenEvent.OnColorSelected(color))
        }
    }

    fun onSchedulingFilterChipClicked(millis: Millis) {
        viewModelScope.launch {
            handleEvent(AddEventScreenEvent.OnSchedulingFilterChipClicked(millis))
        }
    }

    fun onRepeatFrequencySelected(frequency: RepeatFrequency) {
        viewModelScope.launch {
            if (frequency == RepeatFrequency.NONE) {
                _repeatEndDatePickerState.value.selectedDateMillis = null
            }
            handleEvent(AddEventScreenEvent.OnRepeatFrequencySelected(frequency))
        }
    }

    fun onRepeatEndDateConfirmed() {
        viewModelScope.launch {
            val selectedMillis = _repeatEndDatePickerState.value.selectedDateMillis ?: return@launch
            val localDayStart = calendar.removeTimezoneOffset(selectedMillis)
            val dayId = getFormattedDateId(
                day = calendar.dayOfMonthOf(localDayStart),
                month = calendar.monthOf(localDayStart),
                year = calendar.yearOf(localDayStart),
            )
            handleEvent(AddEventScreenEvent.OnRepeatEndDaySelected(dayId))
        }
    }

    fun onRepeatEndDateCleared() {
        viewModelScope.launch {
            _repeatEndDatePickerState.value.selectedDateMillis = null
            handleEvent(AddEventScreenEvent.OnRepeatEndDaySelected(null))
        }
    }

    fun onQuickInputApplied(text: String): Boolean {
        val now = calendar.millisNow
        val year = calendar.yearOf(now)
        val month = calendar.monthOf(now)
        val day = calendar.dayOfMonthOf(now)
        val parsed = QuickInputParser.parse(text, year, month, day) ?: return false
        val todayDayId = RecurrenceCalculator.dayIdOf(year, month, day)
        val targetDayId = RecurrenceCalculator.epochDayToDayId(
            RecurrenceCalculator.dayIdToEpochDay(todayDayId) + parsed.dayOffset
        )
        val targetDayStart = calendar.formatDateIdToDayMillis(targetDayId)
        viewModelScope.launch {
            handleEvent(AddEventScreenEvent.OnTitleTextChanged(parsed.title))
            confirmedDayStartMillis = targetDayStart
            _datePickerState.value.selectedDateMillis = calendar.toDatePickerMillis(targetDayStart)
            if (parsed.hour != null) {
                _timePickerState.value = TimePickerState(parsed.hour, parsed.minute, true)
                confirmedHour = parsed.hour
                confirmedMinute = parsed.minute
                val formatted = (targetDayStart + parsed.hour * Millis.HOUR_1.millis +
                    parsed.minute * (Millis.HOUR_1.millis / 60)).toDateByPattern()
                handleEvent(
                    AddEventScreenEvent.OnTimeEnabledChanged(
                        isEnabled = true,
                        selectedDate = formatted,
                    )
                )
            } else {
                handleEvent(
                    AddEventScreenEvent.OnDatePickerConfirmed(
                        selectedDate = formattedSelectedDate(screenState.value.isTimeEnabled),
                        showTimePicker = false,
                    )
                )
            }
        }
        return true
    }

    fun onTemplateSelected(template: EventTemplate) {
        viewModelScope.launch {
            handleEvent(AddEventScreenEvent.OnTitleTextChanged(template.title))
            handleEvent(AddEventScreenEvent.OnDescriptionTextChanged(template.description))
            val reminder = Millis.entries.firstOrNull {
                it != Millis.NONE && it.millis == template.scheduleBeforeMillis
            }
            if (reminder != null) {
                handleEvent(AddEventScreenEvent.OnSchedulingFilterChipsReplaced(setOf(reminder)))
                onNotificationEnabledChanged(true)
            } else {
                handleEvent(AddEventScreenEvent.OnNotificationEnabledChanged(false))
            }
        }
    }

    fun onTemplateDeleteClicked(id: Long) {
        viewModelScope.launch {
            templatesRepository.deleteTemplate(id)
        }
    }

    fun onSubmitButtonClicked() {
        viewModelScope.launch {
            val data = screenState.value
            if (!errorDelegate.isScreenStateValid(data)) return@launch

            val eventDate = getDateFromPicker()
            val startDayId = calendar.formattedDayIdOf(eventDate)
            val repeatFrequency = data.repeatFrequency
            val repeatEndDayId = data.repeatEndDayId
            if (repeatFrequency != RepeatFrequency.NONE &&
                repeatEndDayId != null &&
                repeatEndDayId < startDayId
            ) {
                errorDelegate.updateError { it.copy(isRepeatEndValid = false) }
                return@launch
            }
            val eventTimeMillis = if (data.isTimeEnabled) {
                eventDate + _timePickerState.value.millis
            } else {
                0L
            }
            val shouldNotify = data.isNotificationEnabled && data.isTimeEnabled
            val reminderOffsets = if (shouldNotify) {
                data.selectedScheduleBeforeMillis
                    .map { it.millis }
                    .filter { it >= 0L }
                    .distinct()
                    .sorted()
                    .take(MAX_REMINDERS_PER_EVENT)
            } else {
                emptyList()
            }
            val scheduleBeforeMillis = reminderOffsets.firstOrNull() ?: Millis.NONE.millis
            val event = CalendarEvent(
                eventId = editingEvent?.eventId ?: 0,
                dayMillis = startDayId,
                title = data.title,
                description = data.description,
                eventTimeMillis = eventTimeMillis,
                scheduleBeforeMillis = scheduleBeforeMillis,
                reminderOffsetsMillis = reminderOffsets,
                repeatFrequency = repeatFrequency,
                repeatEndDayId = if (repeatFrequency == RepeatFrequency.NONE) null else repeatEndDayId,
                isFavourite = editingEvent?.isFavourite ?: false,
                tags = parseTags(data.tagsText),
                color = data.color,
            )
            runCatching {
                val eventId = addEventRepository.saveEvent(event)
                val savedEvent = event.copy(eventId = eventId)
                eventsNotificationManager.rescheduleReminders(
                    savedEvent,
                    reminderOffsets
                )
            }.onSuccess {
                refreshHomeWidgets()
                _navigationState.emit(Unit)
            }.onFailure {
                handleEvent(AddEventScreenEvent.OnSaveFailed)
            }
        }
    }

    private fun formattedSelectedDate(isTimeEnabled: Boolean): String {
        val eventDate = getDateFromPicker()
        return if (isTimeEnabled) {
            (eventDate + _timePickerState.value.millis).toDateByPattern()
        } else {
            eventDate.toDateByPattern(DATE_PATTERN)
        }
    }

    private fun getDateFromPicker(): Long {
        return _datePickerState.value.selectedDateMillis
            ?.let(calendar::removeTimezoneOffset)
            ?: confirmedDayStartMillis
    }

    private fun CalendarWrapper.formattedDayIdOf(dayStartMillis: Long): Long {
        return getFormattedDateId(
            day = dayOfMonthOf(dayStartMillis),
            month = monthOf(dayStartMillis),
            year = yearOf(dayStartMillis),
        )
    }
}

private fun computeInitialSelection(
    calendar: CalendarWrapper,
    concreteDay: Long?,
    editingEvent: CalendarEvent?,
    defaultReminder: Millis,
): InitialSelection {
    val now = calendar.millisNow
    val formatter = getDateFormatter()

    if (editingEvent != null) {
        val dayStart = calendar.formatDateIdToDayMillis(editingEvent.dayMillis)
        val hasTime = editingEvent.eventTimeMillis > 0L
        val timeSource = if (hasTime) editingEvent.eventTimeMillis else now
        val hour = formatter.formatByPattern(timeSource, "HH").toIntOrNull() ?: 0
        val minute = formatter.formatByPattern(timeSource, "mm").toIntOrNull() ?: 0
        val editingOffsets = editingEvent.reminderOffsets
        val defaultOption = if (defaultReminder == Millis.NONE) Millis.MINUTES_15 else defaultReminder
        val scheduleBefore = if (hasTime && editingOffsets.isNotEmpty()) {
            editingOffsets.mapNotNull { offset ->
                Millis.entries.firstOrNull { it != Millis.NONE && it.millis == offset }
                    ?: Millis.AT_TIME.takeIf { offset == 0L }
            }.toSet().ifEmpty { setOf(Millis.AT_TIME) }
        } else {
            setOf(defaultOption)
        }
        return InitialSelection(
            dayStartMillis = dayStart,
            hour = hour,
            minute = minute,
            formattedDate = if (hasTime) {
                editingEvent.eventTimeMillis.toDateByPattern()
            } else {
                dayStart.toDateByPattern(DATE_PATTERN)
            },
            isTimeEnabled = hasTime,
            isNotificationEnabled = hasTime && editingOffsets.isNotEmpty(),
            scheduleBefore = scheduleBefore,
            repeatFrequency = editingEvent.repeatFrequency,
            repeatEndDayId = editingEvent.repeatEndDayId,
        )
    }

    val hour = formatter.formatByPattern(now, "HH").toIntOrNull() ?: 0
    val minute = formatter.formatByPattern(now, "mm").toIntOrNull() ?: 0
    val roundedTotalMinutes = minOf(((hour * 60 + minute + 4) / 5) * 5, 23 * 60 + 55)
    val roundedHour = roundedTotalMinutes / 60
    val roundedMinute = roundedTotalMinutes % 60

    val dayStart = concreteDay?.let { calendar.formatDateIdToDayMillis(it) }
        ?: calendar.millisOf(
            year = calendar.yearOf(now),
            month = calendar.monthOf(now),
            day = calendar.dayOfMonthOf(now),
        )
    val millis = dayStart +
        roundedHour * Millis.HOUR_1.millis +
        roundedMinute * (Millis.HOUR_1.millis / 60)
    return InitialSelection(
        dayStartMillis = dayStart,
        hour = roundedHour,
        minute = roundedMinute,
        formattedDate = millis.toDateByPattern(),
        scheduleBefore = setOf(if (defaultReminder == Millis.NONE) Millis.MINUTES_15 else defaultReminder),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
private val TimePickerState.millis: Long
    get() {
        val hourMillis = hour * Millis.HOUR_1.millis
        val minutesMillis = minute * (Millis.HOUR_1.millis / 60)
        return hourMillis + minutesMillis
    }
