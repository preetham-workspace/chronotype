package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.WidgetSizeKind

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddWidgetSheet(
    pinnedCount: Int,
    onDismiss: () -> Unit,
    onAddSize: (WidgetSizeKind) -> Unit,
    onSyncAll: () -> Unit,
    onSavePreset: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 20.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text(
                    text = "HOME SCREEN",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Pin Widget",
                    style = MaterialTheme.typography.headlineSmall
                )
                if (pinnedCount > 0) {
                    Text(
                        text = "$pinnedCount active widget(s) currently syncing",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            SheetOptionLine(
                code = "4×2",
                title = "Full Resizable Widget",
                subtitle = "All 13 layouts, weather, calendar & corner badge",
                accent = true,
                onClick = { onDismiss(); onAddSize(WidgetSizeKind.WIDE) },
                testTag = "sheet_add_wide_widget"
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SheetOptionLine(
                code = "2×2",
                title = "Square Dial",
                subtitle = "Best for Analog+, Radial Arc & Stacked hours",
                accent = false,
                onClick = { onDismiss(); onAddSize(WidgetSizeKind.SQUARE) },
                testTag = "sheet_add_square_widget"
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SheetOptionLine(
                code = "4×1",
                title = "Slim Ribbon",
                subtitle = "Low-profile horizontal strip above your dock",
                accent = false,
                onClick = { onDismiss(); onAddSize(WidgetSizeKind.SLIM) },
                testTag = "sheet_add_slim_widget"
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SheetOptionLine(
                code = "2×1",
                title = "Compact Time Pill",
                subtitle = "Minimal time display beside app icons",
                accent = false,
                onClick = { onDismiss(); onAddSize(WidgetSizeKind.COMPACT) },
                testTag = "sheet_add_compact_widget"
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clickable { onDismiss(); onSavePreset() }
                        .testTag("sheet_save_preset")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("SAVE PRESET", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clickable { onDismiss(); onSyncAll() }
                        .testTag("sheet_sync_widgets")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("SYNC NOW", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetOptionLine(
    code: String,
    title: String,
    subtitle: String,
    accent: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = code,
            style = MaterialTheme.typography.titleMedium,
            color = if (accent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = "PIN →",
            style = MaterialTheme.typography.labelSmall,
            color = if (accent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
