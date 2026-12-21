package com.solo4.calendarreminder.calendar.presentation.calendar.content

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import appcalendar.AppCalendar
import appcalendar.model.AppCalendarModel
import com.solo4.calendarreminder.calendar.appcalendar.model.WeekDayNames
import com.solo4.calendarreminder.calendar.presentation.calendar.content.model.HorizontalSwipeDirection
import com.solo4.calendarreminder.shared.calendar.generated.resources.Res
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
import org.jetbrains.compose.resources.stringResource

@Composable
fun CalendarScreen(
    modifier: Modifier,
    calendarState: AppCalendarModel,
    onCalendarDayClicked: (Long) -> Unit,
    onAddEventClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onCalendarHorizontalSwipe: (HorizontalSwipeDirection) -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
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
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    text = calendarState.modelFormattedDate,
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
            AppCalendar(
                modifier = Modifier
                    .padding(vertical = 20.dp)
                    .fillMaxWidth(),
                model = calendarState,
                weekDayNames = rememberWeekDays(weekStartsOnSunday = calendarState.weekStartsOnSunday),
                onItemClick = { onCalendarDayClicked.invoke(it.dayId) },
                onHorizontalSwipe = onCalendarHorizontalSwipe,
            )
        }

        Button(
            modifier = Modifier
                .padding(bottom = 16.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            onClick = onAddEventClick
        ) {
            Text(text = stringResource(Res.string.screen_calendar_button_add_event_label))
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
