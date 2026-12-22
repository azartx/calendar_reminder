package com.solo4.calendarreminder.calendar.presentation.eventdetails.content

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.dayIdToDisplayDate
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.toDateByPattern
import com.solo4.calendarreminder.calendar.presentation.common.ColorDot
import com.solo4.calendarreminder.calendar.utils.shareText
import com.solo4.calendarreminder.shared.calendar.generated.resources.Res
import com.solo4.calendarreminder.shared.calendar.generated.resources.action_back
import com.solo4.calendarreminder.shared.calendar.generated.resources.action_cancel
import com.solo4.calendarreminder.shared.calendar.generated.resources.action_ok
import com.solo4.calendarreminder.shared.calendar.generated.resources.event_details_duplicate_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.event_details_edit_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.event_details_remove_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.event_details_remove_dialog_description
import com.solo4.calendarreminder.shared.calendar.generated.resources.event_details_remove_dialog_title
import com.solo4.calendarreminder.shared.calendar.generated.resources.event_details_save_template_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.event_details_share_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.event_repeats_daily
import com.solo4.calendarreminder.shared.calendar.generated.resources.event_repeats_monthly
import com.solo4.calendarreminder.shared.calendar.generated.resources.event_repeats_until
import com.solo4.calendarreminder.shared.calendar.generated.resources.event_repeats_weekly
import com.solo4.calendarreminder.shared.calendar.generated.resources.event_repeats_yearly
import com.solo4.calendarreminder.shared.calendar.generated.resources.favourite_add_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.favourite_remove_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.ic_delete
import com.solo4.calendarreminder.shared.calendar.generated.resources.template_saved
import com.solo4.calendarreminder.shared.calendar.generated.resources.reminder_at_time
import com.solo4.calendarreminder.shared.calendar.generated.resources.reminder_before_days
import com.solo4.calendarreminder.shared.calendar.generated.resources.reminder_before_hours
import com.solo4.calendarreminder.shared.calendar.generated.resources.reminder_before_minutes
import com.solo4.core.calendar.model.CalendarEvent
import com.solo4.core.calendar.model.Millis
import com.solo4.core.calendar.model.RepeatFrequency
import com.solo4.core.uicomponents.Dialog
import com.solo4.core.uicomponents.MarkdownText
import com.solo4.core.uicomponents.Toolbar
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun EventDetailsScreen(
    modifier: Modifier,
    event: CalendarEvent,
    templateSavedToken: Int,
    onFavouriteToggle: () -> Unit,
    onSaveTemplateClick: () -> Unit,
    onEditClick: () -> Unit,
    onDuplicateClick: () -> Unit,
    onBackPressed: () -> Unit,
    onRemoveEventClick: () -> Unit,
) {
    var isDialogVisible by remember { mutableStateOf(value = false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val templateSavedMessage = stringResource(Res.string.template_saved)
    LaunchedEffect(templateSavedToken) {
        if (templateSavedToken > 0) {
            snackbarHostState.showSnackbar(
                message = templateSavedMessage,
                duration = SnackbarDuration.Short,
            )
        }
    }

    Dialog(
        title = stringResource(Res.string.event_details_remove_dialog_title),
        description = stringResource(Res.string.event_details_remove_dialog_description, event.title),
        isVisible = isDialogVisible,
        onDismissClicked = { isDialogVisible = false },
        onConfirmClicked = {
            onRemoveEventClick.invoke()
            isDialogVisible = false
        },
        confirmText = stringResource(Res.string.action_ok),
        dismissText = stringResource(Res.string.action_cancel),
    )
    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Toolbar(
                title = event.title,
                onBackPressed = onBackPressed,
                backContentDescription = stringResource(Res.string.action_back),
                actions = {
                    IconButton(onClick = onFavouriteToggle) {
                        Icon(
                            imageVector = if (event.isFavourite) Icons.Filled.Star else Icons.Filled.StarBorder,
                            contentDescription = stringResource(
                                if (event.isFavourite) {
                                    Res.string.favourite_remove_content_desc
                                } else {
                                    Res.string.favourite_add_content_desc
                                }
                            ),
                            tint = if (event.isFavourite) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                    IconButton(onClick = onSaveTemplateClick) {
                        Icon(
                            imageVector = Icons.Default.BookmarkAdd,
                            contentDescription = stringResource(Res.string.event_details_save_template_content_desc)
                        )
                    }
                    IconButton(onClick = { shareText(event.toShareText()) }) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = stringResource(Res.string.event_details_share_content_desc)
                        )
                    }
                    IconButton(onClick = onDuplicateClick) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = stringResource(Res.string.event_details_duplicate_content_desc)
                        )
                    }
                    IconButton(onClick = { isDialogVisible = true }) {
                        Icon(
                            painterResource(Res.drawable.ic_delete),
                            contentDescription = stringResource(Res.string.event_details_remove_content_desc)
                        )
                    }
                    IconButton(onClick = onEditClick) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = stringResource(Res.string.event_details_edit_content_desc)
                        )
                    }
                }
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ColorDot(color = event.color)
                    Text(
                        text = if (event.eventTimeMillis == 0L) {
                            event.dayMillis.dayIdToDisplayDate()
                        } else {
                            event.eventTimeMillis.toDateByPattern("dd.MM.yyyy HH:mm")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End
                    )
                }
                if (event.tags.isNotEmpty()) {
                    Text(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .fillMaxWidth(),
                        text = event.tags.joinToString(" ") { "#$it" },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        textAlign = TextAlign.End,
                    )
                }
                val reminderLabels = event.reminderLabels()
                if (reminderLabels.isNotEmpty()) {
                    Text(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .fillMaxWidth(),
                        text = reminderLabels.joinToString(" · "),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.End
                    )
                }
                val repeatLabel = event.repeatLabel()
                if (repeatLabel != null) {
                    Text(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .fillMaxWidth(),
                        text = repeatLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.End
                    )
                }
                MarkdownText(
                    markdown = event.description,
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .weight(1f)
                        .fillMaxWidth(),
                )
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

private fun CalendarEvent.toShareText(): String {
    val dateText = if (eventTimeMillis == 0L) {
        dayMillis.dayIdToDisplayDate()
    } else {
        eventTimeMillis.toDateByPattern("dd.MM.yyyy HH:mm")
    }
    return buildString {
        append(title)
        if (dateText.isNotBlank()) {
            append('\n')
            append(dateText)
        }
        if (description.isNotBlank()) {
            append("\n\n")
            append(description)
        }
    }
}

@Composable
private fun CalendarEvent.repeatLabel(): String? {
    if (repeatFrequency == RepeatFrequency.NONE) return null
    val baseLabel = when (repeatFrequency) {
        RepeatFrequency.NONE -> return null
        RepeatFrequency.DAILY -> stringResource(Res.string.event_repeats_daily)
        RepeatFrequency.WEEKLY -> stringResource(Res.string.event_repeats_weekly)
        RepeatFrequency.MONTHLY -> stringResource(Res.string.event_repeats_monthly)
        RepeatFrequency.YEARLY -> stringResource(Res.string.event_repeats_yearly)
    }
    val endDayId = repeatEndDayId ?: return baseLabel
    return "$baseLabel ${stringResource(Res.string.event_repeats_until, endDayId.dayIdToDisplayDate())}"
}

@Composable
private fun CalendarEvent.reminderLabels(): List<String> {
    if (eventTimeMillis == 0L) return emptyList()
    return reminderOffsets.map { offsetMillis ->
        val offset = Millis.entries.firstOrNull { it != Millis.NONE && it.millis == offsetMillis }
            ?: Millis.AT_TIME
        val minutes = offset.toMinutes()
        when {
            offset == Millis.AT_TIME -> stringResource(Res.string.reminder_at_time)
            minutes < 60L -> stringResource(Res.string.reminder_before_minutes, minutes.toInt())
            minutes < 24L * 60L -> stringResource(Res.string.reminder_before_hours, (minutes / 60L).toInt())
            else -> stringResource(Res.string.reminder_before_days, (minutes / (24L * 60L)).toInt())
        }
    }
}
