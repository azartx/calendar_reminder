package com.solo4.calendarreminder.calendar.utils

import platform.UIKit.UIApplication
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene

internal fun topViewController(): UIViewController? {
    val application = UIApplication.sharedApplication
    val sceneWindows = application.connectedScenes
        .filterIsInstance<UIWindowScene>()
        .flatMap { scene -> scene.windows.filterIsInstance<UIWindow>() }
    val window = sceneWindows.firstOrNull { it.isKeyWindow() }
        ?: application.keyWindow
        ?: sceneWindows.firstOrNull()
        ?: application.windows.filterIsInstance<UIWindow>().firstOrNull()
    var controller = window?.rootViewController
    while (true) {
        val presented = controller?.presentedViewController ?: break
        controller = presented
    }
    return controller
}
