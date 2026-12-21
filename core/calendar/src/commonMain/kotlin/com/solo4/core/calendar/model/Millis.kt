package com.solo4.core.calendar.model

/**
 * Reminder offsets relative to the event time.
 * [NONE] (-1) means no reminder; [AT_TIME] (0) fires at the event time.
 */
enum class Millis(val millis: Long) {

    NONE(-1),
    AT_TIME(0),
    MINUTES_5(300_000),
    MINUTES_15(900_000),
    MINUTES_30(1_800_000),
    HOUR_1(3_600_000),
    HOURS_24(86_400_000);

    fun toMinutes(): Long {
        return millis / 60_000
    }
}
