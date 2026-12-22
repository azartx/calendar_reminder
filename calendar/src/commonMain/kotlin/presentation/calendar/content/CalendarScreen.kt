package com.solo4.calendarreminder.calendar.presentation.calendar.content

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import appcalendar.AppCalendar
import appcalendar.model.AppCalendarModel
import com.solo4.calendarreminder.calendar.appcalendar.model.WeekDayNames
import com.solo4.calendarreminder.calendar.presentation.calendar.content.model.CalendarViewMode
import com.solo4.calendarreminder.calendar.presentation.calendar.content.model.HorizontalSwipeDirection
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.dayIdToDisplayDate
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.toDateByPattern
import com.solo4.calendarreminder.calendar.presentation.common.ColorDot
import com.solo4.calendarreminder.shared.calendar.generated.resources.Res
import com.solo4.calendarreminder.shared.calendar.generated.resources.action_cancel
import com.solo4.calendarreminder.shared.calendar.generated.resources.action_ok
import com.solo4.calendarreminder.shared.calendar.generated.resources.calendar_onboarding_hint
import com.solo4.calendarreminder.shared.calendar.generated.resources.calendar_open_day
import com.solo4.calendarreminder.shared.calendar.generated.resources.calendar_search_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.calendar_select_day_hint
import com.solo4.calendarreminder.shared.calendar.generated.resources.calendar_select_month_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.calendar_swipe_hint
import com.solo4.calendarreminder.shared.calendar.generated.resources.calendar_today_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.calendar_view_month
import com.solo4.calendarreminder.shared.calendar.generated.resources.calendar_view_week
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
import com.solo4.core.uicomponents.EmptyState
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
    onPreviousMonthClick: () -> Unit,
    onNextMonthClick: () -> Unit,
    onCalendarHorizontalSwipe: (HorizontalSwipeDirection) -> Unit,
    onViewModeSelected: (CalendarViewMode) -> Unit,
    onMoveEventToDay: (CalendarEvent, Long) -> Unit,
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
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = screenState.viewMode == CalendarViewMode.MONTH,
                    onClick = { onViewModeSelected(CalendarViewMode.MONTH) },
                    label = { Text(text = stringResource(Res.string.calendar_view_month)) },
                )
                FilterChip(
                    selected = screenState.viewMode == CalendarViewMode.WEEK,
                    onClick = { onViewModeSelected(CalendarViewMode.WEEK) },
                    label = { Text(text = stringResource(Res.string.calendar_view_week)) },
                )
            }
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
            IconButton(onClick = onPreviousMonthClick) {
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
            IconButton(onClick = onNextMonthClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(Res.string.screen_calendar_next_month_content_desc),
                )
            }
        }
        when (screenState.viewMode) {
            CalendarViewMode.MONTH -> {
                CalendarSwipeHint(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                )
                AnimatedContent(
                    modifier = Modifier
                        .padding(vertical = 8.dp)
                        .fillMaxWidth(),
                    targetState = screenState.calendarModel to screenState.slideNewMonthFromLeft,
                    transitionSpec = {
                        val slideFromLeft = targetState.second
                        val duration = 220
                        (slideInHorizontally(tween(duration)) { width ->
                            if (slideFromLeft) -width / 3 else width / 3
                        } + fadeIn(tween(duration))) togetherWith
                            (slideOutHorizontally(tween(duration)) { width ->
                                if (slideFromLeft) width / 3 else -width / 3
                            } + fadeOut(tween(duration)))
                    },
                    label = "monthTransition",
                ) { (model, _) ->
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
            }
            CalendarViewMode.WEEK -> {
                WeekAgendaSection(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    weekDays = screenState.weekDays,
                    selectedDayId = screenState.selectedDayId,
                    weekDayNames = rememberWeekDays(
                        weekStartsOnSunday = screenState.calendarModel.weekStartsOnSunday
                    ),
                    onDaySelected = onCalendarDayClicked,
                    onEventClicked = onEventClicked,
                    onMoveEventToDay = onMoveEventToDay,
                )
            }
        }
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
                        contentDescription = stringResource(Res.string.screen_calendar_button_add_event_label),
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
            EmptyState(
                message = stringResource(Res.string.calendar_select_day_hint),
                modifier = Modifier.fillMaxSize(),
            )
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
            val model = screenState.calendarModel
            val isCurrentMonth = model.year == model.yearNow && model.month == model.monthNow
            EmptyState(
                message = if (isCurrentMonth && !screenState.hasEventsInMonth) {
                    stringResource(Res.string.calendar_onboarding_hint)
                } else {
                    stringResource(Res.string.day_details_no_events)
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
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
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val timeLabel = if (event.eventTimeMillis == 0L) {
                stringResource(Res.string.day_details_all_day)
            } else {
                event.eventTimeMillis.toDateByPattern("HH:mm")
            }
            ColorDot(color = event.color)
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
            if (event.hasReminders && event.eventTimeMillis != 0L) {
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
private fun CalendarSwipeHint(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "calendarSwipeHint")
    val shiftDp by transition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "calendarSwipeHintShift",
    )
    val shiftPx = with(LocalDensity.current) { shiftDp.dp.toPx() }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = null,
            modifier = Modifier
                .size(16.dp)
                .graphicsLayer { translationX = shiftPx },
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
        )
        Text(
            modifier = Modifier.padding(horizontal = 4.dp),
            text = stringResource(Res.string.calendar_swipe_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            modifier = Modifier
                .size(16.dp)
                .graphicsLayer { translationX = -shiftPx },
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
        )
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
