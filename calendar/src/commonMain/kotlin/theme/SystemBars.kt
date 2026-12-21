package com.solo4.calendarreminder.calendar.theme

import androidx.compose.runtime.Composable

/**
 * Updates platform system bar icon appearance (light/dark) to match the active theme.
 */
@Composable
expect fun SystemBarsAppearance(isDarkTheme: Boolean)
