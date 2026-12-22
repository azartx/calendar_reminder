package com.solo4.calendarreminder.calendar.utils

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.data
import platform.Foundation.dataWithBytes
import platform.Foundation.dataWithContentsOfURL
import platform.Foundation.getBytes
import platform.Foundation.writeToURL
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UniformTypeIdentifiers.UTTypeJSON
import platform.UniformTypeIdentifiers.UTTypePlainText
import platform.darwin.NSObject
import kotlin.coroutines.resume

@OptIn(ExperimentalForeignApi::class)
class IosBackupFileHandler : BackupFileHandler {

    private var activeDelegate: PickerDelegate? = null

    override suspend fun exportJson(fileName: String, content: String): Boolean {
        val tempUrl = runCatching { writeTempFile(fileName, content) }.getOrNull() ?: return false
        return suspendCancellableCoroutine { continuation ->
            val presenter = topViewController()
            if (presenter == null) {
                cleanupTempFile(tempUrl)
                continuation.resume(false)
                return@suspendCancellableCoroutine
            }
            val picker = UIDocumentPickerViewController(
                forExportingURLs = listOf(tempUrl),
                asCopy = true,
            )
            val delegate = PickerDelegate(
                onPicked = { pickedUrls ->
                    activeDelegate = null
                    cleanupTempFile(tempUrl)
                    if (continuation.isActive) continuation.resume(pickedUrls.isNotEmpty())
                },
                onCancelled = {
                    activeDelegate = null
                    cleanupTempFile(tempUrl)
                    if (continuation.isActive) continuation.resume(false)
                },
            )
            activeDelegate = delegate
            picker.delegate = delegate
            continuation.invokeOnCancellation { activeDelegate = null }
            presenter.presentViewController(picker, animated = true, completion = null)
        }
    }

    override suspend fun importJson(): String? {
        return suspendCancellableCoroutine { continuation ->
            val presenter = topViewController()
            if (presenter == null) {
                continuation.resume(null)
                return@suspendCancellableCoroutine
            }
            val picker = UIDocumentPickerViewController(
                forOpeningContentTypes = listOf(UTTypeJSON, UTTypePlainText),
                asCopy = true,
            )
            val delegate = PickerDelegate(
                onPicked = { pickedUrls ->
                    activeDelegate = null
                    val content = pickedUrls.firstOrNull()?.let(::readTextFromUrl)
                    if (continuation.isActive) continuation.resume(content)
                },
                onCancelled = {
                    activeDelegate = null
                    if (continuation.isActive) continuation.resume(null)
                },
            )
            activeDelegate = delegate
            picker.delegate = delegate
            continuation.invokeOnCancellation { activeDelegate = null }
            presenter.presentViewController(picker, animated = true, completion = null)
        }
    }

    private fun writeTempFile(fileName: String, content: String): NSURL {
        val url = NSURL.fileURLWithPath(NSTemporaryDirectory() + fileName)
        val bytes = content.encodeToByteArray()
        val data = if (bytes.isEmpty()) {
            NSData.data()
        } else {
            bytes.usePinned { pinned ->
                NSData.dataWithBytes(pinned.addressOf(0), bytes.size.toULong())
            }
        }
        check(data.writeToURL(url, atomically = true)) { "Could not write backup file" }
        return url
    }

    private fun cleanupTempFile(url: NSURL) {
        NSFileManager.defaultManager.removeItemAtURL(url, error = null)
    }

    private fun readTextFromUrl(url: NSURL): String? {
        val accessing = url.startAccessingSecurityScopedResource()
        return try {
            NSData.dataWithContentsOfURL(url)?.toByteArray()?.decodeToString()
        } catch (_: Throwable) {
            null
        } finally {
            if (accessing) url.stopAccessingSecurityScopedResource()
        }
    }
}

private class PickerDelegate(
    private val onPicked: (List<NSURL>) -> Unit,
    private val onCancelled: () -> Unit,
) : NSObject(), UIDocumentPickerDelegateProtocol {
    override fun documentPicker(
        controller: UIDocumentPickerViewController,
        didPickDocumentsAtURLs: List<*>,
    ) {
        onPicked(didPickDocumentsAtURLs.filterIsInstance<NSURL>())
    }

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
        onCancelled()
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toByteArray(): ByteArray {
    val size = length.toInt()
    if (size <= 0) return ByteArray(0)
    val result = ByteArray(size)
    result.usePinned { pinned ->
        getBytes(pinned.addressOf(0), length)
    }
    return result
}
