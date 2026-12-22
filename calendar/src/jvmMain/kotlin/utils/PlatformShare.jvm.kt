package com.solo4.calendarreminder.calendar.utils

import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

actual fun shareText(text: String) {
    runCatching {
        Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
    }
}
