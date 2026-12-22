package com.solo4.calendarreminder.calendar.utils

const val MAX_TAGS_PER_ITEM = 20
const val MAX_TAG_LENGTH = 32

fun parseTags(raw: String): List<String> {
    return raw
        .split(',', ';', '\n')
        .map { it.trim().removePrefix("#").trim() }
        .filter { it.isNotEmpty() }
        .map { it.take(MAX_TAG_LENGTH) }
        .distinct()
        .take(MAX_TAGS_PER_ITEM)
}

fun encodeTags(tags: List<String>): String {
    return tags
        .map { it.trim().removePrefix("#").trim() }
        .filter { it.isNotEmpty() }
        .map { it.take(MAX_TAG_LENGTH) }
        .distinct()
        .take(MAX_TAGS_PER_ITEM)
        .joinToString(",")
}
