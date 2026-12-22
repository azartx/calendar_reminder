package com.solo4.calendarreminder.calendar.presentation.daydetails.content

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.solo4.calendarreminder.calendar.data.model.NotesHistory
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.toDateByPattern
import com.solo4.calendarreminder.calendar.presentation.common.ColorDot
import com.solo4.calendarreminder.calendar.presentation.daydetails.content.state.DayDetailsScreenState
import com.solo4.calendarreminder.shared.calendar.generated.resources.Res
import com.solo4.calendarreminder.shared.calendar.generated.resources.action_back
import com.solo4.calendarreminder.shared.calendar.generated.resources.action_cancel
import com.solo4.calendarreminder.shared.calendar.generated.resources.action_ok
import com.solo4.calendarreminder.shared.calendar.generated.resources.day_details_all_day
import com.solo4.calendarreminder.shared.calendar.generated.resources.day_details_no_events
import com.solo4.calendarreminder.shared.calendar.generated.resources.day_details_reminder
import com.solo4.calendarreminder.shared.calendar.generated.resources.day_details_remove_dialog_description
import com.solo4.calendarreminder.shared.calendar.generated.resources.day_details_remove_dialog_title
import com.solo4.calendarreminder.shared.calendar.generated.resources.day_details_remove_event_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.event_deleted
import com.solo4.calendarreminder.shared.calendar.generated.resources.ic_delete
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_undo
import com.solo4.calendarreminder.shared.calendar.generated.resources.screen_calendar_button_add_event_label
import com.solo4.calendarreminder.shared.calendar.generated.resources.tab_notes
import com.solo4.core.calendar.model.CalendarEvent
import com.solo4.core.uicomponents.Dialog
import com.solo4.core.uicomponents.EmptyState
import com.solo4.core.uicomponents.Toolbar
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DayDetailsScreen(
    modifier: Modifier,
    screenState: DayDetailsScreenState,
    currentDate: String,
    dayId: Long,
    deletedEvent: CalendarEvent?,
    onEventDetailsClick: (event: CalendarEvent) -> Unit,
    onAddEventClick: (dayId: Long) -> Unit,
    onBackPressed: (() -> Unit),
    onRemoveEventLongTap: (eventId: Int) -> Unit,
    onUndoDeleteClick: () -> Unit,
    onDeleteSnackbarDismissed: (eventId: Int) -> Unit,
) {
    var dialogState by remember { mutableStateOf(0 to false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val deletedMessage = stringResource(Res.string.event_deleted)
    val undoLabel = stringResource(Res.string.notes_undo)
    LaunchedEffect(deletedEvent?.eventId) {
        val event = deletedEvent ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = deletedMessage,
            actionLabel = undoLabel,
            duration = SnackbarDuration.Short,
        )
        if (result == SnackbarResult.ActionPerformed) {
            onUndoDeleteClick()
        } else {
            onDeleteSnackbarDismissed(event.eventId)
        }
    }
    Dialog(
        title = stringResource(Res.string.day_details_remove_dialog_title),
        description = stringResource(Res.string.day_details_remove_dialog_description),
        isVisible = dialogState.second,
        onDismissClicked = { dialogState = 0 to false },
        onConfirmClicked = {
            onRemoveEventLongTap.invoke(dialogState.first)
            dialogState = 0 to false
        },
        confirmText = stringResource(Res.string.action_ok),
        dismissText = stringResource(Res.string.action_cancel),
    )
    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Toolbar(
                title = currentDate,
                onBackPressed = onBackPressed,
                backContentDescription = stringResource(Res.string.action_back),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (screenState) {
                    DayDetailsScreenState.Loading -> {
                        CircularProgressIndicator(modifier = Modifier.padding(top = 24.dp))
                    }
                    is DayDetailsScreenState.Content -> {
                        val events = screenState.dayEvents
                        val pinnedNotes = screenState.pinnedNotes
                        if (events.isEmpty() && pinnedNotes.isEmpty()) {
                            EmptyState(
                                message = stringResource(Res.string.day_details_no_events),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .clipToBounds(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(events, key = { "event-${it.eventId}" }) { event ->
                                    EventCard(
                                        event = event,
                                        onClick = { onEventDetailsClick.invoke(event) },
                                        onRemoveClick = { dialogState = event.eventId to true },
                                    )
                                }
                                if (pinnedNotes.isNotEmpty()) {
                                    item(key = "pinned-notes-header") {
                                        Text(
                                            modifier = Modifier.padding(top = 8.dp),
                                            text = stringResource(Res.string.tab_notes),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    items(pinnedNotes, key = { "note-${it.id}" }) { note ->
                                        PinnedNoteCard(note = note)
                                    }
                                }
                            }
                        }
                    }
                }
                Button(
                    modifier = Modifier
                        .padding(top = 8.dp, bottom = 16.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    onClick = { onAddEventClick.invoke(dayId) }
                ) {
                    Text(text = stringResource(Res.string.screen_calendar_button_add_event_label))
                }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )
    }
}

@Composable
private fun PinnedNoteCard(note: NotesHistory) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = note.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            if (note.text.isNotBlank()) {
                Text(
                    modifier = Modifier.padding(top = 4.dp),
                    text = note.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                    maxLines = 3,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EventCard(
    event: CalendarEvent,
    onClick: () -> Unit,
    onRemoveClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .combinedClickable(
                role = Role.Button,
                onLongClick = onRemoveClick,
                onClick = onClick,
            ),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ColorDot(color = event.color)
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (event.tags.isNotEmpty()) {
                    Text(
                        modifier = Modifier.padding(top = 2.dp),
                        text = event.tags.joinToString(" ") { "#$it" },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
                val timeLabel = if (event.eventTimeMillis == 0L) {
                    stringResource(Res.string.day_details_all_day)
                } else {
                    event.eventTimeMillis.toDateByPattern("HH:mm")
                }
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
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
                if (event.description.isNotBlank()) {
                    Text(
                        modifier = Modifier.padding(top = 4.dp),
                        text = event.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                    )
                }
            }
            IconButton(onClick = onRemoveClick) {
                Icon(
                    painter = painterResource(Res.drawable.ic_delete),
                    contentDescription = stringResource(Res.string.day_details_remove_event_content_desc),
                )
            }
        }
    }
}
