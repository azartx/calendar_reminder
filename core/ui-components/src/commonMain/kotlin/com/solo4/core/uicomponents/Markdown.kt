package com.solo4.core.uicomponents

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import com.mikepenz.markdown.m3.Markdown

@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    Markdown(
        content = markdown,
        modifier = modifier.verticalScroll(scrollState),
    )
}

@Composable
fun MarkdownEditor(
    value: String,
    isPreviewEnabled: Boolean,
    onPreviewEnabledChange: (Boolean) -> Unit,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    placeholder: String = "Description",
    previewContentDescription: String = "Preview markdown",
    showSourceContentDescription: String = "Show markdown source",
) {
    Column(modifier = modifier) {
        Box(modifier = Modifier.fillMaxWidth()) {
            IconButton(
                modifier = Modifier.align(Alignment.CenterEnd),
                onClick = { onPreviewEnabledChange(!isPreviewEnabled) }
            ) {
                Icon(
                    imageVector = if (isPreviewEnabled) {
                        Icons.Filled.VisibilityOff
                    } else {
                        Icons.Filled.Visibility
                    },
                    contentDescription = if (isPreviewEnabled) {
                        showSourceContentDescription
                    } else {
                        previewContentDescription
                    }
                )
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
        ) {
            if (isPreviewEnabled) {
                MarkdownText(
                    markdown = value,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                TextField(
                    modifier = Modifier.fillMaxSize(),
                    value = value,
                    isError = isError,
                    placeholder = { Text(text = placeholder) },
                    onValueChange = onValueChange
                )
            }
        }
    }
}
