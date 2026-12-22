package com.solo4.calendarreminder.calendar.presentation.notes.content

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.solo4.calendarreminder.calendar.presentation.notes.content.model.HistoryListItem
import com.solo4.calendarreminder.calendar.presentation.notes.content.state.NotesHistoryFilter
import com.solo4.calendarreminder.calendar.presentation.notes.content.state.NotesSaveStatus
import com.solo4.calendarreminder.calendar.presentation.notes.content.state.NotesScreenState
import com.solo4.calendarreminder.calendar.presentation.notes.content.state.NotesTab
import com.solo4.calendarreminder.calendar.presentation.common.ColorDot
import com.solo4.calendarreminder.shared.calendar.generated.resources.Res
import com.solo4.calendarreminder.shared.calendar.generated.resources.favourite_label
import com.solo4.calendarreminder.shared.calendar.generated.resources.ic_delete
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_accordion_entries
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_accordion_history
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_add_to_history
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_autosave_success
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_delete_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_deleted
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_dialog_no
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_dialog_yes
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_filter_active
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_filter_all
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_filter_completed
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_history_empty
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_input_placeholder
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_mark_completed
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_mark_uncompleted
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_save_to_history_dialog
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_search_placeholder
import com.solo4.calendarreminder.shared.calendar.generated.resources.notes_undo
import com.solo4.calendarreminder.shared.calendar.generated.resources.search_clear_content_desc
import com.solo4.calendarreminder.shared.calendar.generated.resources.tab_notes
import com.solo4.core.uicomponents.Dialog
import com.solo4.core.uicomponents.EmptyState
import com.solo4.core.uicomponents.Toolbar
import kotlinx.coroutines.flow.distinctUntilChanged
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun NotesScreen(
    modifier: Modifier,
    screenState: NotesScreenState,
    onTextChanged: (String) -> Unit,
    onTabSelected: (NotesTab) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onHistoryFilterSelected: (NotesHistoryFilter) -> Unit,
    onAddToHistoryClick: () -> Unit,
    onSaveToHistoryConfirmed: () -> Unit,
    onSaveToHistoryDismissed: () -> Unit,
    onHistoryItemClick: (Long) -> Unit,
    onHistoryCompletedToggle: (id: Long, isCompleted: Boolean) -> Unit,
    onHistoryDeleteClick: (Long) -> Unit,
    onUndoDeleteClick: () -> Unit,
    onDeleteSnackbarDismissed: (Long) -> Unit,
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

    val snackbarHostState = remember { SnackbarHostState() }
    val deletedMessage = stringResource(Res.string.notes_deleted)
    val undoLabel = stringResource(Res.string.notes_undo)
    val deletedNote = screenState.deletedNote
    LaunchedEffect(deletedNote?.id) {
        if (deletedNote == null) return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = deletedMessage,
            actionLabel = undoLabel,
            duration = SnackbarDuration.Short,
        )
        if (result == SnackbarResult.ActionPerformed) {
            onUndoDeleteClick()
        } else {
            onDeleteSnackbarDismissed(deletedNote.id)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Toolbar(title = stringResource(Res.string.tab_notes))
            PrimaryTabRow(
                selectedTabIndex = if (screenState.selectedTab == NotesTab.Entries) 0 else 1,
            ) {
                Tab(
                    selected = screenState.selectedTab == NotesTab.Entries,
                    onClick = { onTabSelected(NotesTab.Entries) },
                    text = { Text(stringResource(Res.string.notes_accordion_entries)) },
                )
                Tab(
                    selected = screenState.selectedTab == NotesTab.History,
                    onClick = { onTabSelected(NotesTab.History) },
                    text = { Text(stringResource(Res.string.notes_accordion_history)) },
                )
            }
            when (screenState.selectedTab) {
                NotesTab.Entries -> EntriesContent(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    text = screenState.text,
                    saveStatus = screenState.saveStatus,
                    onTextChanged = onTextChanged,
                    onAddToHistoryClick = onAddToHistoryClick,
                )
                NotesTab.History -> HistoryTabContent(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    screenState = screenState,
                    onSearchQueryChanged = onSearchQueryChanged,
                    onHistoryFilterSelected = onHistoryFilterSelected,
                    onHistoryItemClick = onHistoryItemClick,
                    onHistoryCompletedToggle = onHistoryCompletedToggle,
                    onHistoryDeleteClick = onHistoryDeleteClick,
                    onLoadMoreHistory = onLoadMoreHistory,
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

@Composable
private fun EntriesContent(
    modifier: Modifier,
    text: String,
    saveStatus: NotesSaveStatus,
    onTextChanged: (String) -> Unit,
    onAddToHistoryClick: () -> Unit,
) {
    Column(
        modifier = modifier.padding(horizontal = 16.dp).padding(top = 12.dp, bottom = 12.dp),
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

@Composable
private fun HistoryTabContent(
    modifier: Modifier,
    screenState: NotesScreenState,
    onSearchQueryChanged: (String) -> Unit,
    onHistoryFilterSelected: (NotesHistoryFilter) -> Unit,
    onHistoryItemClick: (Long) -> Unit,
    onHistoryCompletedToggle: (id: Long, isCompleted: Boolean) -> Unit,
    onHistoryDeleteClick: (Long) -> Unit,
    onLoadMoreHistory: () -> Unit,
) {
    Column(modifier = modifier) {
        OutlinedTextField(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            value = screenState.searchQuery,
            onValueChange = onSearchQueryChanged,
            singleLine = true,
            placeholder = { Text(stringResource(Res.string.notes_search_placeholder)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                )
            },
            trailingIcon = {
                if (screenState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChanged("") }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(Res.string.search_clear_content_desc),
                        )
                    }
                }
            },
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NotesHistoryFilter.entries.forEach { filter ->
                val labelRes = when (filter) {
                    NotesHistoryFilter.All -> Res.string.notes_filter_all
                    NotesHistoryFilter.Active -> Res.string.notes_filter_active
                    NotesHistoryFilter.Completed -> Res.string.notes_filter_completed
                }
                FilterChip(
                    selected = screenState.historyFilter == filter,
                    onClick = { onHistoryFilterSelected(filter) },
                    label = { Text(stringResource(labelRes)) },
                )
            }
        }
        HistoryList(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(top = 4.dp),
            historyItems = screenState.historyItems,
            isHistoryLoading = screenState.isHistoryLoading,
            canLoadMoreHistory = screenState.canLoadMoreHistory,
            onHistoryItemClick = onHistoryItemClick,
            onHistoryCompletedToggle = onHistoryCompletedToggle,
            onHistoryDeleteClick = onHistoryDeleteClick,
            onLoadMoreHistory = onLoadMoreHistory,
        )
    }
}

@Composable
private fun HistoryList(
    modifier: Modifier,
    historyItems: List<HistoryListItem>,
    isHistoryLoading: Boolean,
    canLoadMoreHistory: Boolean,
    onHistoryItemClick: (Long) -> Unit,
    onHistoryCompletedToggle: (id: Long, isCompleted: Boolean) -> Unit,
    onHistoryDeleteClick: (Long) -> Unit,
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
                modifier = modifier,
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        }
        historyItems.isEmpty() -> {
            EmptyState(
                message = stringResource(Res.string.notes_history_empty),
                modifier = modifier,
            )
        }
        else -> {
            LazyColumn(
                modifier = modifier.clipToBounds(),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = 16.dp,
                ),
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
                                    .padding(horizontal = 4.dp, vertical = 8.dp),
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
                                onDeleteClick = { onHistoryDeleteClick(item.id) },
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

@Composable
private fun HistoryEntryRow(
    entry: HistoryListItem.Entry,
    onClick: () -> Unit,
    onCompletedToggle: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(start = 16.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ColorDot(color = entry.color)
            if (entry.isFavourite) {
                Icon(
                    modifier = Modifier.padding(end = 4.dp),
                    imageVector = Icons.Filled.Star,
                    contentDescription = stringResource(Res.string.favourite_label),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (entry.isCompleted) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    textDecoration = if (entry.isCompleted) TextDecoration.LineThrough else null,
                )
                if (entry.tags.isNotEmpty()) {
                    Text(
                        modifier = Modifier.padding(top = 2.dp),
                        text = entry.tags.joinToString(" ") { "#$it" },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                    )
                }
            }
            IconButton(onClick = onCompletedToggle) {
                Icon(
                    imageVector = if (entry.isCompleted) {
                        Icons.Filled.CheckCircle
                    } else {
                        Icons.Filled.RadioButtonUnchecked
                    },
                    contentDescription = stringResource(
                        if (entry.isCompleted) Res.string.notes_mark_uncompleted
                        else Res.string.notes_mark_completed
                    ),
                    tint = if (entry.isCompleted) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            IconButton(onClick = onDeleteClick) {
                Icon(
                    painter = painterResource(Res.drawable.ic_delete),
                    contentDescription = stringResource(Res.string.notes_delete_content_desc),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
