package com.solo4.calendarreminder.calendar.presentation.root

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.solo4.calendarreminder.shared.calendar.generated.resources.Res
import com.solo4.calendarreminder.shared.calendar.generated.resources.tab_calendar
import com.solo4.calendarreminder.shared.calendar.generated.resources.tab_notes
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun RootTabBar(
    selectedTab: RootTab,
    onTabSelected: (RootTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationBar(modifier = modifier) {
        RootTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = selectedTab == tab,
                onClick = { onTabSelected(tab) },
                icon = {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = stringResource(tab.labelRes),
                    )
                },
                label = { Text(text = stringResource(tab.labelRes)) },
            )
        }
    }
}

private val RootTab.icon: ImageVector
    get() = when (this) {
        RootTab.Calendar -> Icons.Filled.CalendarMonth
        RootTab.Notes -> Icons.AutoMirrored.Filled.Notes
    }

private val RootTab.labelRes: StringResource
    get() = when (this) {
        RootTab.Calendar -> Res.string.tab_calendar
        RootTab.Notes -> Res.string.tab_notes
    }
