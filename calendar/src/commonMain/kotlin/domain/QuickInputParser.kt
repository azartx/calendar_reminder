package com.solo4.calendarreminder.calendar.domain

import com.solo4.core.calendar.recurrence.RecurrenceCalculator

data class ParsedQuickInput(
    val title: String,
    val dayOffset: Int,
    val hour: Int?,
    val minute: Int,
)

/**
 * Parses simple natural-language input like "завтра в 10 позвонить врачу"
 * or "tomorrow at 10:30 call the doctor".
 */
object QuickInputParser {

    private const val LETTER_OR_DIGIT = "[\\p{L}\\p{N}]"

    private val relativeDayRegex = Regex(
        "(?<!$LETTER_OR_DIGIT)(сегодня|завтра|послезавтра|today|tomorrow|day\\s+after\\s+tomorrow)(?!$LETTER_OR_DIGIT)",
        RegexOption.IGNORE_CASE,
    )
    private val weekdayRegex = Regex(
        "(?<!$LETTER_OR_DIGIT)(?:(?:в|во|on)\\s+)?(понедельник|вторник|среду|среда|четверг|пятницу|пятница|субботу|суббота|воскресенье|monday|tuesday|wednesday|thursday|friday|saturday|sunday)(?!$LETTER_OR_DIGIT)",
        RegexOption.IGNORE_CASE,
    )
    private val colonTimeRegex = Regex(
        "(?<!$LETTER_OR_DIGIT)(?:(?:в|во|at|к|around|около)\\s*)?(\\d{1,2})[:.](\\d{2})(?!$LETTER_OR_DIGIT)",
        RegexOption.IGNORE_CASE,
    )
    private val prepositionTimeRegex = Regex(
        "(?<!$LETTER_OR_DIGIT)(?:в|во|at|к|around|около)\\s*(\\d{1,2})(?:\\s*(?:час(?:а|ов)?|h|hours?|o'clock))?(?!$LETTER_OR_DIGIT)",
        RegexOption.IGNORE_CASE,
    )

    fun parse(text: String, todayYear: Int, todayMonth: Int, todayDay: Int): ParsedQuickInput? {
        val original = text.trim()
        if (original.isEmpty()) return null

        var working = original
        var dayOffset = 0

        relativeDayRegex.find(working)?.let { match ->
            dayOffset = when (match.groupValues[1].lowercase()) {
                "сегодня", "today" -> 0
                "завтра", "tomorrow" -> 1
                else -> 2 // послезавтра / day after tomorrow
            }
            working = working.removeRange(match.range)
        }

        if (dayOffset == 0) {
            weekdayRegex.find(working)?.let { match ->
                val targetWeekday = weekdayNumber(match.groupValues[1].lowercase())
                if (targetWeekday != null) {
                    val todayDayId = RecurrenceCalculator.dayIdOf(todayYear, todayMonth, todayDay)
                    val todayEpochDay = RecurrenceCalculator.dayIdToEpochDay(todayDayId)
                    val todayWeekday = ((todayEpochDay + 3L) % 7L + 7L) % 7L + 1L
                    dayOffset = ((targetWeekday - todayWeekday + 7L) % 7L).toInt()
                    working = working.removeRange(match.range)
                }
            }
        }

        var hour: Int? = null
        var minute = 0

        colonTimeRegex.find(working)?.let { match ->
            val parsedHour = match.groupValues[1].toIntOrNull()
            val parsedMinute = match.groupValues[2].toIntOrNull()
            if (parsedHour != null && parsedMinute != null &&
                parsedHour in 0..23 && parsedMinute in 0..59
            ) {
                hour = parsedHour
                minute = parsedMinute
                working = working.removeRange(match.range)
            }
        }

        if (hour == null) {
            prepositionTimeRegex.find(working)?.let { match ->
                val parsedHour = match.groupValues[1].toIntOrNull()
                if (parsedHour != null && parsedHour in 0..23) {
                    hour = parsedHour
                    minute = 0
                    working = working.removeRange(match.range)
                }
            }
        }

        val title = working
            .replace(Regex("\\s+"), " ")
            .trim()
            .trim(',', '.', ';', ':', '-', '–', '—')
            .trim()
        if (title.isEmpty()) return null

        return ParsedQuickInput(
            title = title,
            dayOffset = dayOffset,
            hour = hour,
            minute = minute,
        )
    }

    private fun weekdayNumber(token: String): Long? {
        return when (token) {
            "понедельник", "monday" -> 1L
            "вторник", "tuesday" -> 2L
            "среду", "среда", "wednesday" -> 3L
            "четверг", "thursday" -> 4L
            "пятницу", "пятница", "friday" -> 5L
            "субботу", "суббота", "saturday" -> 6L
            "воскресенье", "sunday" -> 7L
            else -> null
        }
    }
}
