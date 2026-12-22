package com.solo4.calendarreminder.calendar.presentation.calendar.content

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import appcalendar.AppCalendar
import appcalendar.model.AppCalendarModel
import com.solo4.calendarreminder.calendar.appcalendar.model.WeekDayNames
import com.solo4.calendarreminder.calendar.presentation.calendar.content.model.HorizontalSwipeDirection
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.dayIdToDisplayDate
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.toDateByPattern
import com.solo4.calendarreminder.shared.calendar.generated.resources.Res
import com.solo4.calendarreminder.shared.calendar.generated.resources.action_cancel
import com.solo4.calendarreminder.shared.calendar.generated.resources.action_ok
import com.solo4.calendarreminder.shared.calendar.generated.resources.calendar_onboarding_hint
import com.solo4.calendarreminder.shared.calendar.generated.resources.calendar_open_day
import com.solo4.calendarreminder.shared.calendar.generated.resources.calendar_search_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.calendar_select_day_hint
import com.solo4.calendarreminder.shared.calendar.generated.resources.calendar_select_month_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.calendar_today_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.day_details_all_day
import com.solo4.calendarreminder.shared.calendar.generated.resources.day_details_no_events
import com.solo4.calendarreminder.shared.calendar.generated.resources.day_details_reminder
import com.solo4.calendarreminder.shared.calendar.generated.resources.screen_calendar_button_add_event_label
import com.solo4.calendarreminder.shared.calendar.generated.resources.screen_calendar_next_month_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.screen_calendar_previous_month_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.screen_calendar_settings_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.week_day_friday
import com.solo4.calendarreminder.shared.calendar.generated.resources.week_day_monday
import com.solo4.calendarreminder.shared.calendar.generated.resources.week_day_saturday
import com.solo4.calendarreminder.shared.calendar.generated.resources.week_day_sunday
import com.solo4.calendarreminder.shared.calendar.generated.resources.week_day_thursday
import com.solo4.calendarreminder.shared.calendar.generated.resources.week_day_tuesday
import com.solo4.calendarreminder.shared.calendar.generated.resources.week_day_wednesday
import com.solo4.core.calendar.model.CalendarEvent
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    modifier: Modifier,
    screenState: CalendarScreenState,
    onCalendarDayClicked: (Long) -> Unit,
    onEventClicked: (CalendarEvent) -> Unit,
    onOpenDayClicked: (Long) -> Unit,
    onTodayClicked: () -> Unit,
    onDatePicked: (Long) -> Unit,
    onAddEventClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onSearchClick: () -> Unit,
    onCalendarHorizontalSwipe: (HorizontalSwipeDirection) -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = screenState.selectedDayPickerMillis
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let(onDatePicked)
                        showDatePicker = false
                    }
                ) {
                    Text(text = stringResource(Res.string.action_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(text = stringResource(Res.string.action_cancel))
                }
            },
        ) {
            DatePicker(
                modifier = Modifier.align(Alignment.CenterHorizontally),
                state = datePickerState,
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onTodayClicked) {
                Icon(
                    imageVector = Icons.Filled.Today,
                    contentDescription = stringResource(Res.string.calendar_today_content_desc),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Box(modifier = Modifier.weight(1f))
            IconButton(onClick = onSearchClick) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = stringResource(Res.string.calendar_search_content_desc),
                )
            }
            IconButton(onClick = onSettingsClick) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = stringResource(Res.string.screen_calendar_settings_content_desc),
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    onCalendarHorizontalSwipe(HorizontalSwipeDirection.LEFT)
                }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = stringResource(Res.string.screen_calendar_previous_month_content_desc),
                )
            }
            Text(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = stringResource(Res.string.calendar_select_month_content_desc),
                    ) { showDatePicker = true }
                    .padding(vertical = 8.dp),
                textAlign = TextAlign.Center,
                text = screenState.calendarModel.modelFormattedDate,
                style = MaterialTheme.typography.titleLarge,
            )
            IconButton(
                onClick = {
                    onCalendarHorizontalSwipe(HorizontalSwipeDirection.RIGHT)
                }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(Res.string.screen_calendar_next_month_content_desc),
                )
            }
        }
        AnimatedContent(
            modifier = Modifier
                .padding(vertical = 12.dp)
                .fillMaxWidth(),
            targetState = screenState.calendarModel,
            transitionSpec = {
                val forward = targetState.year * 12 + targetState.month >
                    initialState.year * 12 + initialState.month
                val duration = 220
                (slideInHorizontally(tween(duration)) { width -> if (forward) width / 3 else -width / 3 } +
                    fadeIn(tween(duration))) togetherWith
                    (slideOutHorizontally(tween(duration)) { width -> if (forward) -width / 3 else width / 3 } +
                        fadeOut(tween(duration)))
            },
            label = "monthTransition",
        ) { model ->
            AppCalendar(
                modifier = Modifier.fillMaxWidth(),
                model = model,
                weekDayNames = rememberWeekDays(
                    weekStartsOnSunday = model.weekStartsOnSunday
                ),
                selectedDayId = screenState.selectedDayId,
                onItemClick = { onCalendarDayClicked.invoke(it.dayId) },
                onHorizontalSwipe = onCalendarHorizontalSwipe,
            )
        }
        AgendaSection(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            screenState = screenState,
            onEventClicked = onEventClicked,
            onOpenDayClicked = onOpenDayClicked,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp, top = 8.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            ExtendedFloatingActionButton(
                onClick = onAddEventClick,
                icon = {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                    )
                },
                text = {
                    Text(text = stringResource(Res.string.screen_calendar_button_add_event_label))
                },
            )
        }
    }
}

@Composable
private fun AgendaSection(
    modifier: Modifier,
    screenState: CalendarScreenState,
    onEventClicked: (CalendarEvent) -> Unit,
    onOpenDayClicked: (Long) -> Unit,
) {
    val selectedDayId = screenState.selectedDayId
    Column(modifier = modifier.clipToBounds()) {
        if (selectedDayId == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(Res.string.calendar_select_day_hint),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
            }
            return@Column
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                modifier = Modifier.weight(1f),
                text = selectedDayId.dayIdToDisplayDate(),
                style = MaterialTheme.typography.titleMedium,
            )
            TextButton(onClick = { onOpenDayClicked(selectedDayId) }) {
                Text(text = stringResource(Res.string.calendar_open_day))
            }
        }
        if (screenState.selectedDayEvents.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                val model = screenState.calendarModel
                val isCurrentMonth = model.year == model.yearNow && model.month == model.monthNow
                Text(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    text = if (isCurrentMonth && !screenState.hasEventsInMonth) {
                        stringResource(Res.string.calendar_onboarding_hint)
                    } else {
                        stringResource(Res.string.day_details_no_events)
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(screenState.selectedDayEvents, key = { it.eventId }) { event ->
                    AgendaEventRow(
                        event = event,
                        onClick = { onEventClicked(event) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AgendaEventRow(
    event: CalendarEvent,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val timeLabel = if (event.eventTimeMillis == 0L) {
                stringResource(Res.string.day_details_all_day)
            } else {
                event.eventTimeMillis.toDateByPattern("HH:mm")
            }
            Text(
                text = timeLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium,
            )
            Text(
                modifier = Modifier
                    .padding(start = 12.dp)
                    .weight(1f),
                text = event.title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
            )
            if (event.scheduleBeforeMillis >= 0L && event.eventTimeMillis != 0L) {
                Icon(
                    modifier = Modifier.padding(start = 8.dp),
                    imageVector = Icons.Filled.Notifications,
                    contentDescription = stringResource(Res.string.day_details_reminder),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
fun rememberWeekDays(weekStartsOnSunday: Boolean = false): WeekDayNames {
    val monday = stringResource(Res.string.week_day_monday)
    val tuesday = stringResource(Res.string.week_day_tuesday)
    val wednesday = stringResource(Res.string.week_day_wednesday)
    val thursday = stringResource(Res.string.week_day_thursday)
    val friday = stringResource(Res.string.week_day_friday)
    val saturday = stringResource(Res.string.week_day_saturday)
    val sunday = stringResource(Res.string.week_day_sunday)

    return remember(monday, tuesday, wednesday, thursday, friday, saturday, sunday, weekStartsOnSunday) {
        if (weekStartsOnSunday) {
            WeekDayNames(sunday, monday, tuesday, wednesday, thursday, friday, saturday)
        } else {
            WeekDayNames(monday, tuesday, wednesday, thursday, friday, saturday, sunday)
        }
    }
}
