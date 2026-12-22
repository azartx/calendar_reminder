package com.solo4.calendarreminder.calendar.presentation.calendar.content

import appcalendar.model.AppCalendarModel
import com.solo4.calendarreminder.calendar.data.repository.calendar.CalendarRepository
import com.solo4.calendarreminder.calendar.presentation.calendar.content.factory.CalendarModelFactory
import com.solo4.calendarreminder.calendar.presentation.calendar.content.mapper.CalendarItemMapper
import com.solo4.calendarreminder.calendar.presentation.calendar.content.model.CalendarViewMode
import com.solo4.calendarreminder.calendar.presentation.calendar.content.model.HorizontalSwipeDirection
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.formatDateIdToDayMillis
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.getFormattedDateId
import com.solo4.calendarreminder.calendar.utils.refreshHomeWidgets
import com.solo4.core.calendar.CalendarWrapper
import com.solo4.core.calendar.model.CalendarEvent
import com.solo4.core.calendar.model.RepeatFrequency
import com.solo4.core.calendar.recurrence.RecurrenceCalculator
import com.solo4.core.mvi.decompose.ViewModel
import com.solo4.domain.eventmanager.EventsNotificationManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class WeekDayAgenda(
    val dayId: Long,
    val weekdayNumber: Int,
    val events: List<CalendarEvent>,
)

data class CalendarScreenState(
    val calendarModel: AppCalendarModel,
    val selectedDayId: Long?,
    val selectedDayEvents: List<CalendarEvent>,
    val selectedDayPickerMillis: Long?,
    val hasEventsInMonth: Boolean = false,
    val slideNewMonthFromLeft: Boolean = false,
    val viewMode: CalendarViewMode = CalendarViewMode.MONTH,
    val weekDays: List<WeekDayAgenda> = emptyList(),
)

class CalendarViewModel(
    private val calendarRepository: CalendarRepository,
    private val calendarItemMapper: CalendarItemMapper,
    private val calendarFactory: CalendarModelFactory,
    private val calendar: CalendarWrapper,
    private val eventsNotificationManager: EventsNotificationManager,
) : ViewModel() {

    private var calendarDate = calendar.yearOf(calendar.millisNow) to
            calendar.monthOf(calendar.millisNow)

    private var selectedDayId: Long? = todayDayId()
    private var currentMonthEvents: List<CalendarEvent> = emptyList()
    private var currentWeekEvents: List<CalendarEvent> = emptyList()
    private var observationJob: Job? = null
    private var slideNewMonthFromLeft: Boolean = false
    private var viewMode: CalendarViewMode = CalendarViewMode.MONTH

    private val _screenState = MutableStateFlow(
        CalendarScreenState(
            calendarModel = calendarFactory.createMonthModels(calendarDate.first, calendarDate.second),
            selectedDayId = selectedDayId,
            selectedDayEvents = emptyList(),
            selectedDayPickerMillis = selectedDayId?.let(::pickerMillisOf),
        )
    )
    val screenState = _screenState.asStateFlow()

    fun loadScreenData() {
        if (viewMode == CalendarViewMode.WEEK) {
            observeCurrentWeek(selectedDayId ?: todayDayId())
        } else {
            observeCurrentMonth()
        }
    }

    fun onViewModeSelected(mode: CalendarViewMode) {
        if (viewMode == mode) return
        viewMode = mode
        if (mode == CalendarViewMode.WEEK) {
            val anchor = selectedDayId ?: todayDayId()
            selectedDayId = anchor
            setCalendarDateFromDayId(anchor)
            observeCurrentWeek(anchor)
        } else {
            currentWeekEvents = emptyList()
            observeCurrentMonth()
        }
    }

    fun onDaySelected(dayId: Long) {
        selectedDayId = dayId
        val current = _screenState.value
        val events = if (viewMode == CalendarViewMode.WEEK) currentWeekEvents else currentMonthEvents
        _screenState.value = current.copy(
            selectedDayId = dayId,
            selectedDayEvents = eventsForDay(events, dayId),
            selectedDayPickerMillis = pickerMillisOf(dayId),
        )
    }

    fun onTodayClick() {
        val now = calendar.millisNow
        val targetYear = calendar.yearOf(now)
        val targetMonth = calendar.monthOf(now)
        slideNewMonthFromLeft = isBeforeCurrentMonth(targetYear, targetMonth)
        calendarDate = targetYear to targetMonth
        selectedDayId = todayDayId()
        if (viewMode == CalendarViewMode.WEEK) {
            observeCurrentWeek(selectedDayId ?: todayDayId())
        } else {
            observeCurrentMonth()
        }
    }

    fun onDatePicked(datePickerUtcMillis: Long) {
        val localDayStart = calendar.fromDatePickerMillis(datePickerUtcMillis)
        val year = calendar.yearOf(localDayStart)
        val month = calendar.monthOf(localDayStart)
        val day = calendar.dayOfMonthOf(localDayStart)
        val dayId = getFormattedDateId(day = day, month = month, year = year)
        slideNewMonthFromLeft = isBeforeCurrentMonth(year, month)
        calendarDate = year to month
        selectedDayId = dayId
        if (viewMode == CalendarViewMode.WEEK) {
            observeCurrentWeek(dayId)
        } else {
            observeCurrentMonth()
        }
    }

    fun onCalendarSwiped(swipeDirection: HorizontalSwipeDirection) {
        if (viewMode == CalendarViewMode.WEEK) {
            shiftWeek(forward = swipeDirection == HorizontalSwipeDirection.RIGHT)
            return
        }
        if (swipeDirection == HorizontalSwipeDirection.LEFT) {
            // Finger right -> left: go back; the new month slides in from the right.
            loadPreviousCalendar()
            slideNewMonthFromLeft = false
        } else {
            // Finger left -> right: advance; the new month slides in from the left, following the finger.
            loadNextCalendar()
            slideNewMonthFromLeft = true
        }
        val now = calendar.millisNow
        val todayYearMonth = calendar.yearOf(now) to calendar.monthOf(now)
        selectedDayId = if (calendarDate == todayYearMonth) todayDayId() else null
        observeCurrentMonth()
    }

    fun onPreviousMonthClicked() {
        if (viewMode == CalendarViewMode.WEEK) {
            shiftWeek(forward = false)
            return
        }
        loadPreviousCalendar()
        slideNewMonthFromLeft = true
        clearSelectionForNonCurrentMonth()
        observeCurrentMonth()
    }

    fun onNextMonthClicked() {
        if (viewMode == CalendarViewMode.WEEK) {
            shiftWeek(forward = true)
            return
        }
        loadNextCalendar()
        slideNewMonthFromLeft = false
        clearSelectionForNonCurrentMonth()
        observeCurrentMonth()
    }

    fun onMoveEventToDay(event: CalendarEvent, targetDayId: Long) {
        if (event.repeatFrequency != RepeatFrequency.NONE) return
        viewModelScope.launch {
            val moved = calendarRepository.moveEventToDay(event, targetDayId)
            eventsNotificationManager.rescheduleReminders(
                moved,
                if (moved.eventTimeMillis > 0L) moved.reminderOffsets else emptyList(),
            )
            refreshHomeWidgets()
            selectedDayId = targetDayId
            setCalendarDateFromDayId(targetDayId)
            if (viewMode == CalendarViewMode.WEEK) {
                observeCurrentWeek(targetDayId)
            } else {
                observeCurrentMonth()
            }
        }
    }

    private fun shiftWeek(forward: Boolean) {
        val anchor = selectedDayId ?: todayDayId()
        val anchorEpoch = RecurrenceCalculator.dayIdToEpochDay(anchor)
        val newAnchor = RecurrenceCalculator.epochDayToDayId(
            anchorEpoch + if (forward) 7L else -7L
        )
        selectedDayId = newAnchor
        setCalendarDateFromDayId(newAnchor)
        observeCurrentWeek(newAnchor)
    }

    private fun setCalendarDateFromDayId(dayId: Long) {
        val dayStart = calendar.formatDateIdToDayMillis(dayId)
        calendarDate = calendar.yearOf(dayStart) to calendar.monthOf(dayStart)
    }

    private fun clearSelectionForNonCurrentMonth() {
        val now = calendar.millisNow
        val todayYearMonth = calendar.yearOf(now) to calendar.monthOf(now)
        selectedDayId = if (calendarDate == todayYearMonth) todayDayId() else null
    }

    private fun isBeforeCurrentMonth(year: Int, month: Int): Boolean {
        return year < calendarDate.first || (year == calendarDate.first && month < calendarDate.second)
    }

    private fun observeCurrentMonth() {
        observationJob?.cancel()
        val model = calendarFactory.createMonthModels(calendarDate.first, calendarDate.second)
        val allDayIds = model.rows.flatMap { row -> row.rowItems.map { it.dayId } }
        val minDayId = allDayIds.minOrNull()
        val maxDayId = allDayIds.maxOrNull()
        if (minDayId == null || maxDayId == null) {
            currentMonthEvents = emptyList()
            _screenState.value = CalendarScreenState(
                calendarModel = model,
                selectedDayId = selectedDayId,
                selectedDayEvents = emptyList(),
                selectedDayPickerMillis = selectedDayId?.let(::pickerMillisOf),
                slideNewMonthFromLeft = slideNewMonthFromLeft,
                viewMode = CalendarViewMode.MONTH,
            )
            return
        }
        observationJob = viewModelScope.launch {
            calendarRepository.observeMonthEvents(minDayId, maxDayId).collect { events ->
                if (viewMode != CalendarViewMode.MONTH) return@collect
                currentMonthEvents = events
                val eventDayIds = events.map { it.dayMillis }.toSet()
                val updatedModel = calendarItemMapper.updateEventVisibility(model) { dayId ->
                    dayId in eventDayIds
                }
                val selectedDay = selectedDayId
                _screenState.value = CalendarScreenState(
                    calendarModel = updatedModel,
                    selectedDayId = selectedDay,
                    selectedDayEvents = selectedDay?.let { eventsForDay(events, it) } ?: emptyList(),
                    selectedDayPickerMillis = selectedDay?.let(::pickerMillisOf),
                    hasEventsInMonth = events.isNotEmpty(),
                    slideNewMonthFromLeft = slideNewMonthFromLeft,
                    viewMode = CalendarViewMode.MONTH,
                )
            }
        }
    }

    private fun observeCurrentWeek(anchorDayId: Long) {
        observationJob?.cancel()
        val baseModel = calendarFactory.createMonthModels(calendarDate.first, calendarDate.second)
        val weekStartsOnSunday = baseModel.weekStartsOnSunday
        val anchorEpoch = RecurrenceCalculator.dayIdToEpochDay(anchorDayId)
        val anchorWeekday = weekdayNumber(anchorEpoch)
        val offset = if (weekStartsOnSunday) {
            anchorWeekday % 7L
        } else {
            anchorWeekday - 1L
        }
        val startEpoch = anchorEpoch - offset
        val startDayId = RecurrenceCalculator.epochDayToDayId(startEpoch)
        val endDayId = RecurrenceCalculator.epochDayToDayId(startEpoch + 6)
        observationJob = viewModelScope.launch {
            calendarRepository.observeMonthEvents(startDayId, endDayId).collect { events ->
                if (viewMode != CalendarViewMode.WEEK) return@collect
                currentWeekEvents = events
                val weekDays = (0L..6L).map { dayOffset ->
                    val epoch = startEpoch + dayOffset
                    val dayId = RecurrenceCalculator.epochDayToDayId(epoch)
                    WeekDayAgenda(
                        dayId = dayId,
                        weekdayNumber = weekdayNumber(epoch).toInt(),
                        events = eventsForDay(events, dayId),
                    )
                }
                val selectedDay = selectedDayId
                _screenState.value = CalendarScreenState(
                    calendarModel = baseModel,
                    selectedDayId = selectedDay,
                    selectedDayEvents = selectedDay?.let { eventsForDay(events, it) } ?: emptyList(),
                    selectedDayPickerMillis = selectedDay?.let(::pickerMillisOf),
                    hasEventsInMonth = events.isNotEmpty(),
                    slideNewMonthFromLeft = slideNewMonthFromLeft,
                    viewMode = CalendarViewMode.WEEK,
                    weekDays = weekDays,
                )
            }
        }
    }

    private fun weekdayNumber(epochDay: Long): Long {
        return ((epochDay + 3L) % 7L + 7L) % 7L + 1L
    }

    private fun eventsForDay(events: List<CalendarEvent>, dayId: Long): List<CalendarEvent> {
        return events
            .filter { it.dayMillis == dayId }
            .sortedWith(
                compareBy<CalendarEvent> { if (it.eventTimeMillis == 0L) 0 else 1 }
                    .thenBy { it.eventTimeMillis }
            )
    }

    private fun loadNextCalendar() {
        calendarDate = incrementYearMonth(calendarDate)
    }

    private fun loadPreviousCalendar() {
        calendarDate = decrementYearMonth(calendarDate)
    }

    private fun todayDayId(): Long {
        val now = calendar.millisNow
        return getFormattedDateId(
            day = calendar.dayOfMonthOf(now),
            month = calendar.monthOf(now),
            year = calendar.yearOf(now),
        )
    }

    private fun pickerMillisOf(dayId: Long): Long {
        return calendar.toDatePickerMillis(calendar.formatDateIdToDayMillis(dayId))
    }

    private fun incrementYearMonth(yearMonth: Pair<Int, Int>): Pair<Int, Int> {
        var newYear = yearMonth.first
        val newMonth = (yearMonth.second + 1).takeIf { it <= 12 } ?: run {
            newYear += 1
            1
        }
        return Pair(newYear, newMonth)
    }

    private fun decrementYearMonth(yearMonth: Pair<Int, Int>): Pair<Int, Int> {
        var newYear = yearMonth.first
        val newMonth = (yearMonth.second - 1).takeIf { it >= 1 } ?: run {
            newYear -= 1
            12
        }
        return Pair(newYear, newMonth)
    }
}
