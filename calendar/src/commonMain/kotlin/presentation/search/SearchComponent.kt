package com.solo4.calendarreminder.calendar.presentation.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.DelicateDecomposeApi
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.decompose.router.stack.push
import com.solo4.calendarreminder.calendar.presentation.root.NavTarget
import com.solo4.calendarreminder.calendar.presentation.search.content.SearchScreen
import com.solo4.calendarreminder.calendar.presentation.search.content.SearchViewModel
import com.solo4.core.mvi.componentScope
import com.solo4.core.mvi.decompose.DefaultLifecycleListener
import com.solo4.core.mvi.decompose.LifecycleListener
import com.solo4.core.mvi.decompose.ViewComponent
import com.solo4.core.mvi.decompose.viewModel
import org.koin.core.scope.Scope

class SearchComponent(
    override val componentContext: ComponentContext,
    override val navigation: StackNavigation<NavTarget>,
    private val onOpenNote: (Long) -> Unit,
) : ViewComponent<NavTarget>,
    ComponentContext by componentContext,
    LifecycleListener by DefaultLifecycleListener(componentContext.lifecycle) {

    override val scope: Scope by componentScope()

    private val viewModel = viewModel<SearchViewModel, SearchComponent>()

    @OptIn(DelicateDecomposeApi::class)
    @Composable
    fun Content(modifier: Modifier) {
        val screenState by viewModel.screenState.collectAsState()
        SearchScreen(
            modifier = modifier,
            screenState = screenState,
            onQueryChanged = viewModel::onQueryChanged,
            onEventClick = { event ->
                navigation.push(NavTarget.EventDetailsScreen(event))
            },
            onNoteClick = { historyId ->
                navigation.pop()
                onOpenNote(historyId)
            },
            onBackPressed = navigation::pop,
        )
    }

    override fun onDestroy() {
        scope.close()
    }
}
