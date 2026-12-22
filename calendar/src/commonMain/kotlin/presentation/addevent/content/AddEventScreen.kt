package com.solo4.calendarreminder.calendar.presentation.addevent.content

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.solo4.calendarreminder.calendar.data.model.EventTemplate
import com.solo4.calendarreminder.calendar.presentation.addevent.content.state.AddEventErrorState
import com.solo4.calendarreminder.calendar.presentation.addevent.content.state.AddEventScreenState
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.dayIdToDisplayDate
import com.solo4.calendarreminder.calendar.presentation.common.ColorPickerRow
import com.solo4.calendarreminder.shared.calendar.generated.resources.Res
import com.solo4.calendarreminder.shared.calendar.generated.resources.action_back
import com.solo4.calendarreminder.shared.calendar.generated.resources.action_cancel
import com.solo4.calendarreminder.shared.calendar.generated.resources.action_ok
import com.solo4.calendarreminder.shared.calendar.generated.resources.add_event_color
import com.solo4.calendarreminder.shared.calendar.generated.resources.add_event_description_placeholder
import com.solo4.calendarreminder.shared.calendar.generated.resources.add_event_pick_date_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.add_event_preview_markdown_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.add_event_quick_input_apply_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.add_event_quick_input_error
import com.solo4.calendarreminder.shared.calendar.generated.resources.add_event_quick_input_placeholder
import com.solo4.calendarreminder.shared.calendar.generated.resources.add_event_remind_before
import com.solo4.calendarreminder.shared.calendar.generated.resources.add_event_remind_before_hint
import com.solo4.calendarreminder.shared.calendar.generated.resources.add_event_repeat
import com.solo4.calendarreminder.shared.calendar.generated.resources.add_event_repeat_clear_end_date
import com.solo4.calendarreminder.shared.calendar.generated.resources.add_event_repeat_end_error
import com.solo4.calendarreminder.shared.calendar.generated.resources.add_event_repeat_end_none
import com.solo4.calendarreminder.shared.calendar.generated.resources.add_event_repeat_until
import com.solo4.calendarreminder.shared.calendar.generated.resources.add_event_save_error
import com.solo4.calendarreminder.shared.calendar.generated.resources.add_event_send_notification
import com.solo4.calendarreminder.shared.calendar.generated.resources.add_event_set_time
import com.solo4.calendarreminder.shared.calendar.generated.resources.add_event_show_source_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.add_event_submit
import com.solo4.calendarreminder.shared.calendar.generated.resources.add_event_tags_placeholder
import com.solo4.calendarreminder.shared.calendar.generated.resources.add_event_template_delete_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.add_event_templates
import com.solo4.calendarreminder.shared.calendar.generated.resources.add_event_title
import com.solo4.calendarreminder.shared.calendar.generated.resources.add_event_title_placeholder
import com.solo4.calendarreminder.shared.calendar.generated.resources.edit_event_title
import com.solo4.calendarreminder.shared.calendar.generated.resources.ic_clock
import com.solo4.calendarreminder.shared.calendar.generated.resources.reminder_at_time
import com.solo4.calendarreminder.shared.calendar.generated.resources.reminder_before_days
import com.solo4.calendarreminder.shared.calendar.generated.resources.reminder_before_hours
import com.solo4.calendarreminder.shared.calendar.generated.resources.reminder_before_minutes
import com.solo4.calendarreminder.shared.calendar.generated.resources.repeat_daily
import com.solo4.calendarreminder.shared.calendar.generated.resources.repeat_monthly
import com.solo4.calendarreminder.shared.calendar.generated.resources.repeat_none
import com.solo4.calendarreminder.shared.calendar.generated.resources.repeat_weekly
import com.solo4.calendarreminder.shared.calendar.generated.resources.repeat_yearly
import com.solo4.core.calendar.model.ItemColor
import com.solo4.core.calendar.model.Millis
import com.solo4.core.calendar.model.RepeatFrequency
import com.solo4.core.uicomponents.MarkdownEditor
import com.solo4.core.uicomponents.Toolbar
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEventScreen(
    modifier: Modifier,
    screenState: AddEventScreenState,
    errorState: AddEventErrorState,
    datePickerState: DatePickerState,
    timePickerState: TimePickerState,
    repeatEndDatePickerState: DatePickerState,
    scheduleBeforeMillis: List<Millis>,
    isEditMode: Boolean,
    templates: List<EventTemplate>,
    onTemplateSelected: (EventTemplate) -> Unit,
    onTemplateDeleteClicked: (Long) -> Unit,
    onDatePickerConfirmClick: () -> Unit,
    onDatePickerDismissClick: () -> Unit,
    onTimePickerConfirmClick: () -> Unit,
    onTimePickerDismissClick: () -> Unit,
    onSchedulingFilterChipClicked: (Millis) -> Unit,
    onRepeatFrequencySelected: (RepeatFrequency) -> Unit,
    onRepeatEndDateConfirmed: () -> Unit,
    onRepeatEndDateCleared: () -> Unit,
    onQuickInputApplied: (String) -> Boolean,
    onTagsChanged: (String) -> Unit,
    onColorSelected: (ItemColor) -> Unit,
    onTitleTextFieldChanged: (String) -> Unit,
    onDescriptionTextFieldChanged: (String) -> Unit,
    onDatePickerButtonPressed: () -> Unit,
    onTimeEnabledChanged: (Boolean) -> Unit,
    onNotificationEnabledChanged: (Boolean) -> Unit,
    onSubmitButtonClicked: () -> Unit,
    onBackPressed: () -> Unit,
) {
    var isMarkdownPreviewEnabled by remember { mutableStateOf(false) }
    var isRepeatEndPickerVisible by remember { mutableStateOf(false) }
    var quickInputText by remember { mutableStateOf("") }
    var isQuickInputError by remember { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxSize()) {
        Toolbar(
            title = stringResource(
                if (isEditMode) Res.string.edit_event_title else Res.string.add_event_title
            ),
            onBackPressed = onBackPressed,
            backContentDescription = stringResource(Res.string.action_back),
        )
        if (screenState.isDatePickerVisible) {
            DatePickerDialog(
                onDismissRequest = onDatePickerDismissClick,
                confirmButton = {
                    TextButton(onClick = onDatePickerConfirmClick) {
                        Text(text = stringResource(Res.string.action_ok))
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDatePickerDismissClick) {
                        Text(text = stringResource(Res.string.action_cancel))
                    }
                },
            ) {
                DatePicker(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    state = datePickerState
                )
            }
        }

        if (screenState.isTimePickerVisible) {
            DatePickerDialog(
                onDismissRequest = onTimePickerDismissClick,
                confirmButton = {
                    TextButton(onClick = onTimePickerConfirmClick) {
                        Text(text = stringResource(Res.string.action_ok))
                    }
                },
                dismissButton = {
                    TextButton(onClick = onTimePickerDismissClick) {
                        Text(text = stringResource(Res.string.action_cancel))
                    }
                },
            ) {
                TimePicker(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 10.dp),
                    state = timePickerState
                )
            }
        }

        if (isRepeatEndPickerVisible) {
            DatePickerDialog(
                onDismissRequest = { isRepeatEndPickerVisible = false },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onRepeatEndDateConfirmed()
                            isRepeatEndPickerVisible = false
                        }
                    ) {
                        Text(text = stringResource(Res.string.action_ok))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { isRepeatEndPickerVisible = false }) {
                        Text(text = stringResource(Res.string.action_cancel))
                    }
                },
            ) {
                DatePicker(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    state = repeatEndDatePickerState,
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            TextField(
                modifier = Modifier.fillMaxWidth(),
                value = quickInputText,
                placeholder = {
                    Text(text = stringResource(Res.string.add_event_quick_input_placeholder))
                },
                singleLine = true,
                isError = isQuickInputError,
                onValueChange = {
                    quickInputText = it
                    isQuickInputError = false
                },
                trailingIcon = {
                    IconButton(
                        onClick = {
                            if (onQuickInputApplied(quickInputText)) {
                                quickInputText = ""
                                isQuickInputError = false
                            } else {
                                isQuickInputError = true
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = stringResource(
                                Res.string.add_event_quick_input_apply_content_desc
                            ),
                        )
                    }
                },
            )
            if (isQuickInputError) {
                Text(
                    modifier = Modifier.padding(top = 2.dp),
                    text = stringResource(Res.string.add_event_quick_input_error),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (templates.isNotEmpty()) {
                Text(
                    modifier = Modifier.padding(top = 4.dp),
                    text = stringResource(Res.string.add_event_templates),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(templates, key = { it.id }) { template ->
                        InputChip(
                            selected = false,
                            onClick = { onTemplateSelected(template) },
                            label = {
                                Text(
                                    text = template.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { onTemplateDeleteClicked(template.id) },
                                ) {
                                    Icon(
                                        modifier = Modifier.size(16.dp),
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = stringResource(
                                            Res.string.add_event_template_delete_content_desc,
                                            template.title,
                                        ),
                                    )
                                }
                            },
                        )
                    }
                }
            }
            TextField(
                modifier = Modifier.fillMaxWidth(),
                value = screenState.title,
                placeholder = { Text(text = stringResource(Res.string.add_event_title_placeholder)) },
                isError = !errorState.isTitleValid,
                singleLine = true,
                onValueChange = onTitleTextFieldChanged
            )
            TextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                value = screenState.tagsText,
                placeholder = { Text(text = stringResource(Res.string.add_event_tags_placeholder)) },
                singleLine = true,
                onValueChange = onTagsChanged
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.add_event_color),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ColorPickerRow(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp),
                    selected = screenState.color,
                    onColorSelected = onColorSelected,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            MarkdownEditor(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                value = screenState.description,
                isPreviewEnabled = isMarkdownPreviewEnabled,
                onPreviewEnabledChange = { isMarkdownPreviewEnabled = it },
                onValueChange = onDescriptionTextFieldChanged,
                isError = !errorState.isDescriptionValid,
                placeholder = stringResource(Res.string.add_event_description_placeholder),
                previewContentDescription = stringResource(Res.string.add_event_preview_markdown_content_desc),
                showSourceContentDescription = stringResource(Res.string.add_event_show_source_content_desc),
            )

            Spacer(modifier = Modifier.height(12.dp))

            TextField(
                modifier = Modifier.fillMaxWidth(),
                value = screenState.selectedDate,
                readOnly = true,
                onValueChange = {},
                trailingIcon = {
                    IconButton(onClick = onDatePickerButtonPressed) {
                        Icon(
                            painter = painterResource(resource = Res.drawable.ic_clock),
                            contentDescription = stringResource(
                                Res.string.add_event_pick_date_content_desc
                            ),
                        )
                    }
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .toggleable(
                        value = screenState.isTimeEnabled,
                        role = Role.Switch,
                        onValueChange = onTimeEnabledChanged,
                    )
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    modifier = Modifier.weight(1f),
                    text = stringResource(Res.string.add_event_set_time),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Switch(
                    checked = screenState.isTimeEnabled,
                    onCheckedChange = null,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .toggleable(
                        value = screenState.isNotificationEnabled,
                        role = Role.Switch,
                        onValueChange = onNotificationEnabledChanged,
                    )
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    modifier = Modifier.weight(1f),
                    text = stringResource(Res.string.add_event_send_notification),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Switch(
                    checked = screenState.isNotificationEnabled,
                    onCheckedChange = null,
                )
            }

            if (screenState.isNotificationEnabled) {
                Text(
                    modifier = Modifier.padding(top = 8.dp),
                    text = stringResource(Res.string.add_event_remind_before),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    modifier = Modifier.padding(top = 2.dp),
                    text = stringResource(Res.string.add_event_remind_before_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .padding(vertical = 8.dp)
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    scheduleBeforeMillis.forEach { millis ->
                        FilterChip(
                            selected = millis in screenState.selectedScheduleBeforeMillis,
                            onClick = { onSchedulingFilterChipClicked.invoke(millis) },
                            label = { Text(text = reminderLabel(millis)) }
                        )
                    }
                }
            }

            Text(
                modifier = Modifier.padding(top = 12.dp),
                text = stringResource(Res.string.add_event_repeat),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .padding(vertical = 8.dp)
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RepeatFrequency.entries.forEach { frequency ->
                    FilterChip(
                        selected = screenState.repeatFrequency == frequency,
                        onClick = { onRepeatFrequencySelected(frequency) },
                        label = { Text(text = repeatLabel(frequency)) },
                    )
                }
            }
            if (screenState.repeatFrequency != RepeatFrequency.NONE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { isRepeatEndPickerVisible = true }) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = null,
                        )
                        Text(
                            modifier = Modifier.padding(start = 4.dp),
                            text = screenState.repeatEndDayId?.let { dayId ->
                                stringResource(Res.string.add_event_repeat_until, dayId.dayIdToDisplayDate())
                            } ?: stringResource(Res.string.add_event_repeat_end_none),
                        )
                    }
                    if (screenState.repeatEndDayId != null) {
                        TextButton(onClick = onRepeatEndDateCleared) {
                            Text(text = stringResource(Res.string.add_event_repeat_clear_end_date))
                        }
                    }
                }
                if (!errorState.isRepeatEndValid) {
                    Text(
                        modifier = Modifier.padding(top = 4.dp),
                        text = stringResource(Res.string.add_event_repeat_end_error),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            if (screenState.isSaveError) {
                Text(
                    modifier = Modifier.padding(top = 8.dp),
                    text = stringResource(Res.string.add_event_save_error),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            Button(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                shape = RoundedCornerShape(12.dp),
                onClick = onSubmitButtonClicked
            ) {
                Text(text = stringResource(Res.string.add_event_submit))
            }
        }
    }
}

@Composable
private fun repeatLabel(frequency: RepeatFrequency): String {
    return when (frequency) {
        RepeatFrequency.NONE -> stringResource(Res.string.repeat_none)
        RepeatFrequency.DAILY -> stringResource(Res.string.repeat_daily)
        RepeatFrequency.WEEKLY -> stringResource(Res.string.repeat_weekly)
        RepeatFrequency.MONTHLY -> stringResource(Res.string.repeat_monthly)
        RepeatFrequency.YEARLY -> stringResource(Res.string.repeat_yearly)
    }
}

@Composable
private fun reminderLabel(millis: Millis): String {
    return when {
        millis == Millis.AT_TIME -> stringResource(Res.string.reminder_at_time)
        millis.toMinutes() < 60L -> stringResource(Res.string.reminder_before_minutes, millis.toMinutes().toInt())
        millis.toMinutes() < 24L * 60L -> stringResource(Res.string.reminder_before_hours, (millis.toMinutes() / 60L).toInt())
        else -> stringResource(Res.string.reminder_before_days, (millis.toMinutes() / (24L * 60L)).toInt())
    }
}
