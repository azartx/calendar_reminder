package com.solo4.calendarreminder.calendar.presentation.notes.details.content

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.dayIdToDisplayDate
import com.solo4.calendarreminder.calendar.presentation.common.ColorPickerRow
import com.solo4.calendarreminder.calendar.presentation.notes.details.checklistItemAt
import com.solo4.calendarreminder.calendar.presentation.notes.details.state.NoteDetailsScreenState
import com.solo4.calendarreminder.shared.calendar.generated.resources.Res
import com.solo4.calendarreminder.shared.calendar.generated.resources.action_back
import com.solo4.calendarreminder.shared.calendar.generated.resources.action_cancel
import com.solo4.calendarreminder.shared.calendar.generated.resources.action_ok
import com.solo4.calendarreminder.shared.calendar.generated.resources.favourite_add_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.favourite_remove_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.ic_delete
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_color
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_create_event_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_delete_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_delete_dialog_description
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_delete_dialog_title
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_dialog_no
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_dialog_yes
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_edit_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_mark_completed
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_pin_to_day
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_pinned_to
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_save_edit_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_tags_placeholder
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_unpin
import com.solo4.core.calendar.model.ItemColor
import com.solo4.core.uicomponents.Dialog
import com.solo4.core.uicomponents.Toolbar
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteDetailsScreen(
    modifier: Modifier,
    screenState: NoteDetailsScreenState,
    onBackPressed: () -> Unit,
    onEditedTextChanged: (String) -> Unit,
    onEditedTagsChanged: (String) -> Unit,
    onColorSelected: (ItemColor) -> Unit,
    onEditClicked: () -> Unit,
    onEditSaved: () -> Unit,
    onCompletedChanged: (Boolean) -> Unit,
    onFavouriteToggle: () -> Unit,
    onPinToDayPicked: (Long) -> Unit,
    onUnpinFromDayClick: () -> Unit,
    onChecklistItemToggled: (lineIndex: Int) -> Unit,
    onDeleteClicked: () -> Unit,
    onDeleteConfirmed: () -> Unit,
    onDeleteDismissed: () -> Unit,
    onCreateEventClick: (title: String, text: String) -> Unit,
) {
    val note = screenState.note
    var showPinDatePicker by remember { mutableStateOf(false) }
    if (showPinDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = screenState.pinnedDayPickerMillis
        )
        DatePickerDialog(
            onDismissRequest = { showPinDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let(onPinToDayPicked)
                        showPinDatePicker = false
                    }
                ) {
                    Text(stringResource(Res.string.action_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDatePicker = false }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        ) {
            DatePicker(
                modifier = Modifier.align(Alignment.CenterHorizontally),
                state = datePickerState,
            )
        }
    }

    Dialog(
        title = stringResource(Res.string.notes_delete_dialog_title),
        description = stringResource(
            Res.string.notes_delete_dialog_description,
            note?.title.orEmpty(),
        ),
        isVisible = screenState.isDeleteDialogVisible,
        onConfirmClicked = onDeleteConfirmed,
        onDismissClicked = onDeleteDismissed,
        confirmText = stringResource(Res.string.notes_dialog_yes),
        dismissText = stringResource(Res.string.notes_dialog_no),
    )

    Column(modifier = modifier.fillMaxSize()) {
        Toolbar(
            title = note?.title.orEmpty(),
            onBackPressed = onBackPressed,
            backContentDescription = stringResource(Res.string.action_back),
            actions = {
                IconButton(
                    onClick = onFavouriteToggle,
                    enabled = note != null,
                ) {
                    Icon(
                        imageVector = if (note?.isFavourite == true) Icons.Filled.Star else Icons.Filled.StarBorder,
                        contentDescription = stringResource(
                            if (note?.isFavourite == true) {
                                Res.string.favourite_remove_content_desc
                            } else {
                                Res.string.favourite_add_content_desc
                            }
                        ),
                        tint = if (note?.isFavourite == true) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                IconButton(
                    onClick = {
                        note?.let { onCreateEventClick(it.title, it.text) }
                    },
                    enabled = note != null,
                ) {
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = stringResource(Res.string.notes_create_event_content_desc),
                    )
                }
                IconButton(
                    onClick = onDeleteClicked,
                    enabled = note != null,
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_delete),
                        contentDescription = stringResource(Res.string.notes_delete_content_desc),
                    )
                }
                IconButton(
                    onClick = {
                        if (screenState.isEditMode) onEditSaved() else onEditClicked()
                    },
                    enabled = note != null,
                ) {
                    Icon(
                        imageVector = if (screenState.isEditMode) Icons.Default.Done else Icons.Default.Edit,
                        contentDescription = stringResource(
                            if (screenState.isEditMode) {
                                Res.string.notes_save_edit_content_desc
                            } else {
                                Res.string.notes_edit_content_desc
                            }
                        ),
                    )
                }
            },
        )

        if (screenState.isLoading || note == null) {
            CircularProgressIndicator(
                modifier = Modifier
                    .padding(24.dp)
                    .align(Alignment.CenterHorizontally),
            )
        } else {
            Text(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                text = screenState.formattedDate,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Right,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .toggleable(
                        value = note.isCompleted,
                        role = Role.Switch,
                        onValueChange = onCompletedChanged,
                    )
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    modifier = Modifier.weight(1f),
                    text = stringResource(Res.string.notes_mark_completed),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Switch(
                    checked = note.isCompleted,
                    onCheckedChange = null,
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val pinnedDayId = note.dayId
                if (pinnedDayId == null) {
                    TextButton(onClick = { showPinDatePicker = true }) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = null,
                        )
                        Text(
                            modifier = Modifier.padding(start = 4.dp),
                            text = stringResource(Res.string.notes_pin_to_day),
                        )
                    }
                } else {
                    Text(
                        modifier = Modifier.weight(1f),
                        text = stringResource(
                            Res.string.notes_pinned_to,
                            pinnedDayId.dayIdToDisplayDate(),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = onUnpinFromDayClick) {
                        Text(stringResource(Res.string.notes_unpin))
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.notes_color),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ColorPickerRow(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp),
                    selected = note.color,
                    onColorSelected = onColorSelected,
                )
            }
            if (screenState.isEditMode) {
                TextField(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .padding(top = 4.dp, bottom = 8.dp)
                        .fillMaxWidth(),
                    value = screenState.editedTags,
                    placeholder = { Text(stringResource(Res.string.notes_tags_placeholder)) },
                    singleLine = true,
                    onValueChange = onEditedTagsChanged,
                )
                TextField(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 16.dp)
                        .weight(1f)
                        .fillMaxWidth(),
                    value = screenState.editedText,
                    onValueChange = onEditedTextChanged,
                )
            } else {
                if (note.tags.isNotEmpty()) {
                    Text(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(top = 4.dp),
                        text = note.tags.joinToString(" ") { "#$it" },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
                val lines = note.text.split('\n')
                val hasChecklist = lines.any { checklistItemAt(it) != null }
                if (hasChecklist) {
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 16.dp)
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                    ) {
                        lines.forEachIndexed { index, line ->
                            val item = checklistItemAt(line)
                            if (item != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .toggleable(
                                            value = item.checked,
                                            role = Role.Checkbox,
                                            onValueChange = { onChecklistItemToggled(index) },
                                        )
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = item.checked,
                                        onCheckedChange = null,
                                    )
                                    Text(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(start = 8.dp),
                                        text = item.text,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (item.checked) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        textDecoration = if (item.checked) TextDecoration.LineThrough else null,
                                    )
                                }
                            } else if (line.isNotBlank()) {
                                Text(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    text = line,
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 16.dp)
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        text = note.text,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }
    }
}
