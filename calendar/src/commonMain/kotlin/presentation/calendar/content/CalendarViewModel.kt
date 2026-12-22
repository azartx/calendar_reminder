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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CalendarScreenState(
    val calendarModel: AppCalendarModel,
    val selectedDayId: Long?,
    val selectedDayEvents: List<CalendarEvent>,
    val selectedDayPickerMillis: Long?,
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
        viewModelScope.launch {
            reloadMonthAndSelection()
        }
    }

    fun onDaySelected(dayId: Long) {
        viewModelScope.launch {
            selectedDayId = dayId
            val current = _screenState.value
            _screenState.value = current.copy(
                selectedDayId = dayId,
                selectedDayEvents = calendarRepository.getMonthEvents(dayId),
                selectedDayPickerMillis = pickerMillisOf(dayId),
            )
        }
    }

    fun onTodayClick() {
        viewModelScope.launch {
            val now = calendar.millisNow
            calendarDate = calendar.yearOf(now) to calendar.monthOf(now)
            selectedDayId = todayDayId()
            reloadMonthAndSelection()
        }
    }

    fun onDatePicked(datePickerUtcMillis: Long) {
        viewModelScope.launch {
            val localDayStart = calendar.fromDatePickerMillis(datePickerUtcMillis)
            val year = calendar.yearOf(localDayStart)
            val month = calendar.monthOf(localDayStart)
            val day = calendar.dayOfMonthOf(localDayStart)
            val dayId = getFormattedDateId(day = day, month = month, year = year)
            calendarDate = year to month
            selectedDayId = dayId
            reloadMonthAndSelection()
        }
    }

    fun onCalendarSwiped(swipeDirection: HorizontalSwipeDirection) {
        viewModelScope.launch {
            if (swipeDirection == HorizontalSwipeDirection.LEFT) {
                loadPreviousCalendar()
            } else {
                loadNextCalendar()
            }
            val now = calendar.millisNow
            val todayYearMonth = calendar.yearOf(now) to calendar.monthOf(now)
            selectedDayId = if (calendarDate == todayYearMonth) todayDayId() else null
            reloadMonthAndSelection()
        }
    }

    private suspend fun reloadMonthAndSelection() {
        val model = calendarFactory.createMonthModels(calendarDate.first, calendarDate.second)
        val allDayIds = model.rows.flatMap { row -> row.rowItems.map { it.dayId } }
        val minDayId = allDayIds.minOrNull()
        val maxDayId = allDayIds.maxOrNull()
        val eventDayIds = if (minDayId != null && maxDayId != null) {
            calendarRepository.getDayIdsWithEvents(minDayId, maxDayId)
        } else {
            emptySet()
        }
        val updatedModel = calendarItemMapper.updateEventVisibility(model) { dayId ->
            dayId in eventDayIds
        }
        val selectedDay = selectedDayId
        val events = if (selectedDay != null && selectedDay in allDayIds) {
            calendarRepository.getMonthEvents(selectedDay)
        } else {
            emptyList()
        }
        _screenState.value = CalendarScreenState(
            calendarModel = updatedModel,
            selectedDayId = selectedDay,
            selectedDayEvents = events,
            selectedDayPickerMillis = selectedDay?.let(::pickerMillisOf),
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
