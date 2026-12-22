package com.solo4.calendarreminder.calendar.utils

/**
 * Platform file export/import used for JSON backups.
 */
interface BackupFileHandler {
    suspend fun exportJson(fileName: String, content: String): Boolean
    suspend fun importJson(): String?
}

object BackupFileHandlerProvider {
    var handler: BackupFileHandler? = null
}
