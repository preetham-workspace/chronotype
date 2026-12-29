package com.example.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.model.BackdropStyle
import com.example.model.ClockWidgetConfig
import com.example.model.WeatherCache
import com.example.ui.components.ClockWidgetSurface
import com.example.widget.SystemInfoProvider
import com.example.widget.WeatherAndCalendarProvider
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.random.Random

@Composable
fun DeskClockScreen(
    config: ClockWidgetConfig,
    nowMillis: Long,
    weatherCache: WeatherCache?,
    onNextPreset: () -> Unit,
    onPreviousPreset: () -> Unit,
    onRandomizeFont: () -> Unit,
    onExit: () -> Unit
) {
    BackHandler(onBack = onExit)

    val context = LocalContext.current
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    var showControls by remember { mutableStateOf(true) }
    var dimAmount by remember { mutableFloatStateOf(0.92f) }
    var redNightMode by remember { mutableStateOf(false) }

    // Subtle anti-burn-in pixel shift every 25 seconds
    var shiftX by remember { mutableIntStateOf(0) }
    var shiftY by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(25_000L)
            shiftX = Random.nextInt(-18, 19)
            shiftY = Random.nextInt(-14, 15)
        }
    }
    val animatedOffset by animateIntOffsetAsState(
        targetValue = IntOffset(shiftX, shiftY),
        animationSpec = tween(1600),
        label = "burnInShift"
    )

    val deskConfig = remember(config, redNightMode) {
        if (redNightMode) {
            config.copy(
                backdrop = BackdropStyle.TRANSPARENT,
                backdropPhotoPath = null,
                textColorArgb = 0xFFFF4040,
                accentColorArgb = 0xFFB82A2A,
                shadowEnabled = false
            )
        } else {
            config.copy(backdrop = BackdropStyle.TRANSPARENT, backdropPhotoPath = null)
        }
    }

    val deskStatus = remember(nowMillis / 30_000L, weatherCache, config.weatherFahrenheit) {
        val dateStr = SimpleDateFormat("EEE · MMM d", Locale.getDefault()).format(Date(nowMillis)).uppercase(Locale.getDefault())
        val bat = SystemInfoProvider.getBatteryInfo(context)?.let { (pct, chg) ->
            if (chg) "CHG $pct%" else "BAT $pct%"
        }
        val alm = SystemInfoProvider.getNextAlarmText(context)?.let { "ALM $it" }
        val evt = WeatherAndCalendarProvider.getNextCalendarEvent(context)?.let { "EVT $it" }
        val wth = weatherCache?.format(config.weatherFahrenheit)
        listOfNotNull(dateStr, bat, alm, wth, evt).joinToString("  ·  ").uppercase(Locale.getDefault())
    }

    var horizontalAccum by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { horizontalAccum = 0f },
                    onHorizontalDrag = { _, dragAmount -> horizontalAccum += dragAmount },
                    onDragEnd = {
                        if (horizontalAccum < -120f) onNextPreset()
                        else if (horizontalAccum > 120f) onPreviousPreset()
                        horizontalAccum = 0f
                    }
                )
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    dimAmount = (dimAmount - dragAmount / 700f).coerceIn(0.18f, 1.0f)
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { showControls = !showControls }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .offset { animatedOffset }
                .padding(horizontal = 24.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            ClockWidgetSurface(
                config = deskConfig,
                nowMillis = nowMillis,
                weatherCache = weatherCache,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = deskStatus,
                style = MaterialTheme.typography.labelSmall,
                color = if (redNightMode) Color(0xCCFF5555) else Color(0x99F5F4F0),
                maxLines = 1
            )
        }

        // Software dimming veil
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = (1f - dimAmount).coerceIn(0f, 0.85f)))
        )

        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(200)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(18.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xCC0E0E0E),
                    border = BorderStroke(1.dp, Color(0xFF2E2E2E)),
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Text(
                        text = "SWIPE ↔ PRESET · ↕ DIM  ·  ${config.font.displayName.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (redNightMode) Color(0xFFFF6666) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }

                IconButton(
                    onClick = onExit,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = Color(0xCC0E0E0E),
                        contentColor = Color(0xFFF5F4F0)
                    ),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("exit_desk_clock_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Exit desk clock")
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xE00E0E0E),
                    border = BorderStroke(1.dp, Color(0xFF2E2E2E)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Brightness4,
                                contentDescription = null,
                                tint = Color(0xFFF5F4F0).copy(alpha = 0.8f),
                                modifier = Modifier.size(18.dp)
                            )
                            Slider(
                                value = dimAmount,
                                onValueChange = { dimAmount = it },
                                valueRange = 0.18f..1.0f,
                                colors = SliderDefaults.colors(
                                    thumbColor = if (redNightMode) Color(0xFFFF5555) else MaterialTheme.colorScheme.primary,
                                    activeTrackColor = if (redNightMode) Color(0xFFFF5555) else MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = Color(0xFF2A2A2A)
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = redNightMode,
                                onClick = { redNightMode = !redNightMode },
                                label = { Text("NIGHT RED", style = MaterialTheme.typography.labelSmall) },
                                shape = RoundedCornerShape(6.dp),
                                leadingIcon = {
                                    Icon(Icons.Rounded.NightlightRound, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFF3A1212),
                                    selectedLabelColor = Color(0xFFFF7A7A),
                                    selectedLeadingIconColor = Color(0xFFFF7A7A),
                                    labelColor = Color(0xFFF5F4F0)
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = redNightMode,
                                    borderColor = Color(0xFF333333),
                                    selectedBorderColor = Color(0xFFFF5555)
                                ),
                                modifier = Modifier.testTag("desk_red_mode_chip")
                            )
                            Spacer(Modifier.weight(1f))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF1A1A1A),
                                border = BorderStroke(1.dp, Color(0xFF333333)),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clickable(onClick = onRandomizeFont)
                                    .testTag("desk_shuffle_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                ) {
                                    Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("SHUFFLE", style = MaterialTheme.typography.labelSmall, color = Color(0xFFF5F4F0))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
