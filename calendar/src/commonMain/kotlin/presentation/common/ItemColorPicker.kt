package com.solo4.calendarreminder.calendar.presentation.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.solo4.calendarreminder.calendar.utils.encodeTags
import com.solo4.calendarreminder.calendar.utils.parseTags
import com.solo4.calendarreminder.shared.calendar.generated.resources.Res
import com.solo4.calendarreminder.shared.calendar.generated.resources.color_blue
import com.solo4.calendarreminder.shared.calendar.generated.resources.color_default
import com.solo4.calendarreminder.shared.calendar.generated.resources.color_green
import com.solo4.calendarreminder.shared.calendar.generated.resources.color_orange
import com.solo4.calendarreminder.shared.calendar.generated.resources.color_purple
import com.solo4.calendarreminder.shared.calendar.generated.resources.color_red
import com.solo4.calendarreminder.shared.calendar.generated.resources.color_yellow
import com.solo4.core.calendar.model.ItemColor
import org.jetbrains.compose.resources.stringResource

@Composable
fun ItemColor.toUiColor(): Color {
    return when (this) {
        ItemColor.DEFAULT -> MaterialTheme.colorScheme.surfaceVariant
        ItemColor.RED -> Color(0xFFE53935)
        ItemColor.ORANGE -> Color(0xFFFB8C00)
        ItemColor.YELLOW -> Color(0xFFFDD835)
        ItemColor.GREEN -> Color(0xFF43A047)
        ItemColor.BLUE -> Color(0xFF1E88E5)
        ItemColor.PURPLE -> Color(0xFF8E24AA)
    }
}

@Composable
fun ItemColor.uiLabel(): String {
    return stringResource(
        when (this) {
            ItemColor.DEFAULT -> Res.string.color_default
            ItemColor.RED -> Res.string.color_red
            ItemColor.ORANGE -> Res.string.color_orange
            ItemColor.YELLOW -> Res.string.color_yellow
            ItemColor.GREEN -> Res.string.color_green
            ItemColor.BLUE -> Res.string.color_blue
            ItemColor.PURPLE -> Res.string.color_purple
        }
    )
}

@Composable
fun formatTagsForInput(raw: String): String {
    return parseTags(raw).joinToString(", ")
}

fun tagsForStorage(tags: List<String>): String = encodeTags(tags)

@Composable
fun ColorPickerRow(
    selected: ItemColor,
    onColorSelected: (ItemColor) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ItemColor.entries.forEach { color ->
            val isSelected = selected == color
            val description = color.uiLabel()
            val swatchColor = color.toUiColor()
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = { onColorSelected(color) },
                    )
                    .semantics { contentDescription = description },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(swatchColor)
                        .then(
                            if (isSelected) {
                                Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                            } else {
                                Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                            }
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        Icon(
                            modifier = Modifier.size(16.dp),
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = when (color) {
                                ItemColor.DEFAULT -> MaterialTheme.colorScheme.onSurface
                                ItemColor.YELLOW -> Color.Black
                                else -> Color.White
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ColorDot(
    color: ItemColor,
    modifier: Modifier = Modifier,
) {
    if (color == ItemColor.DEFAULT) return
    Box(
        modifier = modifier
            .padding(end = 6.dp)
            .size(10.dp)
            .clip(CircleShape)
            .background(color.toUiColor())
    )
}
