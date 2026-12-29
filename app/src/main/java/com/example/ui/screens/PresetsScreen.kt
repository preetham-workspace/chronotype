package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.ClockPreset
import com.example.model.CuratedPresets
import com.example.model.PresetBackgroundOverride
import com.example.model.PresetMood
import com.example.model.PreviewWallpaper
import com.example.ui.ChronoUiState
import com.example.ui.components.ClockWidgetSurface
import com.example.ui.components.ImportPresetDialog
import com.example.ui.components.PresetBackgroundSheet
import com.example.ui.theme.SlateInactive
import com.example.util.PresetShareUtil
import java.io.File
import java.util.Locale

private fun PresetMood.displayTitle(): String =
    label.lowercase(Locale.getDefault()).replaceFirstChar { it.uppercase() }

@Composable
fun PresetsScreen(
    uiState: ChronoUiState,
    nowMillis: Long,
    onApplyPreset: (ClockPreset) -> Unit,
    onDeletePreset: (String) -> Unit,
    onToggleFavoritePreset: (String) -> Unit,
    onImportPreset: (ClockPreset) -> Unit,
    onSavePresetBackground: (String, PresetBackgroundOverride) -> Unit,
    onResetPresetBackground: (String) -> Unit,
    onImportPresetWallpaper: (String, Uri, (String) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingPreset by remember { mutableStateOf<ClockPreset?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var activeMood by remember { mutableStateOf(PresetMood.ALL) }

    val filteredSaved = remember(uiState.savedPresets, query, activeMood) {
        uiState.savedPresets.filter { preset ->
            val matchMood = activeMood == PresetMood.ALL || preset.mood == activeMood
            val matchQ = query.isBlank() ||
                preset.name.contains(query, ignoreCase = true) ||
                preset.subtitle.contains(query, ignoreCase = true)
            matchMood && matchQ
        }
    }
    val filteredCurated = remember(query, activeMood) {
        CuratedPresets.builtIn.filter { preset ->
            val matchMood = activeMood == PresetMood.ALL || preset.mood == activeMood
            val matchQ = query.isBlank() ||
                preset.name.contains(query, ignoreCase = true) ||
                preset.subtitle.contains(query, ignoreCase = true)
            matchMood && matchQ
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Inline search + import bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .background(MaterialTheme.colorScheme.surface)
                .padding(start = 18.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search presets…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onBackground),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gallery_search_input")
                )
            }
            IconButton(
                onClick = { showImportDialog = true },
                modifier = Modifier.testTag("import_preset_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Download,
                    contentDescription = "Import preset code",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)

        // Calm sentence-case mood tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 8.dp)
        ) {
            PresetMood.entries.forEach { mood ->
                val selected = mood == activeMood
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { activeMood = mood }
                        .testTag("gallery_mood_${mood.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mood.displayTitle(),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (selected) androidx.compose.ui.text.font.FontWeight.Medium else androidx.compose.ui.text.font.FontWeight.Normal
                        ),
                        color = if (selected) MaterialTheme.colorScheme.onBackground else SlateInactive,
                        maxLines = 1
                    )
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .width(24.dp)
                                .height(2.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(MaterialTheme.colorScheme.onBackground)
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (filteredSaved.isNotEmpty()) {
                item {
                    GallerySectionHeader("Saved presets · ${filteredSaved.size}")
                }
                itemsIndexed(filteredSaved, key = { _, p -> p.id }) { idx, preset ->
                    PresetGalleryCard(
                        index = idx + 1,
                        preset = preset,
                        bgOverride = uiState.presetBackgrounds[preset.id],
                        isFavorite = preset.id in uiState.favoritePresetIds,
                        wallpaper = uiState.wallpaper,
                        customWallpaperPath = uiState.customWallpaperPath,
                        nowMillis = nowMillis,
                        onApply = { onApplyPreset(preset) },
                        onToggleFavorite = { onToggleFavoritePreset(preset.id) },
                        onEditBackground = { editingPreset = preset },
                        onDelete = { onDeletePreset(preset.id) }
                    )
                }
            }

            if (filteredCurated.isNotEmpty()) {
                item {
                    val heading = if (activeMood == PresetMood.ALL) "Curated collection" else activeMood.displayTitle()
                    GallerySectionHeader("$heading · ${filteredCurated.size}")
                }
                itemsIndexed(filteredCurated, key = { _, p -> p.id }) { idx, preset ->
                    PresetGalleryCard(
                        index = idx + 1,
                        preset = preset,
                        bgOverride = uiState.presetBackgrounds[preset.id],
                        isFavorite = preset.id in uiState.favoritePresetIds,
                        wallpaper = uiState.wallpaper,
                        customWallpaperPath = uiState.customWallpaperPath,
                        nowMillis = nowMillis,
                        onApply = { onApplyPreset(preset) },
                        onToggleFavorite = { onToggleFavoritePreset(preset.id) },
                        onEditBackground = { editingPreset = preset },
                        onDelete = null
                    )
                }
            }

            if (filteredSaved.isEmpty() && filteredCurated.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No presets match this filter.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    editingPreset?.let { targetPreset ->
        PresetBackgroundSheet(
            preset = targetPreset,
            initialOverride = uiState.presetBackgrounds[targetPreset.id],
            globalWallpaper = uiState.wallpaper,
            globalCustomWallpaperPath = uiState.customWallpaperPath,
            nowMillis = nowMillis,
            onImportPhotoUri = onImportPresetWallpaper,
            onSave = { override ->
                onSavePresetBackground(targetPreset.id, override)
                editingPreset = null
            },
            onReset = {
                onResetPresetBackground(targetPreset.id)
                editingPreset = null
            },
            onDismiss = { editingPreset = null }
        )
    }

    if (showImportDialog) {
        ImportPresetDialog(
            onDismiss = { showImportDialog = false },
            onImport = { imported ->
                onImportPreset(imported)
                showImportDialog = false
            }
        )
    }
}

@Composable
private fun GallerySectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 2.dp, top = 4.dp, bottom = 0.dp)
    )
}

@Composable
private fun PresetGalleryCard(
    index: Int,
    preset: ClockPreset,
    bgOverride: PresetBackgroundOverride?,
    isFavorite: Boolean,
    wallpaper: PreviewWallpaper,
    customWallpaperPath: String?,
    nowMillis: Long,
    onApply: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEditBackground: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val context = LocalContext.current
    var showShareMenu by remember { mutableStateOf(false) }

    val resolvedConfig = remember(preset, bgOverride) { preset.resolveConfig(bgOverride) }
    val effectiveWallpaper = bgOverride?.wallpaper ?: wallpaper
    val effectiveCustomPath = when (bgOverride?.wallpaper) {
        PreviewWallpaper.CUSTOM -> bgOverride.customWallpaperPath ?: customWallpaperPath
        null -> customWallpaperPath
        else -> null
    }
    val useCustom = effectiveWallpaper == PreviewWallpaper.CUSTOM && !effectiveCustomPath.isNullOrBlank()
    val imageModel: Any = remember(effectiveWallpaper, effectiveCustomPath, useCustom) {
        if (useCustom) File(effectiveCustomPath!!) else effectiveWallpaper.drawableRes
    }
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(effectiveWallpaper.drawableRes)
    } else null
    val hasCustomBg = bgOverride?.hasAnyOverride == true

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onApply)
            .testTag("preset_card_${preset.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest),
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
                    config = resolvedConfig,
                    nowMillis = nowMillis,
                    compactPreview = true,
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .height(100.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = preset.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = preset.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("preset_fav_${preset.id}")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                        contentDescription = "Favorite preset for quick cycling",
                        tint = if (isFavorite) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Box {
                    IconButton(
                        onClick = { showShareMenu = true },
                        modifier = Modifier.testTag("preset_share_${preset.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Share preset",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showShareMenu,
                        onDismissRequest = { showShareMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Share preset code") },
                            onClick = {
                                showShareMenu = false
                                PresetShareUtil.sharePresetCode(context, preset.name, resolvedConfig)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Share image card") },
                            onClick = {
                                showShareMenu = false
                                PresetShareUtil.sharePresetImageCard(context, preset.name, resolvedConfig)
                            }
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onEditBackground)
                        .padding(horizontal = 4.dp)
                        .testTag("preset_bg_${preset.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                if (hasCustomBg) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer
                            )
                            .border(
                                1.dp,
                                if (hasCustomBg) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(9.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Wallpaper,
                            contentDescription = "Change background for ${preset.name}",
                            tint = if (hasCustomBg) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Backdrop",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasCustomBg) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete_preset),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}
