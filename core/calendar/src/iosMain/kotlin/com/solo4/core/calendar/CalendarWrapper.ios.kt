package com.solo4.core.calendar

import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSDate
import platform.Foundation.NSDateComponents
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSTimeZone
import platform.Foundation.localTimeZone
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.timeZoneForSecondsFromGMT

actual fun getPlatformCalendar(): CalendarWrapper {
    return IosCalendar()
}

internal fun iosCalendar(utc: Boolean = false): NSCalendar {
    val calendar = NSCalendar(calendarIdentifier = NSCalendarIdentifierGregorian)
        ?: error("Gregorian calendar is unavailable")
    calendar.timeZone = if (utc) {
        NSTimeZone.timeZoneForSecondsFromGMT(0)
    } else {
        NSTimeZone.localTimeZone
    }
    return calendar
}

internal fun iosDateFromMillis(millis: Long): NSDate {
    return NSDate.dateWithTimeIntervalSince1970(millis / 1000.0)
}

internal fun iosMillisFromDate(date: NSDate): Long {
    return (date.timeIntervalSince1970 * 1000.0).toLong()
}

internal fun iosLocalDayMillis(year: Int, month: Int, day: Int): Long {
    val components = NSDateComponents().apply {
        this.year = year.toLong()
        this.month = month.toLong()
        this.day = day.toLong()
    }
    val calendar = iosCalendar()
    val date = calendar.dateFromComponents(components) ?: error("Cannot build date")
    return iosMillisFromDate(date)
}

class IosCalendar : CalendarWrapper {

    override val timeZoneOffset: Int
        get() = timeZoneOffsetAt(millisNow)

    override val millisNow: Long
        get() = iosMillisFromDate(NSDate())

    override fun timeZoneOffsetAt(millis: Long): Int {
        return (NSTimeZone.localTimeZone.secondsFromGMTForDate(iosDateFromMillis(millis)) * 1000L).toInt()
    }

    override fun yearOf(dateMillis: Long): Int {
        return iosCalendar().components(NSCalendarUnitYear, iosDateFromMillis(dateMillis)).year.toInt()
    }

    override fun monthOf(dateMillis: Long): Int {
        return iosCalendar().components(NSCalendarUnitMonth, iosDateFromMillis(dateMillis)).month.toInt()
    }

    override fun dayOfMonthOf(dateMillis: Long): Int {
        return iosCalendar().components(NSCalendarUnitDay, iosDateFromMillis(dateMillis)).day.toInt()
    }

    override fun millisOf(year: Int, month: Int, day: Int): Long {
        return iosLocalDayMillis(year, month, day)
    }

    override fun toDatePickerMillis(localDayStartMillis: Long): Long {
        val localComponents = iosCalendar().components(
            NSCalendarUnitYear or NSCalendarUnitMonth or NSCalendarUnitDay,
            iosDateFromMillis(localDayStartMillis),
        )
        val utcComponents = NSDateComponents().apply {
            year = localComponents.year
            month = localComponents.month
            day = localComponents.day
        }
        val date = iosCalendar(utc = true).dateFromComponents(utcComponents) ?: error("Cannot build date")
        return iosMillisFromDate(date)
    }

    override fun fromDatePickerMillis(datePickerUtcMillis: Long): Long {
        val utcComponents = iosCalendar(utc = true).components(
            NSCalendarUnitYear or NSCalendarUnitMonth or NSCalendarUnitDay,
            iosDateFromMillis(datePickerUtcMillis),
        )
        return iosLocalDayMillis(
            year = utcComponents.year.toInt(),
            month = utcComponents.month.toInt(),
            day = utcComponents.day.toInt(),
        )
    }

    override fun getDisplayMonthName(month: Int): String {
        val formatter = NSDateFormatter().apply {
            locale = currentIosLocale()
            dateFormat = "LLLL"
            timeZone = NSTimeZone.localTimeZone
        }
        return formatter.stringFromDate(iosDateFromMillis(iosLocalDayMillis(2000, month, 1)))
    }
}
