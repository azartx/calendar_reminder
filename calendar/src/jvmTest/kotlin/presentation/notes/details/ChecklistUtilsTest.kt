package com.solo4.calendarreminder.calendar.presentation.notes.details

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChecklistUtilsTest {

    @Test
    fun parsesChecklistLines() {
        val unchecked = checklistItemAt("- [ ] Buy milk")
        assertNotNull(unchecked)
        assertFalse(unchecked.checked)
        assertEquals("Buy milk", unchecked.text)

        val checked = checklistItemAt("  * [x] Call mom")
        assertNotNull(checked)
        assertTrue(checked.checked)
        assertEquals("Call mom", checked.text)

        assertNull(checklistItemAt("Just a line"))
        assertNull(checklistItemAt("- [ ]"))
    }

    @Test
    fun togglesCheckboxPreservingIndentAndMarker() {
        assertEquals("- [x] Buy milk", toggleChecklistLine("- [ ] Buy milk"))
        assertEquals("- [ ] Buy milk", toggleChecklistLine("- [x] Buy milk"))
        assertEquals("  * [ ] Task", toggleChecklistLine("  * [X] Task"))
        assertEquals("plain text", toggleChecklistLine("plain text"))
    }
}
