package com.solo4.core.calendar

import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.NSTimeZone
import platform.Foundation.currentLocale
import platform.Foundation.localTimeZone
import platform.Foundation.dateWithTimeIntervalSince1970

actual fun getDateFormatter(): DateFormatter {
    return IosDateFormatter()
}

private class IosDateFormatter : DateFormatter {
    override fun formatByPattern(dateTimeMillis: Long, patterns: String): String {
        val formatter = NSDateFormatter().apply {
            locale = NSLocale.currentLocale
            timeZone = NSTimeZone.localTimeZone
            dateFormat = patterns
        }
        val date = NSDate.dateWithTimeIntervalSince1970(dateTimeMillis / 1000.0)
        return formatter.stringFromDate(date)
    }
}
