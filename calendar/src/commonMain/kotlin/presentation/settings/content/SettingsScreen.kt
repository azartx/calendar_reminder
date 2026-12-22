package com.solo4.calendarreminder.calendar.presentation.settings.content

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.solo4.calendarreminder.calendar.data.repository.settings.AppSettings
import com.solo4.calendarreminder.calendar.data.repository.settings.ThemeMode
import com.solo4.calendarreminder.calendar.data.repository.settings.WeekStart
import com.solo4.calendarreminder.calendar.utils.AppLanguage
import com.solo4.calendarreminder.shared.calendar.generated.resources.Res
import com.solo4.calendarreminder.shared.calendar.generated.resources.action_back
import com.solo4.calendarreminder.shared.calendar.generated.resources.action_cancel
import com.solo4.calendarreminder.shared.calendar.generated.resources.action_delete
import com.solo4.calendarreminder.shared.calendar.generated.resources.action_ok
import com.solo4.calendarreminder.shared.calendar.generated.resources.reminder_at_time
import com.solo4.calendarreminder.shared.calendar.generated.resources.reminder_before_days
import com.solo4.calendarreminder.shared.calendar.generated.resources.reminder_before_hours
import com.solo4.calendarreminder.shared.calendar.generated.resources.reminder_before_minutes
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_about
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_allow
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_autostart
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_autostart_description
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_clear_data
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_clear_data_dialog_description
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_clear_data_dialog_title
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_data
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_data_cleared
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_data_export_failed
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_data_exported
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_data_import_failed
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_data_imported
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_default_reminder
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_exact_alarm
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_export_data
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_granted
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_import_data
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_import_dialog_description
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_import_dialog_title
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_language
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_language_english
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_language_russian
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_language_system
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_not_granted
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_notifications
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_permissions
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_theme
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_theme_dark
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_theme_light
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_theme_system
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_title
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_version
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_week_monday
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_week_start
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_week_sunday
import com.solo4.core.calendar.model.Millis
import com.solo4.core.uicomponents.Dialog
import com.solo4.core.uicomponents.Toolbar
import org.jetbrains.compose.resources.stringResource

private val DEFAULT_REMINDER_OPTIONS = listOf(
    Millis.AT_TIME,
    Millis.MINUTES_5,
    Millis.MINUTES_15,
    Millis.HOUR_1,
    Millis.HOURS_24,
)

@Composable
fun SettingsScreen(
    modifier: Modifier,
    settings: AppSettings,
    permissionStatus: PermissionStatus,
    dataClearedToken: Int,
    messageEvent: SettingsMessageEvent?,
    autostartSupported: Boolean,
    autostartEnabled: Boolean,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onWeekStartSelected: (WeekStart) -> Unit,
    onDefaultReminderSelected: (Millis) -> Unit,
    onLanguageSelected: (AppLanguage) -> Unit,
    onAutostartChanged: (Boolean) -> Unit,
    onRequestNotificationsPermission: () -> Unit,
    onRequestExactAlarmPermission: () -> Unit,
    onClearAllData: () -> Unit,
    onExportData: () -> Unit,
    onImportData: () -> Unit,
    onMessageShown: (Int) -> Unit,
    onBackPressed: () -> Unit,
) {
    var showClearDataDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val dataClearedMessage = stringResource(Res.string.settings_data_cleared)
    LaunchedEffect(dataClearedToken) {
        if (dataClearedToken > 0) {
            snackbarHostState.showSnackbar(
                message = dataClearedMessage,
                duration = SnackbarDuration.Short,
            )
        }
    }
    val exportedMessage = stringResource(Res.string.settings_data_exported)
    val exportFailedMessage = stringResource(Res.string.settings_data_export_failed)
    val importedMessage = stringResource(Res.string.settings_data_imported)
    val importFailedMessage = stringResource(Res.string.settings_data_import_failed)
    LaunchedEffect(messageEvent?.id) {
        val event = messageEvent ?: return@LaunchedEffect
        val message = when (event.type) {
            SettingsMessage.Exported -> exportedMessage
            SettingsMessage.ExportFailed -> exportFailedMessage
            SettingsMessage.Imported -> importedMessage
            SettingsMessage.ImportFailed -> importFailedMessage
        }
        snackbarHostState.showSnackbar(
            message = message,
            duration = SnackbarDuration.Short,
        )
        onMessageShown(event.id)
    }

    Dialog(
        title = stringResource(Res.string.settings_clear_data_dialog_title),
        description = stringResource(Res.string.settings_clear_data_dialog_description),
        isVisible = showClearDataDialog,
        onConfirmClicked = {
            showClearDataDialog = false
            onClearAllData()
        },
        onDismissClicked = { showClearDataDialog = false },
        confirmText = stringResource(Res.string.action_delete),
        dismissText = stringResource(Res.string.action_cancel),
    )

    Dialog(
        title = stringResource(Res.string.settings_import_dialog_title),
        description = stringResource(Res.string.settings_import_dialog_description),
        isVisible = showImportDialog,
        onConfirmClicked = {
            showImportDialog = false
            onImportData()
        },
        onDismissClicked = { showImportDialog = false },
        confirmText = stringResource(Res.string.action_ok),
        dismissText = stringResource(Res.string.action_cancel),
    )

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Toolbar(
                title = stringResource(Res.string.settings_title),
                onBackPressed = onBackPressed,
                backContentDescription = stringResource(Res.string.action_back),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                SectionTitle(text = stringResource(Res.string.settings_theme))
                ThemeMode.entries.forEach { mode ->
                    val labelRes = when (mode) {
                        ThemeMode.System -> Res.string.settings_theme_system
                        ThemeMode.Light -> Res.string.settings_theme_light
                        ThemeMode.Dark -> Res.string.settings_theme_dark
                    }
                    SettingsRadioRow(
                        label = stringResource(labelRes),
                        selected = settings.themeMode == mode,
                        onClick = { onThemeModeSelected(mode) },
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                SectionTitle(text = stringResource(Res.string.settings_language))
                AppLanguage.entries.forEach { language ->
                    val labelRes = when (language) {
                        AppLanguage.System -> Res.string.settings_language_system
                        AppLanguage.Russian -> Res.string.settings_language_russian
                        AppLanguage.English -> Res.string.settings_language_english
                    }
                    SettingsRadioRow(
                        label = stringResource(labelRes),
                        selected = settings.language == language,
                        onClick = { onLanguageSelected(language) },
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                SectionTitle(text = stringResource(Res.string.settings_week_start))
                WeekStart.entries.forEach { weekStart ->
                    val labelRes = when (weekStart) {
                        WeekStart.Monday -> Res.string.settings_week_monday
                        WeekStart.Sunday -> Res.string.settings_week_sunday
                    }
                    SettingsRadioRow(
                        label = stringResource(labelRes),
                        selected = settings.weekStart == weekStart,
                        onClick = { onWeekStartSelected(weekStart) },
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                SectionTitle(text = stringResource(Res.string.settings_default_reminder))
                DEFAULT_REMINDER_OPTIONS.forEach { reminder ->
                    SettingsRadioRow(
                        label = reminderLabel(reminder),
                        selected = settings.defaultReminder == reminder,
                        onClick = { onDefaultReminderSelected(reminder) },
                    )
                }

                if (autostartSupported) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    SectionTitle(text = stringResource(Res.string.settings_autostart))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .toggleable(
                                value = autostartEnabled,
                                role = Role.Switch,
                                onValueChange = onAutostartChanged,
                            )
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(Res.string.settings_autostart),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                text = stringResource(Res.string.settings_autostart_description),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = autostartEnabled,
                            onCheckedChange = null,
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                SectionTitle(text = stringResource(Res.string.settings_permissions))
                PermissionRow(
                    label = stringResource(Res.string.settings_notifications),
                    granted = permissionStatus.notificationsGranted,
                    onAllowClick = onRequestNotificationsPermission,
                )
                PermissionRow(
                    label = stringResource(Res.string.settings_exact_alarm),
                    granted = permissionStatus.exactAlarmGranted,
                    onAllowClick = onRequestExactAlarmPermission,
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                SectionTitle(text = stringResource(Res.string.settings_data))
                TextButton(
                    onClick = onExportData,
                ) {
                    Text(text = stringResource(Res.string.settings_export_data))
                }
                TextButton(
                    onClick = { showImportDialog = true },
                ) {
                    Text(text = stringResource(Res.string.settings_import_data))
                }
                TextButton(
                    onClick = { showClearDataDialog = true },
                ) {
                    Text(
                        text = stringResource(Res.string.settings_clear_data),
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                SectionTitle(text = stringResource(Res.string.settings_about))
                Text(
                    modifier = Modifier.padding(vertical = 8.dp),
                    text = stringResource(Res.string.settings_version),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
private fun reminderLabel(millis: Millis): String {
    val minutes = millis.toMinutes()
    return when {
        millis == Millis.AT_TIME -> stringResource(Res.string.reminder_at_time)
        minutes < 60L -> stringResource(Res.string.reminder_before_minutes, minutes.toInt())
        minutes < 24L * 60L -> stringResource(Res.string.reminder_before_hours, (minutes / 60L).toInt())
        else -> stringResource(Res.string.reminder_before_days, (minutes / (24L * 60L)).toInt())
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        modifier = Modifier
            .padding(vertical = 8.dp)
            .semantics { heading() },
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun PermissionRow(
    label: String,
    granted: Boolean,
    onAllowClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = stringResource(
                    if (granted) Res.string.settings_granted else Res.string.settings_not_granted
                ),
                style = MaterialTheme.typography.bodySmall,
                color = if (granted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                },
            )
        }
        if (!granted) {
            TextButton(onClick = onAllowClick) {
                Text(text = stringResource(Res.string.settings_allow))
            }
        }
    }
}

@Composable
private fun SettingsRadioRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
        )
        Text(
            modifier = Modifier.padding(start = 8.dp),
            text = label,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}
