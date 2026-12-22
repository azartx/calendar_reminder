package com.solo4.calendarreminder.calendar.presentation.notes.details

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.pop
import com.solo4.calendarreminder.calendar.presentation.notes.NotesNavTarget
import com.solo4.calendarreminder.calendar.presentation.notes.details.content.NoteDetailsScreen
import com.solo4.calendarreminder.calendar.presentation.notes.details.model.NoteHistoryIdParam
import com.solo4.core.mvi.componentScope
import com.solo4.core.mvi.decompose.DefaultLifecycleListener
import com.solo4.core.mvi.decompose.LifecycleListener
import com.solo4.core.mvi.decompose.ViewComponent
import com.solo4.core.mvi.decompose.viewModel
import org.koin.core.parameter.parametersOf
import org.koin.core.scope.Scope

class NoteDetailsComponent(
    override val componentContext: ComponentContext,
    override val navigation: StackNavigation<NotesNavTarget>,
    historyId: Long,
    private val onCreateEventFromNote: (title: String, text: String) -> Unit,
) : ViewComponent<NotesNavTarget>,
    ComponentContext by componentContext,
    LifecycleListener by DefaultLifecycleListener(componentContext.lifecycle) {

    override val scope: Scope by componentScope()

    private val viewModel = viewModel<NoteDetailsViewModel, NoteDetailsComponent> {
        parametersOf(NoteHistoryIdParam(historyId))
    }.apply {
        registerOnBackEvent { navigation.pop() }
    }

    @Composable
    fun Content(modifier: Modifier) {
        val screenState by viewModel.screenState.collectAsState()
        NoteDetailsScreen(
            modifier = modifier,
            screenState = screenState,
            onBackPressed = navigation::pop,
            onEditedTextChanged = viewModel::onEditedTextChanged,
            onEditedTagsChanged = viewModel::onEditedTagsChanged,
            onColorSelected = viewModel::onColorSelected,
            onEditClicked = viewModel::onEditClicked,
            onEditSaved = viewModel::onEditSaved,
            onCompletedChanged = viewModel::onCompletedChanged,
            onFavouriteToggle = viewModel::onFavouriteToggle,
            onPinToDayPicked = viewModel::onPinToDayPicked,
            onUnpinFromDayClick = viewModel::onUnpinFromDay,
            onChecklistItemToggled = viewModel::onChecklistItemToggled,
            onDeleteClicked = viewModel::onDeleteClicked,
            onDeleteConfirmed = viewModel::onDeleteConfirmed,
            onDeleteDismissed = viewModel::onDeleteDismissed,
            onCreateEventClick = onCreateEventFromNote,
        )
    }

    override fun onDestroy() {
        scope.close()
    }
}
