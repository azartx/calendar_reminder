package com.solo4.calendarreminder.calendar.presentation.settings.content

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.solo4.calendarreminder.calendar.data.repository.settings.AppSettings
import com.solo4.calendarreminder.calendar.data.repository.settings.ThemeMode
import com.solo4.calendarreminder.calendar.data.repository.settings.WeekStart
import com.solo4.calendarreminder.shared.calendar.generated.resources.Res
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_about
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_theme
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_theme_dark
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_theme_light
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_theme_system
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_title
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_version
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_week_monday
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_week_start
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_week_sunday
import com.solo4.core.uicomponents.Toolbar
import org.jetbrains.compose.resources.stringResource

@Composable
fun SettingsScreen(
    modifier: Modifier,
    settings: AppSettings,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onWeekStartSelected: (WeekStart) -> Unit,
    onBackPressed: () -> Unit,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Toolbar(
            title = stringResource(Res.string.settings_title),
            onBackPressed = onBackPressed,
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

            SectionTitle(text = stringResource(Res.string.settings_about))
            Text(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                text = stringResource(Res.string.settings_version),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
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
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp),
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
