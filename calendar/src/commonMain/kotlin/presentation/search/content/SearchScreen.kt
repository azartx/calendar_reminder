package com.solo4.calendarreminder.calendar.presentation.search.content

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.solo4.calendarreminder.calendar.data.model.NotesHistory
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.dayIdToDisplayDate
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.toDateByPattern
import com.solo4.calendarreminder.calendar.presentation.common.ColorDot
import com.solo4.calendarreminder.shared.calendar.generated.resources.Res
import com.solo4.calendarreminder.shared.calendar.generated.resources.action_back
import com.solo4.calendarreminder.shared.calendar.generated.resources.search_clear_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.search_empty
import com.solo4.calendarreminder.shared.calendar.generated.resources.search_events
import com.solo4.calendarreminder.shared.calendar.generated.resources.search_hint
import com.solo4.calendarreminder.shared.calendar.generated.resources.search_notes
import com.solo4.calendarreminder.shared.calendar.generated.resources.search_placeholder
import com.solo4.calendarreminder.shared.calendar.generated.resources.search_title
import com.solo4.core.calendar.model.CalendarEvent
import com.solo4.core.uicomponents.EmptyState
import com.solo4.core.uicomponents.Toolbar
import org.jetbrains.compose.resources.stringResource

@Composable
fun SearchScreen(
    modifier: Modifier,
    screenState: SearchScreenState,
    onQueryChanged: (String) -> Unit,
    onEventClick: (CalendarEvent) -> Unit,
    onNoteClick: (Long) -> Unit,
    onBackPressed: () -> Unit,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Toolbar(
            title = stringResource(Res.string.search_title),
            onBackPressed = onBackPressed,
            backContentDescription = stringResource(Res.string.action_back),
        )
        OutlinedTextField(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            value = screenState.query,
            onValueChange = onQueryChanged,
            singleLine = true,
            placeholder = { Text(stringResource(Res.string.search_placeholder)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                )
            },
            trailingIcon = {
                if (screenState.query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChanged("") }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(Res.string.search_clear_content_desc),
                        )
                    }
                }
            },
        )
        when {
            screenState.query.isBlank() -> {
                CenteredMessage(
                    text = stringResource(Res.string.search_hint),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
            }
            screenState.isSearching && screenState.events.isEmpty() && screenState.notes.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
            screenState.events.isEmpty() && screenState.notes.isEmpty() -> {
                CenteredMessage(
                    text = stringResource(Res.string.search_empty),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 16.dp,
                        vertical = 8.dp,
                    ),
                ) {
                    if (screenState.events.isNotEmpty()) {
                        item(key = "events-header") {
                            SectionHeader(stringResource(Res.string.search_events))
                        }
                        items(screenState.events, key = { "event-${it.eventId}" }) { event ->
                            SearchEventRow(
                                event = event,
                                onClick = { onEventClick(event) },
                            )
                        }
                    }
                    if (screenState.notes.isNotEmpty()) {
                        item(key = "notes-header") {
                            SectionHeader(stringResource(Res.string.search_notes))
                        }
                        items(screenState.notes, key = { "note-${it.id}" }) { note ->
                            SearchNoteRow(
                                note = note,
                                onClick = { onNoteClick(note.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CenteredMessage(
    text: String,
    modifier: Modifier = Modifier,
) {
    EmptyState(
        message = text,
        modifier = modifier,
    )
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        modifier = Modifier.padding(top = 4.dp),
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun SearchEventRow(
    event: CalendarEvent,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            val dateText = if (event.eventTimeMillis == 0L) {
                event.dayMillis.dayIdToDisplayDate()
            } else {
                event.eventTimeMillis.toDateByPattern("dd.MM.yyyy HH:mm")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                ColorDot(color = event.color)
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                modifier = Modifier.padding(top = 2.dp),
                text = event.title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
            )
            if (event.tags.isNotEmpty()) {
                Text(
                    modifier = Modifier.padding(top = 2.dp),
                    text = event.tags.joinToString(" ") { "#$it" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                )
            }
            if (event.description.isNotBlank()) {
                Text(
                    modifier = Modifier.padding(top = 2.dp),
                    text = event.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun SearchNoteRow(
    note: NotesHistory,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ColorDot(color = note.color)
                Text(
                    text = note.createdAtMillis.toDateByPattern("dd.MM.yyyy HH:mm"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                modifier = Modifier.padding(top = 2.dp),
                text = note.title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
            )
            if (note.tags.isNotEmpty()) {
                Text(
                    modifier = Modifier.padding(top = 2.dp),
                    text = note.tags.joinToString(" ") { "#$it" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                )
            }
            if (note.text.isNotBlank()) {
                Text(
                    modifier = Modifier.padding(top = 2.dp),
                    text = note.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}
