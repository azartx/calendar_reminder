package com.solo4.calendarreminder.calendar.utils

import java.io.File
import javax.swing.JFileChooser

class JvmBackupFileHandler : BackupFileHandler {

    override suspend fun exportJson(fileName: String, content: String): Boolean {
        val chooser = JFileChooser().apply {
            selectedFile = File(fileName)
        }
        if (chooser.showSaveDialog(null) != JFileChooser.APPROVE_OPTION) return false
        return runCatching {
            chooser.selectedFile.writeText(content)
            true
        }.getOrDefault(false)
    }

    override suspend fun importJson(): String? {
        val chooser = JFileChooser()
        if (chooser.showOpenDialog(null) != JFileChooser.APPROVE_OPTION) return null
        return runCatching {
            chooser.selectedFile.readText()
        }.getOrNull()
    }
}
