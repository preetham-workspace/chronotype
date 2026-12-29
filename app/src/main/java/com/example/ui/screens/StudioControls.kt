package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AlignmentMode
import com.example.model.BackdropStyle
import com.example.model.ClockFontCatalog
import com.example.model.ClockFontStyle
import com.example.model.ClockLayout
import com.example.model.ClockWidgetConfig
import com.example.model.ColorSwatches
import com.example.model.TextEffect
import com.example.model.WidgetTapAction
import com.example.model.WorldCityCatalog
import com.example.ui.components.LabeledChronoSlider
import com.example.ui.theme.NumericReadoutStyle
import kotlin.math.roundToInt

@Composable
fun FontTabPanel(
    config: ClockWidgetConfig,
    quickFonts: List<ClockFontStyle>,
    onSelectFont: (String) -> Unit,
    onOpenAllFonts: () -> Unit,
    onUpdateConfig: ((ClockWidgetConfig) -> ClockWidgetConfig) -> Unit
) {
    var showPairing by remember { mutableStateOf(false) }

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionTitle("Typeface")
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenAllFonts)
                    .padding(vertical = 6.dp, horizontal = 8.dp)
                    .testTag("browse_all_fonts_button")
            ) {
                Text(
                    text = "Browse all ${ClockFontCatalog.allFonts.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp)
        ) {
            items(quickFonts, key = { it.id }) { font ->
                val selected = font.id == config.fontId
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .width(108.dp)
                        .height(80.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectFont(font.id) }
                        .testTag("quick_font_${font.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "09:41",
                            style = TextStyle(
                                fontFamily = font.composeFontFamily,
                                fontSize = (22f * font.scaleMultiplier.coerceIn(0.68f, 1.12f)).sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontFeatureSettings = "tnum"
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = font.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        SoftDivider()

        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LabeledChronoSlider(
                label = "Scale",
                valueText = "${(config.fontScale * 100).roundToInt()}%",
                value = config.fontScale,
                range = 0.65f..1.45f,
                onValueChange = { v -> onUpdateConfig { it.copy(fontScale = v) } }
            )
            LabeledChronoSlider(
                label = "Letter spacing",
                valueText = String.format("%+.2f", config.letterSpacing),
                value = config.letterSpacing,
                range = -0.08f..0.22f,
                onValueChange = { v -> onUpdateConfig { it.copy(letterSpacing = v) } }
            )
            LabeledChronoSlider(
                label = "Slant",
                valueText = if (config.italicSlant < 0.01f) "0°" else "${(config.italicSlant * 100).roundToInt()}°",
                value = config.italicSlant,
                range = 0f..0.26f,
                onValueChange = { v -> onUpdateConfig { it.copy(italicSlant = v) } }
            )
        }

        SoftDivider()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showPairing = !showPairing }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Secondary font", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Date & metadata · ${config.metaFont.displayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = if (showPairing) "Done" else "Change",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        if (showPairing) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp)
            ) {
                items(ClockFontCatalog.allFonts, key = { "meta_${it.id}" }) { font ->
                    val selected = font.id == config.metaFontId
                    FlatOptionButton(
                        label = font.displayName,
                        selected = selected,
                        onClick = { onUpdateConfig { it.copy(metaFontId = font.id) } },
                        customFont = font.composeFontFamily
                    )
                }
            }
        }
        SoftDivider()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LayoutTabPanel(
    config: ClockWidgetConfig,
    onPickWidgetPhoto: () -> Unit,
    onPickCustomBackdropColor: () -> Unit,
    onUpdateConfig: ((ClockWidgetConfig) -> ClockWidgetConfig) -> Unit
) {
    Column {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionTitle("Clock format (${ClockLayout.entries.size})")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ClockLayout.entries.forEach { layout ->
                    FlatOptionButton(
                        label = layout.label,
                        selected = config.layout == layout,
                        onClick = { onUpdateConfig { it.copy(layout = layout) } },
                        testTag = "layout_${layout.id}"
                    )
                }
            }
        }

        if (config.layout == ClockLayout.WORLD_CLOCK || config.layout == ClockLayout.WORLD_TRIPLE) {
            SoftDivider()
            Column(
                modifier = Modifier.padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(Modifier.padding(horizontal = 16.dp)) { SectionTitle("Second city") }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    items(WorldCityCatalog.cities, key = { it.id }) { city ->
                        FlatOptionButton(
                            label = "${city.code} · ${city.name}",
                            selected = config.secondaryTimezoneId == city.timezoneId,
                            onClick = { onUpdateConfig { it.copy(secondaryTimezoneId = city.timezoneId) } },
                            testTag = "city_${city.id}"
                        )
                    }
                }
            }
        }
        if (config.layout == ClockLayout.WORLD_TRIPLE) {
            SoftDivider()
            Column(
                modifier = Modifier.padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(Modifier.padding(horizontal = 16.dp)) { SectionTitle("Third city") }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    items(WorldCityCatalog.cities, key = { "c3_${it.id}" }) { city ->
                        FlatOptionButton(
                            label = "${city.code} · ${city.name}",
                            selected = config.tertiaryTimezoneId == city.timezoneId,
                            onClick = { onUpdateConfig { it.copy(tertiaryTimezoneId = city.timezoneId) } },
                            testTag = "city3_${city.id}"
                        )
                    }
                }
            }
        }

        SoftDivider()

        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionTitle("Backdrop")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BackdropStyle.entries.forEach { style ->
                    FlatOptionButton(
                        label = style.label,
                        selected = config.backdrop == style,
                        onClick = {
                            onUpdateConfig { current ->
                                val autoOpacity = when (style) {
                                    BackdropStyle.TRANSPARENT -> 0f
                                    BackdropStyle.SOLID_LIGHT -> 0.92f
                                    BackdropStyle.SOLID_DARK -> 0.88f
                                    BackdropStyle.GLASS -> 0.45f
                                    else -> current.backdropOpacity.coerceAtLeast(0.55f)
                                }
                                val clearCustomColor = style == BackdropStyle.TRANSPARENT ||
                                    style == BackdropStyle.GRADIENT_DUSK ||
                                    style == BackdropStyle.GRADIENT_AMBER ||
                                    style == BackdropStyle.GRADIENT_AURORA
                                current.copy(
                                    backdrop = style,
                                    backdropOpacity = autoOpacity,
                                    backdropColorArgb = if (clearCustomColor) null else current.backdropColorArgb
                                )
                            }
                        },
                        testTag = "backdrop_${style.id}"
                    )
                }
            }
        }

        SoftDivider()

        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LabeledChronoSlider(
                label = "Opacity",
                valueText = "${(config.backdropOpacity * 100).roundToInt()}%",
                value = config.backdropOpacity,
                range = 0f..1f,
                onValueChange = { v -> onUpdateConfig { it.copy(backdropOpacity = v) } }
            )
            LabeledChronoSlider(
                label = "Corner radius",
                valueText = "${config.cornerRadiusDp.roundToInt()} dp",
                value = config.cornerRadiusDp,
                range = 0f..36f,
                onValueChange = { v -> onUpdateConfig { it.copy(cornerRadiusDp = v) } }
            )
        }

        SoftDivider()

        SwatchStrip(
            label = "Backdrop color",
            palette = ColorSwatches.backdropPalette,
            selectedArgb = config.backdropColorArgb,
            onSelect = { argb ->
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
                    cur.copy(
                        backdrop = nextBd,
                        backdropColorArgb = argb,
                        backdropOpacity = cur.backdropOpacity.coerceAtLeast(0.88f)
                    )
                }
            },
            onPickCustomHex = onPickCustomBackdropColor
        )

        SoftDivider()

        WidgetPhotoBackdropSection(
            config = config,
            onPickWidgetPhoto = onPickWidgetPhoto,
            onUpdateConfig = onUpdateConfig
        )

        BackdropTextureSection(config = config, onUpdateConfig = onUpdateConfig)

        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionTitle("Alignment")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AlignmentMode.entries.forEach { mode ->
                    Box(modifier = Modifier.weight(1f)) {
                        FlatOptionButton(
                            label = mode.label,
                            selected = config.alignment == mode,
                            onClick = { onUpdateConfig { it.copy(alignment = mode) } },
                            fillWidth = true
                        )
                    }
                }
            }
        }
        SoftDivider()

        FineLayoutSection(config = config, onUpdateConfig = onUpdateConfig)
    }
}

@Composable
fun ColorTabPanel(
    config: ClockWidgetConfig,
    onUpdateConfig: ((ClockWidgetConfig) -> ClockWidgetConfig) -> Unit,
    onPickCustomTextColor: () -> Unit,
    onPickCustomAccentColor: () -> Unit
) {
    Column {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionTitle("Render effect")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextEffect.entries.forEach { effect ->
                    Box(modifier = Modifier.weight(1f)) {
                        FlatOptionButton(
                            label = effect.label,
                            selected = config.textEffect == effect,
                            onClick = { onUpdateConfig { it.copy(textEffect = effect) } },
                            fillWidth = true,
                            testTag = "effect_${effect.id}"
                        )
                    }
                }
            }
        }

        SoftDivider()

        SwatchStrip(
            label = "Primary ink",
            palette = ColorSwatches.textPalette,
            selectedArgb = config.textColorArgb,
            onSelect = { argb -> onUpdateConfig { it.copy(textColorArgb = argb) } },
            onPickCustomHex = onPickCustomTextColor
        )

        SoftDivider()

        SwatchStrip(
            label = "Accent ink",
            palette = ColorSwatches.accentPalette,
            selectedArgb = config.accentColorArgb,
            onSelect = { argb -> onUpdateConfig { it.copy(accentColorArgb = argb) } },
            onPickCustomHex = onPickCustomAccentColor
        )

        SoftDivider()

        ContrastGuardBanner(
            config = config,
            onAutoFix = { suggested -> onUpdateConfig { it.copy(textColorArgb = suggested) } }
        )

        AutoDayNightRow(config = config, onUpdateConfig = onUpdateConfig)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onUpdateConfig { it.copy(shadowEnabled = !it.shadowEnabled) } }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text("Drop shadow", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Subtle contrast lift over photographs",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = config.shadowEnabled,
                onCheckedChange = { enabled -> onUpdateConfig { it.copy(shadowEnabled = enabled) } },
                colors = SwitchDefaults.colors(
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    uncheckedBorderColor = MaterialTheme.colorScheme.outline
                )
            )
        }
        SoftDivider()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoreTabPanel(
    config: ClockWidgetConfig,
    weatherCache: com.example.model.WeatherCache?,
    onRefreshWeather: (String) -> Unit,
    onUpdateConfig: ((ClockWidgetConfig) -> ClockWidgetConfig) -> Unit,
    onReset: () -> Unit
) {
    Column {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionTitle("Time & date")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlatOptionButton("24-hour", config.use24Hour, onClick = { onUpdateConfig { c -> c.copy(use24Hour = !c.use24Hour) } })
                FlatOptionButton("Seconds", config.showSeconds, onClick = { onUpdateConfig { c -> c.copy(showSeconds = !c.showSeconds) } })
                if (!config.use24Hour) {
                    FlatOptionButton("AM / PM", config.showAmPm, onClick = { onUpdateConfig { c -> c.copy(showAmPm = !c.showAmPm) } })
                }
                FlatOptionButton("Leading 0", config.showLeadingZero, onClick = { onUpdateConfig { c -> c.copy(showLeadingZero = !c.showLeadingZero) } })
                FlatOptionButton("Weekday", config.showWeekday, onClick = { onUpdateConfig { c -> c.copy(showWeekday = !c.showWeekday) } })
                FlatOptionButton("Date", config.showDate, onClick = { onUpdateConfig { c -> c.copy(showDate = !c.showDate) } })
                FlatOptionButton("Uppercase", config.uppercaseDate, onClick = { onUpdateConfig { c -> c.copy(uppercaseDate = !c.uppercaseDate) } })
            }
        }

        SoftDivider()

        DateAndDividerSection(config = config, onUpdateConfig = onUpdateConfig)

        WeatherAndCalendarSection(
            config = config,
            weatherCache = weatherCache,
            onUpdateConfig = onUpdateConfig,
            onRefreshWeather = onRefreshWeather
        )

        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionTitle("Status line")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlatOptionButton("Battery %", config.showBattery, onClick = { onUpdateConfig { c -> c.copy(showBattery = !c.showBattery) } })
                FlatOptionButton("Next alarm", config.showNextAlarm, onClick = { onUpdateConfig { c -> c.copy(showNextAlarm = !c.showNextAlarm) } })
                FlatOptionButton("Greeting", config.autoGreeting, onClick = { onUpdateConfig { c -> c.copy(autoGreeting = !c.autoGreeting) } })
            }
            OutlinedTextField(
                value = config.customGreeting,
                onValueChange = { raw -> onUpdateConfig { it.copy(customGreeting = raw.take(28)) } },
                label = { Text("Custom note") },
                placeholder = { Text("Focus mode, Studio A…") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_greeting_input")
            )
        }

        SoftDivider()

        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionTitle("Widget tap action")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WidgetTapAction.entries.forEach { action ->
                    FlatOptionButton(
                        label = action.label,
                        selected = config.tapAction == action,
                        onClick = { onUpdateConfig { it.copy(tapAction = action) } },
                        testTag = "tap_${action.id}"
                    )
                }
            }
        }

        SoftDivider()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onReset)
                .padding(horizontal = 16.dp, vertical = 18.dp)
                .testTag("reset_defaults_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier.size(17.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.action_reset),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        SoftDivider()
    }
}

@Composable
fun FlatOptionButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    fillWidth: Boolean = false,
    testTag: String? = null,
    customFont: androidx.compose.ui.text.font.FontFamily? = null
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp)
        ) {
            Text(
                text = label,
                style = if (customFont != null) {
                    TextStyle(fontFamily = customFont, fontSize = 14.sp)
                } else {
                    MaterialTheme.typography.labelMedium
                },
                color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SwatchStrip(
    label: String,
    palette: List<Pair<String, Long>>,
    selectedArgb: Long?,
    onSelect: (Long) -> Unit,
    onPickCustomHex: () -> Unit
) {
    val swatchDesc = stringResource(R.string.cd_color_swatch)
    Column(
        modifier = Modifier.padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionTitle(label)
            Text(
                text = selectedArgb?.let { String.format("#%06X", it and 0xFFFFFF) } ?: "Custom hex",
                style = if (selectedArgb != null) NumericReadoutStyle else MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onPickCustomHex)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp)
        ) {
            items(palette) { (name, argb) ->
                val selected = selectedArgb == argb
                val c = Color(argb)
                val isLight = (0.299f * c.red + 0.587f * c.green + 0.114f * c.blue) > 0.60f
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .semantics { contentDescription = "$swatchDesc: $name" }
                        .clickable { onSelect(argb) }
                        .background(c, RoundedCornerShape(10.dp))
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = if (isLight) Color(0xFF101113) else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onBackground
    )
}

@Composable
internal fun SoftDivider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
}
