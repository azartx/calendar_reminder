package com.solo4.core.calendar.model

import kotlinx.serialization.Serializable

@Serializable
enum class RepeatFrequency {
    NONE,
    DAILY,
    WEEKLY,
    MONTHLY,
    YEARLY,
}
