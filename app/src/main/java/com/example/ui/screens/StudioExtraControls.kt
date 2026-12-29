package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.BackdropTexture
import com.example.model.ClockWidgetConfig
import com.example.model.DateFormatStyle
import com.example.model.MetaDivider
import com.example.model.WeatherCache
import com.example.model.WorldCityCatalog
import com.example.util.PresetShareUtil
import com.example.widget.WeatherAndCalendarProvider
import kotlin.math.roundToInt

@Composable
fun ContrastGuardBanner(
    config: ClockWidgetConfig,
    onAutoFix: (Long) -> Unit
) {
    val bgArgb = PresetShareUtil.estimateEffectiveBackdropArgb(config)
    val ratio = PresetShareUtil.contrastRatio(config.textColorArgb, bgArgb)
    val isLow = ratio < 3.0f
    if (!isLow && config.backdropOpacity > 0.25f) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "READABILITY CONTRAST",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = String.format("%.1f:1  OK", ratio),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
    } else if (isLow) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = "Low contrast warning",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = String.format("LOW CONTRAST  ·  %.1f:1", ratio),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Text may be hard to read on this backdrop",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "AUTO FIX",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable { onAutoFix(PresetShareUtil.suggestedContrastTextArgb(bgArgb)) }
                    .padding(horizontal = 6.dp, vertical = 8.dp)
                    .testTag("contrast_auto_fix_button")
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
    }
}

@Composable
fun AutoDayNightRow(
    config: ClockWidgetConfig,
    onUpdateConfig: ((ClockWidgetConfig) -> ClockWidgetConfig) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onUpdateConfig { it.copy(autoDayNight = !it.autoDayNight) } }
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("auto_day_night_row"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("Auto Day / Night", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Invert card & ink automatically with system theme",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = config.autoDayNight,
            onCheckedChange = { enabled -> onUpdateConfig { it.copy(autoDayNight = enabled) } },
            colors = SwitchDefaults.colors(
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                checkedThumbColor = Color.White
            )
        )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
}

@Composable
fun WidgetPhotoBackdropSection(
    config: ClockWidgetConfig,
    onPickWidgetPhoto: () -> Unit,
    onUpdateConfig: ((ClockWidgetConfig) -> ClockWidgetConfig) -> Unit
) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "PHOTO INSIDE WIDGET",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (config.backdropPhotoPath != null) {
                Text(
                    text = "CLEAR",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { onUpdateConfig { it.copy(backdropPhotoPath = null, backdropBlur = 0f) } }
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                        .testTag("clear_widget_photo_button")
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = if (config.backdropPhotoPath != null) MaterialTheme.colorScheme.onBackground else Color.Transparent,
            border = BorderStroke(
                1.dp,
                if (config.backdropPhotoPath != null) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(6.dp))
                .clickable(onClick = onPickWidgetPhoto)
                .testTag("pick_widget_photo_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.AddPhotoAlternate,
                    contentDescription = null,
                    tint = if (config.backdropPhotoPath != null) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (config.backdropPhotoPath != null) "CHANGE WIDGET PHOTO" else "EMBED PHOTO IN WIDGET",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (config.backdropPhotoPath != null) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface
                )
            }
        }
        if (config.backdropPhotoPath != null) {
            ExtraSlider(
                label = "PHOTO BLUR",
                valueText = "${(config.backdropBlur * 100).roundToInt()}%",
                value = config.backdropBlur,
                range = 0f..1f,
                onValueChange = { v -> onUpdateConfig { it.copy(backdropBlur = v) } }
            )
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
}

@Composable
fun BackdropTextureSection(
    config: ClockWidgetConfig,
    onUpdateConfig: ((ClockWidgetConfig) -> ClockWidgetConfig) -> Unit
) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "SURFACE TEXTURE",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            BackdropTexture.entries.forEach { texture ->
                Box(modifier = Modifier.weight(1f)) {
                    FlatOptionButton(
                        label = texture.label,
                        selected = config.backdropTexture == texture,
                        onClick = { onUpdateConfig { it.copy(backdropTexture = texture) } },
                        fillWidth = true,
                        testTag = "texture_${texture.id}"
                    )
                }
            }
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
}

@Composable
fun FineLayoutSection(
    config: ClockWidgetConfig,
    onUpdateConfig: ((ClockWidgetConfig) -> ClockWidgetConfig) -> Unit
) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "FINE GEOMETRY",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        ExtraSlider(
            label = "BORDER WIDTH",
            valueText = String.format("%.1f DP", config.borderWidthDp),
            value = config.borderWidthDp,
            range = 0f..4f,
            onValueChange = { v -> onUpdateConfig { it.copy(borderWidthDp = v) } }
        )
        ExtraSlider(
            label = "VERTICAL SHIFT",
            valueText = String.format("%+.0f DP", config.verticalOffsetDp),
            value = config.verticalOffsetDp,
            range = -18f..18f,
            onValueChange = { v -> onUpdateConfig { it.copy(verticalOffsetDp = v) } }
        )
        OutlinedTextField(
            value = config.cornerBadge,
            onValueChange = { raw -> onUpdateConfig { it.copy(cornerBadge = raw.take(16)) } },
            label = { Text("Corner badge") },
            placeholder = { Text("STUDIO A, UTC+9…") },
            singleLine = true,
            shape = RoundedCornerShape(6.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.onBackground,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("corner_badge_input")
        )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DateAndDividerSection(
    config: ClockWidgetConfig,
    onUpdateConfig: ((ClockWidgetConfig) -> ClockWidgetConfig) -> Unit
) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "DATE FORMAT",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DateFormatStyle.entries.forEach { fmt ->
                FlatOptionButton(
                    label = fmt.label,
                    selected = config.dateFormat == fmt,
                    onClick = { onUpdateConfig { it.copy(dateFormat = fmt) } },
                    testTag = "date_fmt_${fmt.id}"
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = "DIVIDER GLYPH",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MetaDivider.entries.forEach { div ->
                Box(modifier = Modifier.weight(1f)) {
                    FlatOptionButton(
                        label = div.label,
                        selected = config.metaDivider == div,
                        onClick = { onUpdateConfig { it.copy(metaDivider = div) } },
                        fillWidth = true
                    )
                }
            }
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
}

@Composable
fun WeatherAndCalendarSection(
    config: ClockWidgetConfig,
    weatherCache: WeatherCache?,
    onUpdateConfig: ((ClockWidgetConfig) -> ClockWidgetConfig) -> Unit,
    onRefreshWeather: (String) -> Unit
) {
    val context = LocalContext.current
    val calendarPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onUpdateConfig { it.copy(showNextEvent = true) }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LIVE WEATHER & CALENDAR",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (config.showWeather) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onRefreshWeather(config.weatherCityId) }
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                            .testTag("refresh_weather_button")
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Refresh weather", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(4.dp))
                        Text("SYNC", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FlatOptionButton(
                    label = "Weather",
                    selected = config.showWeather,
                    onClick = {
                        val next = !config.showWeather
                        onUpdateConfig { it.copy(showWeather = next) }
                        if (next) onRefreshWeather(config.weatherCityId)
                    },
                    testTag = "toggle_weather_button"
                )
                if (config.showWeather) {
                    FlatOptionButton(
                        label = if (config.weatherFahrenheit) "°F" else "°C",
                        selected = true,
                        onClick = { onUpdateConfig { it.copy(weatherFahrenheit = !it.weatherFahrenheit) } }
                    )
                }
                FlatOptionButton(
                    label = "Next Event",
                    selected = config.showNextEvent,
                    onClick = {
                        if (config.showNextEvent) {
                            onUpdateConfig { it.copy(showNextEvent = false) }
                        } else if (WeatherAndCalendarProvider.hasCalendarPermission(context)) {
                            onUpdateConfig { it.copy(showNextEvent = true) }
                        } else {
                            calendarPermLauncher.launch(Manifest.permission.READ_CALENDAR)
                        }
                    },
                    testTag = "toggle_calendar_event_button"
                )
            }
            if (config.showWeather) {
                Text(
                    text = weatherCache?.format(config.weatherFahrenheit) ?: "Tap SYNC to load live temperature via Open-Meteo",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (config.showWeather) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 14.dp)
            ) {
                items(WorldCityCatalog.cities, key = { "w_${it.id}" }) { city ->
                    FlatOptionButton(
                        label = "${city.code} ${city.name}",
                        selected = config.weatherCityId == city.id,
                        onClick = {
                            onUpdateConfig { it.copy(weatherCityId = city.id) }
                            onRefreshWeather(city.id)
                        }
                    )
                }
            }
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
}

@Composable
private fun ExtraSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onBackground)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.onBackground,
                activeTrackColor = MaterialTheme.colorScheme.onBackground,
                inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
            )
        )
    }
}
