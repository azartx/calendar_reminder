package com.solo4.calendarreminder.calendar.presentation.calendar.content

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.solo4.calendarreminder.calendar.appcalendar.model.WeekDayNames
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.dayIdToDisplayDate
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.toDateByPattern
import com.solo4.calendarreminder.calendar.presentation.common.ColorDot
import com.solo4.calendarreminder.shared.calendar.generated.resources.Res
import com.solo4.calendarreminder.shared.calendar.generated.resources.day_details_all_day
import com.solo4.calendarreminder.shared.calendar.generated.resources.move_event_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.week_day_empty
import com.solo4.calendarreminder.shared.calendar.generated.resources.week_drag_hint
import com.solo4.core.calendar.model.CalendarEvent
import com.solo4.core.calendar.model.RepeatFrequency
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

@Composable
fun WeekAgendaSection(
    modifier: Modifier,
    weekDays: List<WeekDayAgenda>,
    selectedDayId: Long?,
    weekDayNames: WeekDayNames,
    onDaySelected: (Long) -> Unit,
    onEventClicked: (CalendarEvent) -> Unit,
    onMoveEventToDay: (CalendarEvent, Long) -> Unit,
) {
    var rootBounds by remember { mutableStateOf<Rect?>(null) }
    val dayBounds = remember { mutableStateMapOf<Long, Rect>() }
    var draggingEvent by remember { mutableStateOf<CalendarEvent?>(null) }
    var dragPosition by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier.onGloballyPositioned { coordinates ->
            rootBounds = coordinates.boundsInRoot()
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 1.dp),
        ) {
            Text(
                modifier = Modifier.padding(vertical = 4.dp),
                text = stringResource(Res.string.week_drag_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            weekDays.forEach { day ->
                val dayLabel = weekDayNames.asList.getOrNull(day.weekdayNumber - 1).orEmpty()
                val isSelected = day.dayId == selectedDayId
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .onGloballyPositioned { coordinates ->
                            dayBounds[day.dayId] = coordinates.boundsInRoot()
                        }
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (isSelected) {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            }
                        )
                        .padding(vertical = 4.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 36.dp)
                            .clickable(
                                role = Role.Button,
                                onClick = { onDaySelected(day.dayId) },
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            modifier = Modifier.weight(1f),
                            text = "$dayLabel, ${day.dayId.dayIdToDisplayDate()}",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                        if (day.events.isNotEmpty()) {
                            Text(
                                text = day.events.size.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (day.events.isEmpty()) {
                        Text(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            text = stringResource(Res.string.week_day_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        )
                    } else {
                        day.events.forEach { event ->
                            WeekEventRow(
                                event = event,
                                onClick = { onEventClicked(event) },
                                onDragStart = { rootPoint ->
                                    draggingEvent = event
                                    dragPosition = rootPoint
                                },
                                onDrag = { delta ->
                                    dragPosition += delta
                                },
                                onDragEnd = {
                                    val targetDayId = dayBounds.entries
                                        .firstOrNull { (_, bounds) -> bounds.contains(dragPosition) }
                                        ?.key
                                    val dragged = draggingEvent
                                    if (dragged != null &&
                                        targetDayId != null &&
                                        targetDayId != dragged.dayMillis
                                    ) {
                                        onMoveEventToDay(dragged, targetDayId)
                                    }
                                    draggingEvent = null
                                },
                                onDragCancel = { draggingEvent = null },
                            )
                        }
                    }
                }
            }
        }

        val dragged = draggingEvent
        val root = rootBounds
        if (dragged != null && root != null) {
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (dragPosition.x - root.left).roundToInt(),
                            (dragPosition.y - root.top).roundToInt(),
                        )
                    }
                    .zIndex(4f)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    tonalElevation = 4.dp,
                ) {
                    Text(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        text = dragged.title.ifBlank { "•" },
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun WeekEventRow(
    event: CalendarEvent,
    onClick: () -> Unit,
    onDragStart: (Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
) {
    var handleCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val canDrag = event.repeatFrequency == RepeatFrequency.NONE
    val timeText = if (event.eventTimeMillis == 0L) {
        stringResource(Res.string.day_details_all_day)
    } else {
        event.eventTimeMillis.toDateByPattern("HH:mm")
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ColorDot(color = event.color)
        Text(
            text = timeText,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp),
            text = event.title.ifBlank { "—" },
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
        )
        if (event.tags.isNotEmpty()) {
            Text(
                modifier = Modifier.padding(start = 4.dp),
                text = "#${event.tags.first()}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1,
            )
        }
        if (canDrag) {
            Icon(
                imageVector = Icons.Filled.DragIndicator,
                contentDescription = stringResource(Res.string.move_event_content_desc),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(40.dp)
                    .onGloballyPositioned { coordinates ->
                        handleCoordinates = coordinates
                    }
                    .pointerInput(event.eventId) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { offset ->
                                val rootPoint = handleCoordinates?.localToRoot(offset) ?: offset
                                onDragStart(rootPoint)
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                onDrag(dragAmount)
                            },
                            onDragEnd = onDragEnd,
                            onDragCancel = onDragCancel,
                        )
                    }
                    .padding(8.dp),
            )
        }
    }
}
