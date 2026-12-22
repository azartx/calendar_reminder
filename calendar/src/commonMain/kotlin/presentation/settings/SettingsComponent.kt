package com.solo4.calendarreminder.calendar.presentation.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.DelicateDecomposeApi
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.essenty.lifecycle.doOnResume
import com.solo4.calendarreminder.calendar.presentation.root.NavTarget
import com.solo4.calendarreminder.calendar.presentation.settings.content.SettingsScreen
import com.solo4.calendarreminder.calendar.presentation.settings.content.SettingsViewModel
import com.solo4.core.mvi.componentScope
import com.solo4.core.mvi.decompose.DefaultLifecycleListener
import com.solo4.core.mvi.decompose.LifecycleListener
import com.solo4.core.mvi.decompose.ViewComponent
import com.solo4.core.mvi.decompose.viewModel
import org.koin.core.scope.Scope

@OptIn(DelicateDecomposeApi::class)
class SettingsComponent(
    override val componentContext: ComponentContext,
    override val navigation: StackNavigation<NavTarget>,
) : ViewComponent<NavTarget>,
    ComponentContext by componentContext,
    LifecycleListener by DefaultLifecycleListener(componentContext.lifecycle) {

    override val scope: Scope by componentScope()

    private val viewModel = viewModel<SettingsViewModel, SettingsComponent>()

    @Composable
    fun Content(modifier: Modifier) {
        LaunchedEffect(Unit) {
            lifecycle.doOnResume {
                viewModel.refreshPermissions()
            }
        }
        val settings by viewModel.settings.collectAsState()
        val permissionStatus by viewModel.permissionStatus.collectAsState()
        val dataClearedToken by viewModel.dataClearedToken.collectAsState()
        val messageEvent by viewModel.messageEvent.collectAsState()
        SettingsScreen(
            modifier = modifier,
            settings = settings,
            permissionStatus = permissionStatus,
            dataClearedToken = dataClearedToken,
            messageEvent = messageEvent,
            onThemeModeSelected = viewModel::onThemeModeSelected,
            onWeekStartSelected = viewModel::onWeekStartSelected,
            onDefaultReminderSelected = viewModel::onDefaultReminderSelected,
            onLanguageSelected = viewModel::onLanguageSelected,
            onRequestNotificationsPermission = viewModel::requestNotificationsPermission,
            onRequestExactAlarmPermission = viewModel::requestExactAlarmPermission,
            onClearAllData = viewModel::clearAllData,
            onExportData = viewModel::exportData,
            onImportData = viewModel::importData,
            onMessageShown = viewModel::onMessageShown,
            onBackPressed = navigation::pop,
        )
    }

    override fun onDestroy() {
        scope.close()
    }
}
