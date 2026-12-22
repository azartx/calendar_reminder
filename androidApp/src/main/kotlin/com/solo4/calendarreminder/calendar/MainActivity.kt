package com.solo4.calendarreminder.calendar

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.arkivanov.decompose.retainedComponent
import com.solo4.calendarreminder.calendar.domain.RestoreRemindersUseCase
import com.solo4.calendarreminder.calendar.presentation.root.RootComponent
import com.solo4.calendarreminder.calendar.utils.AndroidBackupFileHandler
import com.solo4.calendarreminder.calendar.utils.BackupFileHandlerProvider
import com.solo4.calendarreminder.calendar.utils.refreshHomeWidgets
import com.solo4.core.kmputils.MultiplatformContext
import com.solo4.core.permissions.PermissionHandlerProvider
import com.solo4.core.permissions.PermissionsHandler
import com.solo4.core.permissions.getPermissionHandler
import com.solo4.domain.eventmanager.NotificationExtras
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {

    companion object {
        lateinit var permissionHandler: PermissionsHandler
        const val ACTION_NEW_EVENT = "com.solo4.calendarreminder.ACTION_NEW_EVENT"
        const val ACTION_NEW_NOTE = "com.solo4.calendarreminder.ACTION_NEW_NOTE"
    }

    // used in permission handler
    private val activityContext = object : MultiplatformContext {
        private var _internal: MainActivity? = null
        override fun getContext() = _internal
        override fun setContext(context: Any?) {
            _internal = context as? MainActivity
        }

        override fun dispose() {
            _internal = null
        }
    }.apply { setContext(this@MainActivity) }

    private val restoreRemindersUseCase: RestoreRemindersUseCase by inject()

    private lateinit var rootComponent: RootComponent

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        rootComponent = retainedComponent { RootComponent(it) }
        permissionHandler = getPermissionHandler(activityContext)
        PermissionHandlerProvider.handler = permissionHandler
        BackupFileHandlerProvider.handler = AndroidBackupFileHandler(this)

        handleShortcutIntent(intent)
        handleEventIntent(intent)

        setContent {
            rootComponent.Content(Modifier)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShortcutIntent(intent)
        handleEventIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        reconcileReminders()
        refreshHomeWidgets()
    }

    private fun handleShortcutIntent(intent: Intent?) {
        when (intent?.action) {
            ACTION_NEW_EVENT -> {
                intent.action = null
                rootComponent.openNewEvent()
            }
            ACTION_NEW_NOTE -> {
                intent.action = null
                rootComponent.openNewNote()
            }
        }
    }

    private fun handleEventIntent(intent: Intent?) {
        val eventId = intent?.getIntExtra(NotificationExtras.EXTRA_EVENT_ID, -1) ?: -1
        if (eventId <= 0) return
        intent?.removeExtra(NotificationExtras.EXTRA_EVENT_ID)
        rootComponent.openEvent(eventId)
    }

    private fun reconcileReminders() {
        lifecycleScope.launch {
            runCatching { restoreRemindersUseCase() }
        }
    }
}
