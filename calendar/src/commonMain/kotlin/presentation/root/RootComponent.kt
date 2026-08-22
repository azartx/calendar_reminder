package com.solo4.calendarreminder.calendar.presentation.root

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.childContext
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.backhandler.BackCallback
import com.solo4.calendarreminder.calendar.presentation.addevent.AddEventComponent
import com.solo4.calendarreminder.calendar.presentation.calendar.CalendarComponent
import com.solo4.calendarreminder.calendar.presentation.daydetails.DayDetailsComponent
import com.solo4.calendarreminder.calendar.presentation.eventdetails.EventDetailsComponent
import com.solo4.calendarreminder.calendar.presentation.notes.NotesComponent
import com.solo4.calendarreminder.calendar.presentation.notes.NotesNavTarget
import com.solo4.calendarreminder.calendar.presentation.settings.SettingsComponent
import com.solo4.core.mvi.decompose.IRootComponent
import com.solo4.core.mvi.decompose.ViewComponent
import org.koin.core.component.KoinComponent

class RootComponent(
    componentContext: ComponentContext,
) : ComponentContext by componentContext,
    IRootComponent<NavTarget>,
    KoinComponent {

    private val navigation = StackNavigation<NavTarget>()

    override val stack: Value<ChildStack<*, ViewComponent<NavTarget>>> =
        childStack(
            source = navigation,
            serializer = NavTarget.serializer(),
            initialConfiguration = NavTarget.CalendarScreen,
            handleBackButton = true,
            childFactory = ::childFactory,
        )

    private val selectedTab: MutableValue<RootTab> = MutableValue(
        stateKeeper.consume(key = KEY_SELECTED_TAB, strategy = RootTab.serializer())
            ?: RootTab.Calendar,
    )

    private val notesComponent = NotesComponent(childContext(key = "notes"))

    private val switchToCalendarBackCallback = BackCallback(
        isEnabled = isNotesListSelected(),
    ) {
        selectTab(RootTab.Calendar)
    }

    init {
        stateKeeper.register(key = KEY_SELECTED_TAB, strategy = RootTab.serializer()) {
            selectedTab.value
        }
        backHandler.register(switchToCalendarBackCallback)
        notesComponent.stack.subscribe { updateSwitchToCalendarBackCallback() }
    }

    private fun childFactory(
        navTarget: NavTarget,
        componentContext: ComponentContext
    ): ViewComponent<NavTarget> {
        return when (navTarget) {
            is NavTarget.CalendarScreen -> CalendarComponent(componentContext, navigation)
            is NavTarget.DayDetailsScreen -> DayDetailsComponent(componentContext, navigation, navTarget.dayId)
            is NavTarget.EventDetailsScreen -> EventDetailsComponent(componentContext, navigation, navTarget.event)
            is NavTarget.AddEventScreen -> AddEventComponent(componentContext, navigation, navTarget.concreteDay)
            is NavTarget.SettingsScreen -> SettingsComponent(componentContext, navigation)
        }
    }

    private fun selectTab(tab: RootTab) {
        selectedTab.value = tab
        updateSwitchToCalendarBackCallback()
    }

    private fun isNotesListSelected(): Boolean {
        return selectedTab.value == RootTab.Notes &&
            notesComponent.stack.value.active.configuration is NotesNavTarget.List
    }

    private fun updateSwitchToCalendarBackCallback() {
        switchToCalendarBackCallback.isEnabled = isNotesListSelected()
    }

    @Composable
    fun Content(modifier: Modifier) {
        val childStack by stack.subscribeAsState()
        val currentTab by selectedTab.subscribeAsState()
        val notesStack by notesComponent.stack.subscribeAsState()
        val showTabBar = (currentTab == RootTab.Notes &&
            notesStack.active.configuration is NotesNavTarget.List) ||
            childStack.active.instance is CalendarComponent

        MaterialTheme {
            Scaffold(
                modifier = modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
                contentWindowInsets = WindowInsets(0),
                bottomBar = {
                    if (showTabBar) {
                        RootTabBar(
                            selectedTab = currentTab,
                            onTabSelected = ::selectTab,
                        )
                    }
                },
            ) { innerPadding ->
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    when (currentTab) {
                        RootTab.Calendar -> {
                            Children(stack, Modifier.fillMaxSize()) {
                                when (val child = it.instance) {
                                    is CalendarComponent -> child.Content(Modifier.fillMaxSize())
                                    is DayDetailsComponent -> child.Content(Modifier.fillMaxSize())
                                    is EventDetailsComponent -> child.Content(Modifier.fillMaxSize())
                                    is AddEventComponent -> child.Content(Modifier.fillMaxSize())
                                    is SettingsComponent -> child.Content(Modifier.fillMaxSize())
                                }
                            }
                        }
                        RootTab.Notes -> notesComponent.Content(Modifier.fillMaxSize())
                    }
                }
            }
        }
    }

    private companion object {
        const val KEY_SELECTED_TAB = "selected_tab"
    }
}
