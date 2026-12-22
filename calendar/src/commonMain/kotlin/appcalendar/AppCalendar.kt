package appcalendar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import appcalendar.model.AppCalendarItemModel
import appcalendar.model.AppCalendarModel
import com.solo4.calendarreminder.calendar.appcalendar.model.WeekDayNames
import com.solo4.calendarreminder.calendar.presentation.calendar.content.model.HorizontalSwipeDirection
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.dayIdToDisplayDate
import com.solo4.calendarreminder.shared.calendar.generated.resources.Res
import com.solo4.calendarreminder.shared.calendar.generated.resources.calendar_day_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.calendar_day_with_events_content_desc
import org.jetbrains.compose.resources.stringResource

@Composable
fun AppCalendar(
    model: AppCalendarModel,
    weekDayNames: WeekDayNames,
    modifier: Modifier,
    selectedDayId: Long? = null,
    onHorizontalSwipe: (HorizontalSwipeDirection) -> Unit,
    onItemClick: (AppCalendarItemModel) -> Unit
) {
    var dragAmount by remember { mutableFloatStateOf(0f) }
    Column(
        modifier = modifier.pointerInput(Unit) {
            this.detectHorizontalDragGestures(
                onDragStart = { dragAmount = 0f },
                onDragEnd = {
                    if (dragAmount != 0f) {
                        onHorizontalSwipe.invoke(
                            if (dragAmount > 0) HorizontalSwipeDirection.RIGHT
                            else HorizontalSwipeDirection.LEFT
                        )
                    }
                    dragAmount = 0f
                },
                onHorizontalDrag = { _, amount ->
                    dragAmount += amount
                }
            )
        }
    ) {
        WeekDaysRow(
            modifier = Modifier.fillMaxWidth(),
            weekDayNames = weekDayNames
        )
        model.rows.forEach { rowData ->
            Row(modifier = Modifier.fillMaxWidth()) {
                rowData.rowItems.forEach { rowItem ->
                    CalendarDayCell(
                        rowItem = rowItem,
                        model = model,
                        isSelected = rowItem.dayId == selectedDayId,
                        modifier = Modifier.weight(1f),
                        onClick = { onItemClick.invoke(rowItem) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    rowItem: AppCalendarItemModel,
    model: AppCalendarModel,
    isSelected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isToday = rowItem.year == model.yearNow &&
        rowItem.month == model.monthNow &&
        rowItem.day == model.dayNow
    val isCurrentMonth = rowItem.year == model.year && rowItem.month == model.month
    val dateText = rowItem.dayId.dayIdToDisplayDate()
    val description = if (rowItem.hasEvents) {
        stringResource(Res.string.calendar_day_with_events_content_desc, dateText)
    } else {
        stringResource(Res.string.calendar_day_content_desc, dateText)
    }

    Box(
        modifier = modifier
            .defaultMinSize(48.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = description
                role = Role.Button
                selected = isSelected
            }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .padding(4.dp)
                .size(44.dp)
        ) {
            when {
                isSelected && isToday -> drawRoundRect(
                    color = colorScheme.primary,
                    cornerRadius = CornerRadius(size.width / 2f, size.height / 2f)
                )
                isSelected -> drawRoundRect(
                    color = colorScheme.secondaryContainer,
                    cornerRadius = CornerRadius(size.width / 2f, size.height / 2f)
                )
                isToday -> drawRoundRect(
                    color = colorScheme.primaryContainer,
                    cornerRadius = CornerRadius(size.width / 2f, size.height / 2f)
                )
            }
        }
        Text(
            modifier = Modifier
                .align(Alignment.Center)
                .clearAndSetSemantics {},
            maxLines = 1,
            text = rowItem.day.toString(),
            textAlign = TextAlign.Center,
            color = when {
                isSelected && isToday -> colorScheme.onPrimary
                isSelected -> colorScheme.onSecondaryContainer
                isToday -> colorScheme.onPrimaryContainer
                isCurrentMonth -> colorScheme.onSurface
                else -> colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
            },
            fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
        )
        if (rowItem.hasEvents) {
            Notifier(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp)
            )
        }
    }
}

@Composable
private fun WeekDaysRow(modifier: Modifier, weekDayNames: WeekDayNames) {
    Row(modifier = modifier) {
        weekDayNames.asList.forEach { dayName ->
            Box(
                modifier = Modifier.defaultMinSize(48.dp).weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = dayName,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}
