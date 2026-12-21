package com.solo4.calendarreminder.calendar.presentation.settings.content

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.solo4.calendarreminder.shared.calendar.generated.resources.Res
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_coming_soon
import com.solo4.calendarreminder.shared.calendar.generated.resources.settings_title
import com.solo4.core.uicomponents.Toolbar
import org.jetbrains.compose.resources.stringResource

@Composable
fun SettingsScreen(
    modifier: Modifier,
    onBackPressed: () -> Unit,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Toolbar(
            title = stringResource(Res.string.settings_title),
            onBackPressed = onBackPressed
        )
        Text(
            modifier = Modifier.padding(16.dp),
            text = stringResource(Res.string.settings_coming_soon),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
