package com.example.famsapce.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

@Composable
fun AddSpaceDialog(
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit
) {
    var spaceName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add New Space") },
        text = {
            TextField(
                value = spaceName,
                onValueChange = { spaceName = it },
                label = { Text("Space Name") }
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    if (spaceName.isNotBlank()) {
                        onAdd(spaceName)
                    }
                }
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
