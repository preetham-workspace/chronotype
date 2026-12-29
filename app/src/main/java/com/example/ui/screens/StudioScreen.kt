package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.BackdropStyle
import com.example.model.ClockFontCatalog
import com.example.model.ClockFontStyle
import com.example.model.ClockWidgetConfig
import com.example.model.ColorSwatches
import com.example.model.WeatherCache
import com.example.ui.ChronoUiState
import com.example.ui.components.HexColorDialog
import com.example.ui.components.LiveClockStage

private enum class StudioDockTab(val label: String) {
    FONT("FONT"),
    LAYOUT("LAYOUT"),
    COLOR("COLOR"),
    MORE("MORE")
}

@Composable
fun StudioScreen(
    uiState: ChronoUiState,
    nowMillis: Long,
    isWideScreen: Boolean,
    onSelectFont: (String) -> Unit,
    onOpenAllFonts: () -> Unit,
    onUpdateConfig: ((ClockWidgetConfig) -> ClockWidgetConfig) -> Unit,
    onCycleWallpaper: () -> Unit,
    onPickPhoto: () -> Unit,
    onPickWidgetPhoto: () -> Unit,
    onRefreshWeather: (String) -> Unit,
    onRandomize: () -> Unit,
    onReset: () -> Unit,
    onOpenSavePreset: () -> Unit,
    onOpenAddSheet: () -> Unit,
    onSelectWidgetTarget: (Int?) -> Unit,
    onApplyToAllWidgets: () -> Unit,
    modifier: Modifier = Modifier
) {
    val config = uiState.config
    var activeTab by remember { mutableStateOf(StudioDockTab.FONT) }
    var hexDialogTarget by remember { mutableStateOf<String?>(null) }

    val quickFonts = remember(uiState.favoriteFonts, config.fontId) {
        val favs = ClockFontCatalog.allFonts.filter { it.id in uiState.favoriteFonts }
        val extras = ClockFontCatalog.allFonts.filter { it.id !in uiState.favoriteFonts }.take(8)
        (listOf(config.font) + favs + extras).distinctBy { it.id }.take(12)
    }

    if (isWideScreen) {
        Row(modifier = modifier.fillMaxSize()) {
            Column(modifier = Modifier.weight(0.46f).fillMaxHeight()) {
                LiveClockStage(
                    config = config,
                    wallpaper = uiState.wallpaper,
                    customWallpaperPath = uiState.customWallpaperPath,
                    nowMillis = nowMillis,
                    onCycleWallpaper = onCycleWallpaper,
                    onPickPhoto = onPickPhoto,
                    onRandomize = onRandomize,
                    height = 290.dp,
                    weatherCache = uiState.weatherCache
                )
                StudioPrimaryActionStrip(onOpenAddSheet, onOpenSavePreset)
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            Column(modifier = Modifier.weight(0.54f).fillMaxHeight()) {
                if (uiState.pinnedWidgets.isNotEmpty()) {
                    WidgetTargetStrip(uiState, onSelectWidgetTarget, onApplyToAllWidgets)
                }
                UnderlineTabBar(activeTab = activeTab, onSelectTab = { activeTab = it })
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item {
                        StudioTabContent(
                            activeTab, config, quickFonts, uiState.weatherCache,
                            onSelectFont, onOpenAllFonts, onPickWidgetPhoto, onRefreshWeather,
                            onUpdateConfig, onReset,
                            { hexDialogTarget = "text" },
                            { hexDialogTarget = "accent" },
                            { hexDialogTarget = "backdrop" }
                        )
                    }
                }
            }
        }
    } else {
        Column(modifier = modifier.fillMaxSize()) {
            LiveClockStage(
                config = config,
                wallpaper = uiState.wallpaper,
                customWallpaperPath = uiState.customWallpaperPath,
                nowMillis = nowMillis,
                onCycleWallpaper = onCycleWallpaper,
                onPickPhoto = onPickPhoto,
                onRandomize = onRandomize,
                height = 204.dp,
                weatherCache = uiState.weatherCache
            )

            if (uiState.pinnedWidgets.isNotEmpty()) {
                WidgetTargetStrip(uiState, onSelectWidgetTarget, onApplyToAllWidgets)
            }

            UnderlineTabBar(activeTab = activeTab, onSelectTab = { activeTab = it })

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                item {
                    StudioTabContent(
                        activeTab, config, quickFonts, uiState.weatherCache,
                        onSelectFont, onOpenAllFonts, onPickWidgetPhoto, onRefreshWeather,
                        onUpdateConfig, onReset,
                        { hexDialogTarget = "text" },
                        { hexDialogTarget = "accent" },
                        { hexDialogTarget = "backdrop" }
                    )
                }
            }

            StudioPrimaryActionStrip(onOpenAddSheet, onOpenSavePreset)
        }
    }

    when (hexDialogTarget) {
        "text" -> HexColorDialog(
            title = "Clock Ink Color",
            initialArgb = config.textColorArgb,
            quickPalette = ColorSwatches.textPalette,
            onDismiss = { hexDialogTarget = null },
            onConfirm = { argb ->
                onUpdateConfig { it.copy(textColorArgb = argb) }
                hexDialogTarget = null
            }
        )
        "accent" -> HexColorDialog(
            title = "Accent Ink Color",
            initialArgb = config.accentColorArgb,
            quickPalette = ColorSwatches.accentPalette,
            onDismiss = { hexDialogTarget = null },
            onConfirm = { argb ->
                onUpdateConfig { it.copy(accentColorArgb = argb) }
                hexDialogTarget = null
            }
        )
        "backdrop" -> HexColorDialog(
            title = "Backdrop Fill Color",
            initialArgb = config.backdropColorArgb ?: 0xFF0E0E0E,
            quickPalette = ColorSwatches.backdropPalette,
            onDismiss = { hexDialogTarget = null },
            onConfirm = { argb ->
                val c = Color(argb)
                val isLight = (0.299f * c.red + 0.587f * c.green + 0.114f * c.blue) > 0.60f
                onUpdateConfig { cur ->
                    val nextBd = if (cur.backdrop == BackdropStyle.TRANSPARENT ||
                        cur.backdrop == BackdropStyle.GRADIENT_DUSK ||
                        cur.backdrop == BackdropStyle.GRADIENT_AMBER ||
                        cur.backdrop == BackdropStyle.GRADIENT_AURORA
                    ) {
                        if (isLight) BackdropStyle.SOLID_LIGHT else BackdropStyle.SOLID_DARK
                    } else cur.backdrop
                    cur.copy(backdrop = nextBd, backdropColorArgb = argb, backdropOpacity = cur.backdropOpacity.coerceAtLeast(0.88f))
                }
                hexDialogTarget = null
            }
        )
    }
}

@Composable
private fun UnderlineTabBar(
    activeTab: StudioDockTab,
    onSelectTab: (StudioDockTab) -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(MaterialTheme.colorScheme.surface)
        ) {
            StudioDockTab.entries.forEach { tab ->
                val selected = tab == activeTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onSelectTab(tab) }
                        .testTag("studio_tab_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth(0.56f)
                                .height(2.dp)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
    }
}

@Composable
private fun StudioTabContent(
    activeTab: StudioDockTab,
    config: ClockWidgetConfig,
    quickFonts: List<ClockFontStyle>,
    weatherCache: WeatherCache?,
    onSelectFont: (String) -> Unit,
    onOpenAllFonts: () -> Unit,
    onPickWidgetPhoto: () -> Unit,
    onRefreshWeather: (String) -> Unit,
    onUpdateConfig: ((ClockWidgetConfig) -> ClockWidgetConfig) -> Unit,
    onReset: () -> Unit,
    onPickCustomTextColor: () -> Unit,
    onPickCustomAccentColor: () -> Unit,
    onPickCustomBackdropColor: () -> Unit
) {
    AnimatedContent(
        targetState = activeTab,
        transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(90)) },
        label = "studioTabFlat"
    ) { target ->
        when (target) {
            StudioDockTab.FONT -> FontTabPanel(config, quickFonts, onSelectFont, onOpenAllFonts, onUpdateConfig)
            StudioDockTab.LAYOUT -> LayoutTabPanel(config, onPickWidgetPhoto, onPickCustomBackdropColor, onUpdateConfig)
            StudioDockTab.COLOR -> ColorTabPanel(config, onUpdateConfig, onPickCustomTextColor, onPickCustomAccentColor)
            StudioDockTab.MORE -> MoreTabPanel(config, weatherCache, onRefreshWeather, onUpdateConfig, onReset)
        }
    }
}

@Composable
private fun StudioPrimaryActionStrip(
    onOpenAddSheet: () -> Unit,
    onOpenSavePreset: () -> Unit
) {
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clickable(onClick = onOpenAddSheet)
                    .testTag("add_widget_primary_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "PIN WIDGET",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .height(48.dp)
                    .clickable(onClick = onOpenSavePreset)
                    .testTag("save_preset_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 20.dp)
                ) {
                    Text(
                        text = "SAVE",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetTargetStrip(
    uiState: ChronoUiState,
    onSelectWidgetTarget: (Int?) -> Unit,
    onApplyToAllWidgets: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        LazyRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item {
                FlatOptionButton(
                    label = "Default",
                    selected = uiState.selectedWidgetId == null,
                    onClick = { onSelectWidgetTarget(null) }
                )
            }
            items(uiState.pinnedWidgets, key = { it.appWidgetId }) { info ->
                val idx = uiState.pinnedWidgets.indexOf(info) + 1
                FlatOptionButton(
                    label = "${info.sizeKind.code} #$idx",
                    selected = uiState.selectedWidgetId == info.appWidgetId,
                    onClick = { onSelectWidgetTarget(info.appWidgetId) }
                )
            }
        }
        Text(
            text = "SYNC ALL",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clickable(onClick = onApplyToAllWidgets)
                .padding(horizontal = 6.dp, vertical = 8.dp)
        )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
}
