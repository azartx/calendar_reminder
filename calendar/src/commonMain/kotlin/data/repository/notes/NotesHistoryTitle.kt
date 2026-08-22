package com.solo4.calendarreminder.calendar.data.repository.notes

const val HISTORY_TITLE_MAX_LENGTH = 100

fun historyTitleFrom(text: String): String {
    val firstSentence = text.substringBefore('\n').trim()
    return firstSentence.take(HISTORY_TITLE_MAX_LENGTH)
}
