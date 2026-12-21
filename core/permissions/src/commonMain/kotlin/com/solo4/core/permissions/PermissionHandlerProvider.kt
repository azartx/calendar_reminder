package com.solo4.core.permissions

/**
 * Shared access to the platform permission handler for common code
 * (e.g. requesting notification permission when the user enables a reminder).
 * Platform entry points register the handler on startup.
 */
object PermissionHandlerProvider {
    var handler: PermissionsHandler? = null
}
