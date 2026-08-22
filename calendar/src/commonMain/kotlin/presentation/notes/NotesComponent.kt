package com.solo4.calendarreminder.calendar.presentation.notes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.essenty.lifecycle.doOnPause
import com.solo4.calendarreminder.calendar.presentation.notes.content.NotesScreen
import com.solo4.calendarreminder.calendar.presentation.notes.content.NotesViewModel
import com.solo4.calendarreminder.calendar.presentation.root.NavTarget
import com.solo4.core.mvi.componentScope
import com.solo4.core.mvi.decompose.DefaultLifecycleListener
import com.solo4.core.mvi.decompose.LifecycleListener
import com.solo4.core.mvi.decompose.ViewComponent
import com.solo4.core.mvi.decompose.viewModel
import org.koin.core.scope.Scope

class NotesComponent(
    override val componentContext: ComponentContext,
    override val navigation: StackNavigation<NavTarget>,
) : ViewComponent<NavTarget>,
    ComponentContext by componentContext,
    LifecycleListener by DefaultLifecycleListener(componentContext.lifecycle) {

    override val scope: Scope by componentScope()

    private val viewModel = viewModel<NotesViewModel, NotesComponent>()

    @Composable
    fun Content(modifier: Modifier) {
        LaunchedEffect(Unit) {
            lifecycle.doOnPause {
                viewModel.flushPendingSave()
            }
        }
        val screenState by viewModel.screenState.collectAsState()
        NotesScreen(
            modifier = modifier,
            screenState = screenState,
            onTextChanged = viewModel::onTextChanged,
            onEntriesAccordionClick = viewModel::onEntriesAccordionClick,
            onHistoryAccordionClick = viewModel::onHistoryAccordionClick,
            onAddToHistoryClick = viewModel::onAddToHistoryClick,
            onSaveToHistoryConfirmed = viewModel::onSaveToHistoryConfirmed,
            onSaveToHistoryDismissed = viewModel::onSaveToHistoryDismissed,
            onHistoryItemClick = ::onHistoryItemClick,
            onLoadMoreHistory = viewModel::loadNextHistoryPage,
            onLeaveScreen = viewModel::flushPendingSave,
        )
    }

    private fun onHistoryItemClick(historyId: Long) {
        // TODO: open history entry details for $historyId
    }

    override fun onDestroy() {
        scope.close()
    }
}
