package com.solo4.calendarreminder.calendar.presentation.notes.details

private val CHECKLIST_REGEX = Regex("""^(\s*)([-*+])\s+\[([ xX])]\s+(.*)$""")

data class ChecklistItem(
    val checked: Boolean,
    val text: String,
)

fun checklistItemAt(line: String): ChecklistItem? {
    val match = CHECKLIST_REGEX.matchEntire(line) ?: return null
    return ChecklistItem(
        checked = match.groupValues[3] != " ",
        text = match.groupValues[4],
    )
}

fun toggleChecklistLine(line: String): String {
    val match = CHECKLIST_REGEX.matchEntire(line) ?: return line
    val indent = match.groupValues[1]
    val marker = match.groupValues[2]
    val isChecked = match.groupValues[3] != " "
    val text = match.groupValues[4]
    val newMark = if (isChecked) " " else "x"
    return "$indent$marker [$newMark] $text"
}
