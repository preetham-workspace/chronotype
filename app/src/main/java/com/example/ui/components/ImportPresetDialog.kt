package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.ClockPreset
import com.example.util.PresetShareUtil

@Composable
fun ImportPresetDialog(
    onDismiss: () -> Unit,
    onImport: (ClockPreset) -> Unit
) {
    var input by remember { mutableStateOf("") }
    val decoded = remember(input) {
        if (input.isBlank()) null else PresetShareUtil.decodePresetCode(input)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("Import preset code") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Paste a ChronoType share code starting with CT1: to add the clock style to your gallery.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("Preset code") },
                    placeholder = { Text("CT1:…") },
                    maxLines = 4,
                    isError = input.isNotBlank() && decoded == null,
                    supportingText = {
                        if (decoded != null) {
                            Text("Ready: ${decoded.name} (${decoded.config.font.displayName})")
                        } else if (input.isNotBlank()) {
                            Text("Invalid preset code")
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("import_preset_code_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { decoded?.let(onImport) },
                enabled = decoded != null,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("confirm_import_preset_button")
            ) {
                Text("Import")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
