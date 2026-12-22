package com.solo4.calendarreminder.calendar.utils

/**
 * Desktop autostart (launch on system sign-in).
 * Returns false on mobile platforms where it is not applicable.
 */
expect fun isAutostartSupported(): Boolean

expect fun isAutostartEnabled(): Boolean

expect fun setAutostartEnabled(enabled: Boolean): Boolean
