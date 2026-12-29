package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

@Composable
fun HexColorDialog(
    title: String,
    initialArgb: Long,
    quickPalette: List<Pair<String, Long>>,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val initialHex = remember(initialArgb) {
        String.format("%06X", (initialArgb and 0xFFFFFF))
    }
    var hexInput by remember { mutableStateOf(initialHex) }
    val parsedColor = remember(hexInput) {
        val clean = hexInput.trim().removePrefix("#").uppercase()
        if (clean.length == 6 && clean.all { it in '0'..'9' || it in 'A'..'F' }) {
            runCatching { 0xFF000000L or clean.toLong(16) }.getOrNull()
        } else null
    }
    val previewColor = Color(parsedColor ?: initialArgb)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(previewColor)
                            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), RoundedCornerShape(10.dp))
                    )
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            val filtered = raw.removePrefix("#").filter { it.isLetterOrDigit() }.take(6).uppercase()
                            hexInput = filtered
                        },
                        prefix = { Text("#") },
                        label = { Text("Hex code") },
                        singleLine = true,
                        isError = hexInput.length == 6 && parsedColor == null,
                        supportingText = {
                            if (hexInput.length < 6) Text("Enter 6 hex digits (e.g. A9BCD0)")
                            else if (parsedColor == null) Text("Invalid hex code")
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hex_color_input")
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickPalette) { (_, argb) ->
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(argb), RoundedCornerShape(8.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                .clickable { hexInput = String.format("%06X", argb and 0xFFFFFF) }
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF1A1C20))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "09:41  Mon",
                        color = previewColor,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(parsedColor ?: initialArgb) },
                enabled = parsedColor != null,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("confirm_hex_color_button")
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
