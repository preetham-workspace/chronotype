package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.BackdropStyle
import com.example.model.ClockPreset
import com.example.model.ColorSwatches
import com.example.model.PresetBackgroundOverride
import com.example.model.PreviewWallpaper
import com.example.ui.screens.FlatOptionButton
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PresetBackgroundSheet(
    preset: ClockPreset,
    initialOverride: PresetBackgroundOverride?,
    globalWallpaper: PreviewWallpaper,
    globalCustomWallpaperPath: String?,
    nowMillis: Long,
    onImportPhotoUri: (String, Uri, (String) -> Unit) -> Unit,
    onSave: (PresetBackgroundOverride) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var draftBackdrop by remember(preset.id, initialOverride) {
        mutableStateOf(initialOverride?.backdrop ?: preset.config.backdrop)
    }
    var draftOpacity by remember(preset.id, initialOverride) {
        mutableStateOf(initialOverride?.backdropOpacity ?: preset.config.backdropOpacity)
    }
    var draftColorArgb by remember(preset.id, initialOverride) {
        mutableStateOf(initialOverride?.backdropColorArgb ?: preset.config.backdropColorArgb)
    }
    var draftWallpaper by remember(preset.id, initialOverride) {
        mutableStateOf(initialOverride?.wallpaper)
    }
    var draftCustomPath by remember(preset.id, initialOverride) {
        mutableStateOf(initialOverride?.customWallpaperPath)
    }
    var showHexDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onImportPhotoUri(preset.id, uri) { savedPath ->
                draftCustomPath = savedPath
                draftWallpaper = PreviewWallpaper.CUSTOM
            }
        }
    }

    val previewConfig = remember(preset, draftBackdrop, draftOpacity, draftColorArgb) {
        preset.config.copy(
            backdrop = draftBackdrop,
            backdropOpacity = draftOpacity,
            backdropColorArgb = draftColorArgb
        )
    }

    val effectiveWallpaper = draftWallpaper ?: globalWallpaper
    val effectiveCustomPath = when (draftWallpaper) {
        PreviewWallpaper.CUSTOM -> draftCustomPath ?: globalCustomWallpaperPath
        null -> globalCustomWallpaperPath
        else -> null
    }
    val useCustom = effectiveWallpaper == PreviewWallpaper.CUSTOM && !effectiveCustomPath.isNullOrBlank()
    val imageModel: Any = remember(effectiveWallpaper, effectiveCustomPath, useCustom) {
        if (useCustom) File(effectiveCustomPath!!) else effectiveWallpaper.drawableRes
    }
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(effectiveWallpaper.drawableRes)
    } else null

    val hasChangesFromPreset = draftBackdrop != preset.config.backdrop ||
        draftOpacity != preset.config.backdropOpacity ||
        draftColorArgb != preset.config.backdropColorArgb ||
        draftWallpaper != null ||
        initialOverride?.hasAnyOverride == true

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            // Sheet Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "BACKGROUND  ·  ${preset.name.uppercase(Locale.getDefault())}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Edit Preset Backdrop",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_preset_bg_sheet")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)

            // Live Preset Preview Frame
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = imageModel,
                    contentDescription = preset.name,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                ClockWidgetSurface(
                    config = previewConfig,
                    nowMillis = nowMillis,
                    compactPreview = true,
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .height(104.dp)
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)

            // Scrollable controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                // Card Backdrop style
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "CLOCK BACKDROP",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BackdropStyle.entries.forEach { style ->
                            FlatOptionButton(
                                label = style.label,
                                selected = draftBackdrop == style,
                                onClick = {
                                    draftBackdrop = style
                                    draftOpacity = when (style) {
                                        BackdropStyle.TRANSPARENT -> 0f
                                        BackdropStyle.SOLID_LIGHT -> 0.92f
                                        BackdropStyle.SOLID_DARK -> 0.90f
                                        BackdropStyle.GLASS -> 0.48f
                                        else -> draftOpacity.coerceAtLeast(0.60f)
                                    }
                                    if (style == BackdropStyle.GRADIENT_DUSK ||
                                        style == BackdropStyle.GRADIENT_AMBER ||
                                        style == BackdropStyle.GRADIENT_AURORA ||
                                        style == BackdropStyle.TRANSPARENT
                                    ) {
                                        draftColorArgb = null
                                    }
                                },
                                testTag = "preset_bg_style_${style.id}"
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)

                // Custom solid backdrop color swatches
                Column(
                    modifier = Modifier.padding(vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "BACKDROP COLOR",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (draftColorArgb != null) {
                                Text(
                                    text = "CLEAR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { draftColorArgb = null }
                                        .padding(horizontal = 4.dp, vertical = 6.dp)
                                )
                            }
                            Text(
                                text = draftColorArgb?.let { String.format("#%06X", it and 0xFFFFFF) } ?: "#HEX",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { showHexDialog = true }
                                    .padding(horizontal = 4.dp, vertical = 6.dp)
                                    .testTag("preset_bg_hex_button")
                            )
                        }
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        items(ColorSwatches.backdropPalette) { (name, argb) ->
                            val selected = draftColorArgb == argb
                            val color = Color(argb)
                            val isLight = (0.299f * color.red + 0.587f * color.green + 0.114f * color.blue) > 0.60f
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        draftColorArgb = argb
                                        if (draftBackdrop == BackdropStyle.TRANSPARENT ||
                                            draftBackdrop == BackdropStyle.GRADIENT_DUSK ||
                                            draftBackdrop == BackdropStyle.GRADIENT_AMBER ||
                                            draftBackdrop == BackdropStyle.GRADIENT_AURORA
                                        ) {
                                            draftBackdrop = if (isLight) BackdropStyle.SOLID_LIGHT else BackdropStyle.SOLID_DARK
                                        }
                                        if (draftOpacity < 0.25f) {
                                            draftOpacity = 0.90f
                                        }
                                    }
                                    .background(color, RoundedCornerShape(6.dp))
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .testTag("preset_bg_swatch_${name.lowercase().replace(" ", "_")}"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = name,
                                        tint = if (isLight) Color(0xFF111111) else Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)

                // Opacity slider
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "BACKDROP OPACITY",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${(draftOpacity * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Slider(
                        value = draftOpacity,
                        onValueChange = { draftOpacity = it },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.onBackground,
                            activeTrackColor = MaterialTheme.colorScheme.onBackground,
                            inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.testTag("preset_bg_opacity_slider")
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)

                // Scene wallpaper selector
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "PREVIEW WALLPAPER",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FlatOptionButton(
                            label = "Studio Default",
                            selected = draftWallpaper == null,
                            onClick = { draftWallpaper = null },
                            testTag = "preset_wall_default"
                        )
                        PreviewWallpaper.entries.filter { it != PreviewWallpaper.CUSTOM }.forEach { wp ->
                            FlatOptionButton(
                                label = wp.label,
                                selected = draftWallpaper == wp,
                                onClick = { draftWallpaper = wp },
                                testTag = "preset_wall_${wp.id}"
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (draftWallpaper == PreviewWallpaper.CUSTOM) {
                                MaterialTheme.colorScheme.onBackground
                            } else {
                                Color.Transparent
                            },
                            border = BorderStroke(
                                1.dp,
                                if (draftWallpaper == PreviewWallpaper.CUSTOM) {
                                    MaterialTheme.colorScheme.onBackground
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .testTag("preset_wall_pick_photo")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AddPhotoAlternate,
                                    contentDescription = null,
                                    tint = if (draftWallpaper == PreviewWallpaper.CUSTOM) {
                                        MaterialTheme.colorScheme.background
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (draftCustomPath != null) "Change Photo" else "Pick Photo",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (draftWallpaper == PreviewWallpaper.CUSTOM) {
                                        MaterialTheme.colorScheme.background
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Bottom action strip
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (hasChangesFromPreset) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable(onClick = onReset)
                            .testTag("preset_bg_reset_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 18.dp)
                        ) {
                            Text(
                                text = "RESET",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clickable {
                            val backdropOverride = if (draftBackdrop != preset.config.backdrop) draftBackdrop else null
                            val opacityOverride = if (draftOpacity != preset.config.backdropOpacity) draftOpacity else null
                            val colorOverride = if (draftColorArgb != preset.config.backdropColorArgb) draftColorArgb else null
                            val wpOverride = draftWallpaper
                            val pathOverride = if (wpOverride == PreviewWallpaper.CUSTOM) draftCustomPath else null
                            onSave(
                                PresetBackgroundOverride(
                                    backdrop = backdropOverride,
                                    backdropOpacity = opacityOverride,
                                    backdropColorArgb = colorOverride,
                                    wallpaper = wpOverride,
                                    customWallpaperPath = pathOverride,
                                    backdropTexture = initialOverride?.backdropTexture,
                                    backdropBlur = initialOverride?.backdropBlur,
                                    backdropPhotoPath = initialOverride?.backdropPhotoPath
                                )
                            )
                        }
                        .testTag("preset_bg_save_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "SAVE BACKGROUND",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }

    if (showHexDialog) {
        HexColorDialog(
            title = "Backdrop Color",
            initialArgb = draftColorArgb ?: 0xFF0E0E0E,
            quickPalette = ColorSwatches.backdropPalette,
            onDismiss = { showHexDialog = false },
            onConfirm = { argb ->
                draftColorArgb = argb
                val color = Color(argb)
                val isLight = (0.299f * color.red + 0.587f * color.green + 0.114f * color.blue) > 0.60f
                if (draftBackdrop == BackdropStyle.TRANSPARENT ||
                    draftBackdrop == BackdropStyle.GRADIENT_DUSK ||
                    draftBackdrop == BackdropStyle.GRADIENT_AMBER ||
                    draftBackdrop == BackdropStyle.GRADIENT_AURORA
                ) {
                    draftBackdrop = if (isLight) BackdropStyle.SOLID_LIGHT else BackdropStyle.SOLID_DARK
                }
                if (draftOpacity < 0.25f) {
                    draftOpacity = 0.90f
                }
                showHexDialog = false
            }
        )
    }
}
