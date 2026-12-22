package com.solo4.calendarreminder.calendar

import androidx.compose.ui.Modifier
import androidx.compose.ui.window.ComposeUIViewController
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.backhandler.BackDispatcher
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.solo4.calendarreminder.calendar.di.applyApplicationModules
import com.solo4.calendarreminder.calendar.domain.RestoreRemindersUseCase
import com.solo4.calendarreminder.calendar.presentation.root.RootComponent
import com.solo4.calendarreminder.calendar.utils.BackupFileHandlerProvider
import com.solo4.calendarreminder.calendar.utils.IosBackupFileHandler
import com.solo4.core.kmputils.MultiplatformContext
import com.solo4.core.permissions.PermissionHandlerProvider
import com.solo4.core.permissions.getPermissionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.context.startKoin
import org.koin.mp.KoinPlatform.getKoin
import platform.UIKit.UIViewController

fun MainViewController(): UIViewController {
    val context = createIosMultiplatformContext()
    BackupFileHandlerProvider.handler = IosBackupFileHandler()
    PermissionHandlerProvider.handler = getPermissionHandler(context)
    startKoin {
        applyApplicationModules(context)
    }

    CoroutineScope(SupervisorJob() + Dispatchers.Main).launch {
        runCatching { getKoin().get<RestoreRemindersUseCase>().invoke() }
    }

    val lifecycle = LifecycleRegistry()
    val rootComponent = RootComponent(
        componentContext = DefaultComponentContext(
            lifecycle = lifecycle,
            backHandler = BackDispatcher(),
        ),
    )

    return ComposeUIViewController {
        rootComponent.Content(Modifier)
    }
}

private fun createIosMultiplatformContext(): MultiplatformContext {
    return object : MultiplatformContext {
        private var context: Any? = null

        override fun getContext(): Any? = context

        override fun setContext(context: Any?) {
            this.context = context
        }

        override fun dispose() {
            context = null
        }
    }
}
