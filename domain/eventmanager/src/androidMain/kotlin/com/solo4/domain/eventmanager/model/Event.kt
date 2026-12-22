package com.solo4.domain.eventmanager.model

import android.os.Parcelable
import com.solo4.core.calendar.model.RepeatFrequency
import kotlinx.parcelize.Parcelize

@Parcelize
internal data class Event(
    val eventId: Int,
    val dayMillis: Long,
    val title: String,
    val description: String,
    val eventTimeMillis: Long,
    val reminderIndex: Int = 0,
    val reminderOffsetMillis: Long = -1L,
    val repeatFrequency: RepeatFrequency = RepeatFrequency.NONE,
    val repeatEndDayId: Long? = null,
) : Parcelable
