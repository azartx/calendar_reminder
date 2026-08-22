package com.solo4.calendarreminder.calendar.presentation.notes.content

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.dp
import com.solo4.calendarreminder.calendar.presentation.notes.content.model.HistoryListItem
import com.solo4.calendarreminder.calendar.presentation.notes.content.state.NotesSaveStatus
import com.solo4.calendarreminder.calendar.presentation.notes.content.state.NotesScreenState
import com.solo4.calendarreminder.shared.calendar.generated.resources.Res
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_accordion_entries
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_accordion_history
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_add_to_history
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_autosave_success
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_dialog_no
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_dialog_yes
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_history_empty
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_input_placeholder
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_mark_completed
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_mark_uncompleted
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_save_to_history_dialog
import com.solo4.calendarreminder.shared.calendar.generated.resources.tab_notes
import com.solo4.core.uicomponents.Dialog
import com.solo4.core.uicomponents.Toolbar
import kotlinx.coroutines.flow.distinctUntilChanged
import org.jetbrains.compose.resources.stringResource

@Composable
fun NotesScreen(
    modifier: Modifier,
    screenState: NotesScreenState,
    onTextChanged: (String) -> Unit,
    onEntriesAccordionClick: () -> Unit,
    onHistoryAccordionClick: () -> Unit,
    onAddToHistoryClick: () -> Unit,
    onSaveToHistoryConfirmed: () -> Unit,
    onSaveToHistoryDismissed: () -> Unit,
    onHistoryItemClick: (Long) -> Unit,
    onHistoryCompletedToggle: (id: Long, isCompleted: Boolean) -> Unit,
    onLoadMoreHistory: () -> Unit,
    onLeaveScreen: () -> Unit,
) {
    DisposableEffect(Unit) {
        onDispose(onLeaveScreen)
    }

    Dialog(
        title = stringResource(Res.string.notes_save_to_history_dialog),
        description = "",
        isVisible = screenState.isSaveToHistoryDialogVisible,
        onConfirmClicked = onSaveToHistoryConfirmed,
        onDismissClicked = onSaveToHistoryDismissed,
        confirmText = stringResource(Res.string.notes_dialog_yes),
        dismissText = stringResource(Res.string.notes_dialog_no),
    )

    Column(modifier = modifier.fillMaxSize()) {
        Toolbar(title = stringResource(Res.string.tab_notes))

        NotesAccordion(
            title = stringResource(Res.string.notes_accordion_entries),
            expanded = screenState.isEntriesExpanded,
            onHeaderClick = onEntriesAccordionClick,
            modifier = if (screenState.isEntriesExpanded) Modifier.weight(1f) else Modifier,
        ) {
            EntriesAccordionContent(
                text = screenState.text,
                saveStatus = screenState.saveStatus,
                onTextChanged = onTextChanged,
                onAddToHistoryClick = onAddToHistoryClick,
            )
        }

        NotesAccordion(
            title = stringResource(Res.string.notes_accordion_history),
            expanded = screenState.isHistoryExpanded,
            onHeaderClick = onHistoryAccordionClick,
            modifier = if (screenState.isHistoryExpanded) Modifier.weight(1f) else Modifier,
        ) {
            HistoryAccordionContent(
                historyItems = screenState.historyItems,
                isHistoryLoading = screenState.isHistoryLoading,
                canLoadMoreHistory = screenState.canLoadMoreHistory,
                onHistoryItemClick = onHistoryItemClick,
                onHistoryCompletedToggle = onHistoryCompletedToggle,
                onLoadMoreHistory = onLoadMoreHistory,
            )
        }
    }
}

@Composable
private fun EntriesAccordionContent(
    text: String,
    saveStatus: NotesSaveStatus,
    onTextChanged: (String) -> Unit,
    onAddToHistoryClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(bottom = 12.dp),
    ) {
        TextField(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            value = text,
            onValueChange = onTextChanged,
            placeholder = { Text(text = stringResource(Res.string.notes_input_placeholder)) },
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedVisibility(visible = saveStatus == NotesSaveStatus.Saved) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        modifier = Modifier.padding(start = 4.dp),
                        text = stringResource(Res.string.notes_autosave_success),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            Button(
                onClick = onAddToHistoryClick,
                enabled = text.isNotBlank(),
            ) {
                Text(text = stringResource(Res.string.notes_add_to_history))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HistoryAccordionContent(
    historyItems: List<HistoryListItem>,
    isHistoryLoading: Boolean,
    canLoadMoreHistory: Boolean,
    onHistoryItemClick: (Long) -> Unit,
    onHistoryCompletedToggle: (id: Long, isCompleted: Boolean) -> Unit,
    onLoadMoreHistory: () -> Unit,
) {
    val listState = rememberLazyListState()

    LaunchedEffect(listState, historyItems, canLoadMoreHistory, isHistoryLoading) {
        snapshotFlow {
            listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index
        }
            .distinctUntilChanged()
            .collect { lastVisibleIndex ->
                val shouldLoadMore = lastVisibleIndex != null &&
                    historyItems.isNotEmpty() &&
                    lastVisibleIndex >= historyItems.lastIndex - 3 &&
                    canLoadMoreHistory &&
                    !isHistoryLoading
                if (shouldLoadMore) {
                    onLoadMoreHistory()
                }
            }
    }

    when {
        historyItems.isEmpty() && isHistoryLoading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        }
        historyItems.isEmpty() -> {
            Text(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                text = stringResource(Res.string.notes_history_empty),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        else -> {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds(),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(
                    items = historyItems,
                    key = { item ->
                        when (item) {
                            is HistoryListItem.DateHeader -> "header-${item.dayKey}"
                            is HistoryListItem.Entry -> "entry-${item.id}"
                        }
                    },
                ) { item ->
                    when (item) {
                        is HistoryListItem.DateHeader -> {
                            Text(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                text = item.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        is HistoryListItem.Entry -> {
                            HistoryEntryRow(
                                entry = item,
                                onClick = { onHistoryItemClick(item.id) },
                                onCompletedToggle = {
                                    onHistoryCompletedToggle(item.id, !item.isCompleted)
                                },
                            )
                        }
                    }
                }
                if (isHistoryLoading) {
                    item(key = "history-loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HistoryEntryRow(
    entry: HistoryListItem.Entry,
    onClick: () -> Unit,
    onCompletedToggle: () -> Unit,
) {
    var isMenuVisible by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { isMenuVisible = true },
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                modifier = Modifier.weight(1f),
                text = entry.title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (entry.isCompleted) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
            if (entry.isCompleted) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = stringResource(Res.string.notes_mark_completed),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        DropdownMenu(
            expanded = isMenuVisible,
            onDismissRequest = { isMenuVisible = false },
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(
                            if (entry.isCompleted) {
                                Res.string.notes_mark_uncompleted
                            } else {
                                Res.string.notes_mark_completed
                            },
                        ),
                    )
                },
                onClick = {
                    isMenuVisible = false
                    onCompletedToggle()
                },
            )
        }
    }
}
