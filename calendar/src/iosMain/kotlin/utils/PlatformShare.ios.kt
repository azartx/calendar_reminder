package com.solo4.calendarreminder.calendar.utils

import kotlinx.cinterop.ExperimentalForeignApi
import platform.UIKit.UIActivityViewController
import platform.UIKit.popoverPresentationController

@OptIn(ExperimentalForeignApi::class)
actual fun shareText(text: String) {
    val controller = topViewController() ?: return
    val activityController = UIActivityViewController(
        activityItems = listOf(text),
        applicationActivities = null,
    )
    activityController.popoverPresentationController?.let { popover ->
        popover.sourceView = controller.view
        popover.sourceRect = controller.view.bounds
    }
    controller.presentViewController(
        viewControllerToPresent = activityController,
        animated = true,
        completion = null,
    )
}
