package appcalendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import appcalendar.model.AppCalendarItemModel
import appcalendar.model.AppCalendarModel
import com.solo4.calendarreminder.calendar.appcalendar.model.WeekDayNames
import com.solo4.calendarreminder.calendar.presentation.calendar.content.model.HorizontalSwipeDirection
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.dayIdToDisplayDate
import com.solo4.calendarreminder.shared.calendar.generated.resources.Res
import com.solo4.calendarreminder.shared.calendar.generated.resources.calendar_day_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.calendar_day_with_events_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.calendar_swipe_hint
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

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
    var isDragging by remember { mutableStateOf(false) }
    val maxDragPx = with(LocalDensity.current) { 48.dp.toPx() }
    val dragOffset by animateFloatAsState(
        targetValue = if (isDragging) (dragAmount * 0.35f).coerceIn(-maxDragPx, maxDragPx) else 0f,
        animationSpec = if (isDragging) {
            snap()
        } else {
            spring(stiffness = Spring.StiffnessMediumLow)
        },
        label = "calendarDragOffset",
    )
    val swipeHint = stringResource(Res.string.calendar_swipe_hint)

    Box(
        modifier = modifier.pointerInput(Unit) {
            this.detectHorizontalDragGestures(
                onDragStart = {
                    dragAmount = 0f
                    isDragging = true
                },
                onDragEnd = {
                    val threshold = 24.dp.toPx()
                    if (abs(dragAmount) > threshold) {
                        // Finger left -> right advances to the next month; right -> left goes back.
                        onHorizontalSwipe.invoke(
                            if (dragAmount > 0) HorizontalSwipeDirection.RIGHT
                            else HorizontalSwipeDirection.LEFT
                        )
                    }
                    dragAmount = 0f
                    isDragging = false
                },
                onDragCancel = {
                    dragAmount = 0f
                    isDragging = false
                },
                onHorizontalDrag = { _, amount ->
                    dragAmount += amount
                }
            )
        },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = dragOffset }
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
        AnimatedVisibility(
            visible = isDragging,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 2.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.92f),
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                tonalElevation = 4.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = null,
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { alpha = if (dragAmount < 0f) 1f else 0.4f },
                    )
                    Text(
                        modifier = Modifier.padding(horizontal = 6.dp),
                        text = swipeHint,
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { alpha = if (dragAmount > 0f) 1f else 0.4f },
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
    val eventDotColor = when {
        isSelected && isToday -> colorScheme.onPrimary
        isSelected -> colorScheme.onSecondaryContainer
        isToday -> colorScheme.onPrimaryContainer
        else -> colorScheme.primary
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressAlpha by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "calendarDayPressAlpha",
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0.85f,
        animationSpec = tween(durationMillis = 160),
        label = "calendarDayPressScale",
    )

    Box(
        modifier = modifier
            .defaultMinSize(48.dp)
            .clip(CircleShape)
            .semantics(mergeDescendants = true) {
                contentDescription = description
                role = Role.Button
                selected = isSelected
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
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
            if (pressAlpha > 0f) {
                drawCircle(
                    color = colorScheme.onSurface.copy(alpha = 0.16f * pressAlpha),
                    radius = size.minDimension / 2f * pressScale,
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
                else -> colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            },
            fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
        )
        if (rowItem.hasEvents) {
            Notifier(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 3.dp)
                    .zIndex(1f),
                color = eventDotColor,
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
