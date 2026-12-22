package com.solo4.core.uicomponents

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun Dialog(
    title: String,
    description: String,
    isVisible: Boolean,
    onConfirmClicked: () -> Unit,
    onDismissClicked: () -> Unit,
    confirmText: String = "Ok",
    dismissText: String = "Cancel"
) {
    if (isVisible) {
        AlertDialog(
            onDismissRequest = onDismissClicked,
            modifier = Modifier,
            title = {
                Text(text = title)
            },
            text = {
                if (description.isNotEmpty()) {
                    Text(text = description)
                }
            },
            confirmButton = {
                Button(onClick = onConfirmClicked) {
                    Text(text = confirmText)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissClicked) {
                    Text(text = dismissText)
                }
            },
        )
    }
}
