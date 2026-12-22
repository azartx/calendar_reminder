package com.solo4.calendarreminder.calendar.presentation.calendar.content

import appcalendar.model.AppCalendarModel
import com.solo4.calendarreminder.calendar.data.repository.calendar.CalendarRepository
import com.solo4.calendarreminder.calendar.presentation.calendar.content.factory.CalendarModelFactory
import com.solo4.calendarreminder.calendar.presentation.calendar.content.mapper.CalendarItemMapper
import com.solo4.calendarreminder.calendar.presentation.calendar.content.model.HorizontalSwipeDirection
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.formatDateIdToDayMillis
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.getFormattedDateId
import com.solo4.core.calendar.CalendarWrapper
import com.solo4.core.calendar.model.CalendarEvent
import com.solo4.core.mvi.decompose.ViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CalendarScreenState(
    val calendarModel: AppCalendarModel,
    val selectedDayId: Long?,
    val selectedDayEvents: List<CalendarEvent>,
    val selectedDayPickerMillis: Long?,
    val hasEventsInMonth: Boolean = false,
    val slideNewMonthFromLeft: Boolean = false,
)

class CalendarViewModel(
    private val calendarRepository: CalendarRepository,
    private val calendarItemMapper: CalendarItemMapper,
    private val calendarFactory: CalendarModelFactory,
    private val calendar: CalendarWrapper
) : ViewModel() {

    private var calendarDate = calendar.yearOf(calendar.millisNow) to
            calendar.monthOf(calendar.millisNow)

    private var selectedDayId: Long? = todayDayId()
    private var currentMonthEvents: List<CalendarEvent> = emptyList()
    private var observationJob: Job? = null
    private var slideNewMonthFromLeft: Boolean = false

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
        observeCurrentMonth()
    }

    fun onDaySelected(dayId: Long) {
        selectedDayId = dayId
        val current = _screenState.value
        _screenState.value = current.copy(
            selectedDayId = dayId,
            selectedDayEvents = eventsForDay(currentMonthEvents, dayId),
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
        observeCurrentMonth()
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
        observeCurrentMonth()
    }

    fun onCalendarSwiped(swipeDirection: HorizontalSwipeDirection) {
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
        loadPreviousCalendar()
        slideNewMonthFromLeft = true
        clearSelectionForNonCurrentMonth()
        observeCurrentMonth()
    }

    fun onNextMonthClicked() {
        loadNextCalendar()
        slideNewMonthFromLeft = false
        clearSelectionForNonCurrentMonth()
        observeCurrentMonth()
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
            )
            return
        }
        observationJob = viewModelScope.launch {
            calendarRepository.observeMonthEvents(minDayId, maxDayId).collect { events ->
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
                )
            }
        }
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
