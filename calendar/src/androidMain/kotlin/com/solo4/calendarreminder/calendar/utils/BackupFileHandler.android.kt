package com.solo4.calendarreminder.calendar.utils

import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class AndroidBackupFileHandler(
    private val activity: ComponentActivity,
) : BackupFileHandler {

    private var pendingContent: String = ""
    private var exportContinuation: CancellableContinuation<Boolean>? = null
    private var importContinuation: CancellableContinuation<String?>? = null

    private val createDocumentLauncher =
        activity.registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            val continuation = exportContinuation
            exportContinuation = null
            if (uri == null) {
                continuation?.resume(false)
                return@registerForActivityResult
            }
            val success = runCatching {
                val output = activity.contentResolver.openOutputStream(uri) ?: return@runCatching false
                output.use { stream ->
                    stream.write(pendingContent.toByteArray(Charsets.UTF_8))
                }
                true
            }.getOrDefault(false)
            continuation?.resume(success)
        }

    private val openDocumentLauncher =
        activity.registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            val continuation = importContinuation
            importContinuation = null
            if (uri == null) {
                continuation?.resume(null)
                return@registerForActivityResult
            }
            val content = runCatching {
                activity.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            continuation?.resume(content)
        }

    override suspend fun exportJson(fileName: String, content: String): Boolean {
        return suspendCancellableCoroutine { continuation ->
            pendingContent = content
            exportContinuation = continuation
            continuation.invokeOnCancellation { exportContinuation = null }
            createDocumentLauncher.launch(fileName)
        }
    }

    override suspend fun importJson(): String? {
        return suspendCancellableCoroutine { continuation ->
            importContinuation = continuation
            continuation.invokeOnCancellation { importContinuation = null }
            openDocumentLauncher.launch(arrayOf("application/json", "text/plain"))
        }
    }
}
