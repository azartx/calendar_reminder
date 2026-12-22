package com.solo4.calendarreminder.calendar.presentation.notes

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.DelicateDecomposeApi
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.decompose.router.stack.push
import com.arkivanov.decompose.value.Value
import com.solo4.calendarreminder.calendar.presentation.notes.details.NoteDetailsComponent
import com.solo4.calendarreminder.calendar.presentation.notes.list.NotesListComponent
import com.solo4.core.mvi.decompose.ViewComponent

class NotesComponent(
    componentContext: ComponentContext,
    private val onCreateEventFromNote: (title: String, text: String) -> Unit,
) : ComponentContext by componentContext {

    private val navigation = StackNavigation<NotesNavTarget>()

    val stack: Value<ChildStack<NotesNavTarget, ViewComponent<NotesNavTarget>>> =
        childStack(
            source = navigation,
            serializer = NotesNavTarget.serializer(),
            initialConfiguration = NotesNavTarget.List,
            handleBackButton = true,
            childFactory = ::childFactory,
        )

    @OptIn(DelicateDecomposeApi::class)
    fun openDetails(historyId: Long) {
        navigation.push(NotesNavTarget.Details(historyId))
    }

    @OptIn(DelicateDecomposeApi::class)
    fun openList() {
        if (stack.value.items.size > 1) {
            navigation.pop()
        }
    }

    private fun childFactory(
        navTarget: NotesNavTarget,
        componentContext: ComponentContext,
    ): ViewComponent<NotesNavTarget> {
        return when (navTarget) {
            is NotesNavTarget.List -> NotesListComponent(componentContext, navigation)
            is NotesNavTarget.Details -> NoteDetailsComponent(
                componentContext,
                navigation,
                navTarget.historyId,
                onCreateEventFromNote = onCreateEventFromNote,
            )
        }
    }

    @Composable
    fun Content(modifier: Modifier) {
        Children(stack, modifier.fillMaxSize()) {
            when (val child = it.instance) {
                is NotesListComponent -> child.Content(Modifier.fillMaxSize())
                is NoteDetailsComponent -> child.Content(Modifier.fillMaxSize())
            }
        }
    }
}
