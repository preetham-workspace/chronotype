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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.BackdropTexture
import com.example.model.ClockWidgetConfig
import com.example.model.DateFormatStyle
import com.example.model.MetaDivider
import com.example.model.WeatherCache
import com.example.model.WorldCityCatalog
import com.example.ui.components.LabeledChronoSlider
import com.example.ui.theme.NumericReadoutStyle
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
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Readability contrast",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = String.format("%.1f:1 · Good", ratio),
                style = NumericReadoutStyle,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        SoftDivider()
    } else if (isLow) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.primaryContainer)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = "Low contrast warning",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = String.format("Low contrast · %.1f:1", ratio),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "Text may be hard to read on this backdrop",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "Auto fix",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onAutoFix(PresetShareUtil.suggestedContrastTextArgb(bgArgb)) }
                    .padding(horizontal = 8.dp, vertical = 8.dp)
                    .testTag("contrast_auto_fix_button")
            )
        }
        SoftDivider()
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
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .testTag("auto_day_night_row"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text("Auto day / night", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Match card & ink with your system theme",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = config.autoDayNight,
            onCheckedChange = { enabled -> onUpdateConfig { it.copy(autoDayNight = enabled) } },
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

@Composable
fun WidgetPhotoBackdropSection(
    config: ClockWidgetConfig,
    onPickWidgetPhoto: () -> Unit,
    onUpdateConfig: ((ClockWidgetConfig) -> ClockWidgetConfig) -> Unit
) {
    Column(
        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionTitle("Photo inside widget")
            if (config.backdropPhotoPath != null) {
                Text(
                    text = "Remove",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onUpdateConfig { it.copy(backdropPhotoPath = null, backdropBlur = 0f) } }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("clear_widget_photo_button")
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (config.backdropPhotoPath != null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(
                1.dp,
                if (config.backdropPhotoPath != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(10.dp))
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
                    tint = if (config.backdropPhotoPath != null) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (config.backdropPhotoPath != null) "Change widget photo" else "Embed photo in widget",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (config.backdropPhotoPath != null) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                )
            }
        }
        if (config.backdropPhotoPath != null) {
            LabeledChronoSlider(
                label = "Photo blur",
                valueText = "${(config.backdropBlur * 100).roundToInt()}%",
                value = config.backdropBlur,
                range = 0f..1f,
                onValueChange = { v -> onUpdateConfig { it.copy(backdropBlur = v) } }
            )
        }
    }
    SoftDivider()
}

@Composable
fun BackdropTextureSection(
    config: ClockWidgetConfig,
    onUpdateConfig: ((ClockWidgetConfig) -> ClockWidgetConfig) -> Unit
) {
    Column(
        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionTitle("Surface texture")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
    SoftDivider()
}

@Composable
fun FineLayoutSection(
    config: ClockWidgetConfig,
    onUpdateConfig: ((ClockWidgetConfig) -> ClockWidgetConfig) -> Unit
) {
    Column(
        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionTitle("Fine geometry")
        LabeledChronoSlider(
            label = "Border width",
            valueText = String.format("%.1f dp", config.borderWidthDp),
            value = config.borderWidthDp,
            range = 0f..4f,
            onValueChange = { v -> onUpdateConfig { it.copy(borderWidthDp = v) } }
        )
        LabeledChronoSlider(
            label = "Vertical offset",
            valueText = String.format("%+.0f dp", config.verticalOffsetDp),
            value = config.verticalOffsetDp,
            range = -18f..18f,
            onValueChange = { v -> onUpdateConfig { it.copy(verticalOffsetDp = v) } }
        )
        OutlinedTextField(
            value = config.cornerBadge,
            onValueChange = { raw -> onUpdateConfig { it.copy(cornerBadge = raw.take(16)) } },
            label = { Text("Corner badge") },
            placeholder = { Text("Studio A, UTC+9…") },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("corner_badge_input")
        )
    }
    SoftDivider()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DateAndDividerSection(
    config: ClockWidgetConfig,
    onUpdateConfig: ((ClockWidgetConfig) -> ClockWidgetConfig) -> Unit
) {
    Column(
        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionTitle("Date format")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
        Spacer(Modifier.height(4.dp))
        SectionTitle("Divider")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
    SoftDivider()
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

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionTitle("Weather & calendar")
                if (config.showWeather) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onRefreshWeather(config.weatherCityId) }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("refresh_weather_button")
                    ) {
                        Icon(
                            Icons.Outlined.Refresh,
                            contentDescription = "Refresh weather",
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "Refresh",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    label = "Next event",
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
                    text = weatherCache?.format(config.weatherFahrenheit) ?: "Tap Refresh to load live temperature via Open-Meteo",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (config.showWeather) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 16.dp)
            ) {
                items(WorldCityCatalog.cities, key = { "w_${it.id}" }) { city ->
                    FlatOptionButton(
                        label = "${city.code} · ${city.name}",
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
    SoftDivider()
}
