package com.solo4.calendarreminder.calendar.presentation.notes.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.DelicateDecomposeApi
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.push
import com.arkivanov.essenty.lifecycle.doOnPause
import com.arkivanov.essenty.lifecycle.doOnResume
import com.solo4.calendarreminder.calendar.presentation.notes.NotesNavTarget
import com.solo4.calendarreminder.calendar.presentation.notes.content.NotesScreen
import com.solo4.calendarreminder.calendar.presentation.notes.content.NotesViewModel
import com.solo4.core.mvi.componentScope
import com.solo4.core.mvi.decompose.DefaultLifecycleListener
import com.solo4.core.mvi.decompose.LifecycleListener
import com.solo4.core.mvi.decompose.ViewComponent
import com.solo4.core.mvi.decompose.viewModel
import org.koin.core.scope.Scope

@OptIn(DelicateDecomposeApi::class)
class NotesListComponent(
    override val componentContext: ComponentContext,
    override val navigation: StackNavigation<NotesNavTarget>,
) : ViewComponent<NotesNavTarget>,
    ComponentContext by componentContext,
    LifecycleListener by DefaultLifecycleListener(componentContext.lifecycle) {

    override val scope: Scope by componentScope()

    private val viewModel = viewModel<NotesViewModel, NotesListComponent>()

    @Composable
    fun Content(modifier: Modifier) {
        LaunchedEffect(Unit) {
            lifecycle.doOnPause {
                viewModel.flushPendingSave()
            }
            lifecycle.doOnResume {
                viewModel.refreshHistory()
            }
        }
        val screenState by viewModel.screenState.collectAsState()
        NotesScreen(
            modifier = modifier,
            screenState = screenState,
            onTextChanged = viewModel::onTextChanged,
            onTabSelected = viewModel::onTabSelected,
            onSearchQueryChanged = viewModel::onSearchQueryChanged,
            onHistoryFilterSelected = viewModel::onHistoryFilterSelected,
            onAddToHistoryClick = viewModel::onAddToHistoryClick,
            onSaveToHistoryConfirmed = viewModel::onSaveToHistoryConfirmed,
            onSaveToHistoryDismissed = viewModel::onSaveToHistoryDismissed,
            onHistoryItemClick = { historyId ->
                navigation.push(NotesNavTarget.Details(historyId))
            },
            onHistoryCompletedToggle = viewModel::setHistoryCompleted,
            onHistoryDeleteClick = viewModel::deleteHistory,
            onUndoDeleteClick = viewModel::undoDelete,
            onDeleteSnackbarDismissed = viewModel::onDeleteSnackbarDismissed,
            onLoadMoreHistory = viewModel::loadNextHistoryPage,
            onLeaveScreen = viewModel::flushPendingSave,
        )
    }

    override fun onDestroy() {
        scope.close()
    }
}
