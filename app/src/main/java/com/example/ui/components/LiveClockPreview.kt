package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AlignmentMode
import com.example.model.BackdropStyle
import com.example.model.ClockLayout
import com.example.model.ClockWidgetConfig
import com.example.model.DateFormatStyle
import com.example.model.PreviewWallpaper
import com.example.model.TextEffect
import com.example.model.WeatherCache
import com.example.model.WorldCityCatalog
import com.example.widget.BackdropEffectRenderer
import com.example.widget.BackdropEffectRenderer.drawTextureCompose
import com.example.widget.ClockBitmapRenderer
import com.example.widget.SystemInfoProvider
import kotlinx.coroutines.delay
import java.io.File
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun rememberCurrentTimeMillis(): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000L)
        }
    }
    return now
}

@Composable
fun LiveClockStage(
    config: ClockWidgetConfig,
    wallpaper: PreviewWallpaper,
    customWallpaperPath: String?,
    nowMillis: Long,
    onCycleWallpaper: () -> Unit,
    onPickPhoto: () -> Unit,
    onRandomize: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 224.dp,
    showControls: Boolean = true,
    weatherCache: WeatherCache? = null
) {
    val useCustom = wallpaper == PreviewWallpaper.CUSTOM && customWallpaperPath != null
    val imageModel: Any = remember(wallpaper, customWallpaperPath) {
        if (useCustom) File(customWallpaperPath!!) else wallpaper.drawableRes
    }
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(wallpaper.drawableRes)
    } else null
    var showMockupGrid by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp)
                .height(height)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .border(
                    width = 1.dp,
                    color = if (MaterialTheme.colorScheme.background == com.example.ui.theme.GraphiteCanvas) {
                        com.example.ui.theme.GraphitePreviewBorder
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                    shape = RoundedCornerShape(20.dp)
                )
        ) {
            AsyncImage(
                model = imageModel,
                contentDescription = stringResource(R.string.cd_clock_widget_preview),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.08f))
            )
            if (showMockupGrid) {
                WidgetMockupOverlay()
            }
            ClockWidgetSurface(
                config = config,
                nowMillis = nowMillis,
                weatherCache = weatherCache,
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth(0.92f)
                    .height((height * 0.78f).coerceIn(124.dp, 196.dp))
            )
        }

        if (showControls) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    Text(
                        text = config.font.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${config.layout.label} · ${wallpaper.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showMockupGrid = !showMockupGrid },
                        modifier = Modifier.testTag("toggle_mockup_grid_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.GridView,
                            contentDescription = "Toggle home-screen grid preview",
                            tint = if (showMockupGrid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onRandomize,
                        modifier = Modifier.testTag("randomize_style_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle style",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onPickPhoto,
                        modifier = Modifier.testTag("pick_wallpaper_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AddPhotoAlternate,
                            contentDescription = "Pick custom photo wallpaper",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onCycleWallpaper,
                        modifier = Modifier.testTag("wallpaper_cycle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Wallpaper,
                            contentDescription = stringResource(R.string.cd_preview_wallpaper),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
        }
    }
}

@Composable
fun ClockWidgetSurface(
    config: ClockWidgetConfig,
    nowMillis: Long,
    modifier: Modifier = Modifier,
    compactPreview: Boolean = false,
    weatherCache: WeatherCache? = null
) {
    val context = LocalContext.current
    val calendar = remember(nowMillis) {
        Calendar.getInstance().apply { timeInMillis = nowMillis }
    }
    val parts = remember(calendar, config.use24Hour, config.showLeadingZero, config.uppercaseDate, config.dateFormat) {
        ClockBitmapRenderer.formatTimeParts(config, calendar)
    }
    val infoLine = remember(
        compactPreview,
        calendar.get(Calendar.MINUTE),
        config.showBattery,
        config.showNextAlarm,
        config.showWeather,
        config.weatherFahrenheit,
        config.showNextEvent,
        config.metaDivider,
        config.autoGreeting,
        config.customGreeting,
        config.uppercaseDate,
        weatherCache
    ) {
        if (compactPreview) "" else SystemInfoProvider.buildInfoLine(context, config, calendar, weatherCache)
    }

    val shape = RoundedCornerShape(config.cornerRadiusDp.coerceIn(0f, 36f).dp)
    val opacity = config.backdropOpacity.coerceIn(0f, 1f)
    val textColor by animateColorAsState(Color(config.textColorArgb), spring(), label = "clockTextColor")
    val accentColor by animateColorAsState(Color(config.accentColorArgb), spring(), label = "clockAccentColor")

    val customBgColor = config.backdropColorArgb?.let { Color(it) }
    val customBgIsLight = customBgColor?.let {
        (0.299f * it.red + 0.587f * it.green + 0.114f * it.blue) > 0.60f
    } ?: false

    val backdropBrush: Brush = when (config.backdrop) {
        BackdropStyle.TRANSPARENT -> Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
        BackdropStyle.GLASS -> {
            val base = customBgColor ?: Color(0xFF151821)
            val c = base.copy(alpha = (opacity * 0.92f).coerceAtLeast(0.14f))
            Brush.linearGradient(listOf(c, c))
        }
        BackdropStyle.SOLID_DARK -> {
            val base = customBgColor ?: Color(0xFF11131A)
            val c = base.copy(alpha = opacity.coerceAtLeast(0.18f))
            Brush.linearGradient(listOf(c, c))
        }
        BackdropStyle.SOLID_LIGHT -> {
            val base = customBgColor ?: Color(0xFFF6F3EC)
            val c = base.copy(alpha = opacity.coerceAtLeast(0.22f))
            Brush.linearGradient(listOf(c, c))
        }
        BackdropStyle.GRADIENT_DUSK -> {
            val a = opacity.coerceAtLeast(0.30f)
            Brush.linearGradient(
                listOf(Color(0xFF2E1E4A).copy(alpha = a), Color(0xFF7D3456).copy(alpha = a), Color(0xFFC86D52).copy(alpha = a))
            )
        }
        BackdropStyle.GRADIENT_AMBER -> {
            val a = opacity.coerceAtLeast(0.30f)
            Brush.linearGradient(
                listOf(Color(0xFF181512).copy(alpha = a), Color(0xFF3E2D13).copy(alpha = a), Color(0xFF6B4C1A).copy(alpha = a))
            )
        }
        BackdropStyle.GRADIENT_AURORA -> {
            val a = opacity.coerceAtLeast(0.30f)
            Brush.linearGradient(
                listOf(Color(0xFF0E1B2B).copy(alpha = a), Color(0xFF163D49).copy(alpha = a), Color(0xFF1C2942).copy(alpha = a))
            )
        }
        BackdropStyle.OUTLINE -> {
            val base = customBgColor ?: Color(0xFF0D0F14)
            val c = base.copy(alpha = opacity * 0.45f)
            Brush.linearGradient(listOf(c, c))
        }
    }

    val strokeDp = config.borderWidthDp.coerceIn(0f, 4f).dp
    val borderStroke: BorderStroke? = if (strokeDp <= 0.dp && config.backdrop != BackdropStyle.OUTLINE) {
        null
    } else when (config.backdrop) {
        BackdropStyle.TRANSPARENT -> null
        BackdropStyle.GLASS -> BorderStroke(
            strokeDp,
            if (customBgIsLight) Color(0xFF14161E).copy(alpha = 0.14f) else Color.White.copy(alpha = 0.22f)
        )
        BackdropStyle.SOLID_DARK -> BorderStroke(
            strokeDp,
            if (customBgIsLight) Color(0xFF14161E).copy(alpha = 0.14f) else Color.White.copy(alpha = 0.10f)
        )
        BackdropStyle.SOLID_LIGHT -> BorderStroke(
            strokeDp,
            if (customBgColor != null && !customBgIsLight) Color.White.copy(alpha = 0.12f) else Color(0xFF14161E).copy(alpha = 0.12f)
        )
        BackdropStyle.GRADIENT_DUSK -> BorderStroke(strokeDp, Color.White.copy(alpha = 0.18f))
        BackdropStyle.GRADIENT_AMBER -> BorderStroke(strokeDp, accentColor.copy(alpha = 0.36f))
        BackdropStyle.GRADIENT_AURORA -> BorderStroke(strokeDp, Color(0xFF7DE2B8).copy(alpha = 0.30f))
        BackdropStyle.OUTLINE -> BorderStroke(strokeDp.coerceAtLeast(1.5.dp), accentColor.copy(alpha = 0.85f))
    }

    val widgetPhotoBitmap = remember(config.backdropPhotoPath, config.backdropBlur) {
        config.backdropPhotoPath?.let { path ->
            BackdropEffectRenderer.loadWidgetPhoto(path, 520, 260, config.backdropBlur)?.asImageBitmap()
        }
    }

    val horizontalAlign = when (config.alignment) {
        AlignmentMode.START -> Alignment.Start
        AlignmentMode.CENTER -> Alignment.CenterHorizontally
        AlignmentMode.END -> Alignment.End
    }
    val textAlign = when (config.alignment) {
        AlignmentMode.START -> TextAlign.Start
        AlignmentMode.CENTER -> TextAlign.Center
        AlignmentMode.END -> TextAlign.End
    }

    val dateLine = remember(parts, config.showDate, config.showWeekday, config.dateFormat, config.metaDivider) {
        buildList {
            if (config.showWeekday) {
                val wk = if (compactPreview || config.dateFormat != DateFormatStyle.WEEKDAY_MONTH_DAY) parts.shortWeekday else parts.weekday
                add(wk)
            }
            if (config.showDate) add(parts.date)
        }.joinToString(config.metaDivider.glyph)
    }

    BoxWithConstraints(
        modifier = modifier
            .clip(shape)
            .then(
                if (widgetPhotoBitmap == null) Modifier.background(backdropBrush, shape)
                else Modifier.background((customBgColor ?: Color(0xFF0A0A0A)).copy(alpha = (opacity * 0.62f).coerceIn(0f, 0.88f)), shape)
            )
            .then(if (borderStroke != null) Modifier.border(borderStroke, shape) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (widgetPhotoBitmap != null) {
            Image(
                bitmap = widgetPhotoBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background((customBgColor ?: Color(0xFF0A0A0A)).copy(alpha = (opacity * 0.62f).coerceIn(0f, 0.88f)))
            )
        }
        if (config.backdrop != BackdropStyle.TRANSPARENT && config.backdropTexture != com.example.model.BackdropTexture.NONE) {
            val isLight = customBgIsLight || (customBgColor == null && config.backdrop == BackdropStyle.SOLID_LIGHT)
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawTextureCompose(config.backdropTexture, isLightBg = isLight && widgetPhotoBitmap == null)
            }
        }
        val font = config.font
        val metaFont = config.metaFont
        val baseSize = (maxHeight.value * 0.40f).coerceIn(20f, 68f)
        val widthFactor = if (config.showSeconds && !compactPreview) 0.72f else if (font.isWide) 0.84f else 1.0f
        val computedSp = (baseSize * font.scaleMultiplier * config.fontScale * widthFactor).coerceIn(18f, 76f).sp
        val tracking = (config.letterSpacing + font.defaultLetterSpacing).em

        val metaStyle = TextStyle(
            fontFamily = metaFont.composeFontFamily,
            color = accentColor,
            fontSize = if (compactPreview) 9.sp else 11.sp,
            letterSpacing = 0.14.em,
            shadow = if (config.shadowEnabled) Shadow(Color.Black.copy(alpha = 0.45f), Offset(0f, 2f), 6f) else null
        )

        val badgeText = config.cornerBadge.trim()
        if (badgeText.isNotEmpty() && !compactPreview) {
            Text(
                text = if (config.uppercaseDate) badgeText.uppercase(Locale.getDefault()) else badgeText,
                style = metaStyle.copy(fontSize = 9.sp, color = accentColor.copy(alpha = 0.90f)),
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }

        val vOff = config.verticalOffsetDp.coerceIn(-18f, 18f).dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = if (compactPreview) 14.dp else 18.dp,
                    end = if (compactPreview) 14.dp else 18.dp,
                    top = ((if (compactPreview) 8.dp else 10.dp) + vOff).coerceAtLeast(2.dp),
                    bottom = ((if (compactPreview) 8.dp else 10.dp) - vOff).coerceAtLeast(2.dp)
                ),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = horizontalAlign
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                when (config.layout) {
                    ClockLayout.STACKED -> {
                        val stackedSp = (baseSize * 0.72f * font.scaleMultiplier * config.fontScale).coerceIn(18f, 52f).sp
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = horizontalAlign,
                            verticalArrangement = Arrangement.Center
                        ) {
                            StyledClockText(
                                text = parts.hour,
                                fontFamily = font.composeFontFamily,
                                fontSize = stackedSp,
                                tracking = tracking,
                                config = config,
                                primaryColor = textColor,
                                accentColor = accentColor,
                                textAlign = textAlign
                            )
                            StyledClockText(
                                text = parts.minute,
                                fontFamily = font.composeFontFamily,
                                fontSize = stackedSp,
                                tracking = tracking,
                                config = config,
                                primaryColor = accentColor,
                                accentColor = textColor,
                                textAlign = textAlign
                            )
                            if (dateLine.isNotEmpty() && !compactPreview) {
                                Spacer(Modifier.height(2.dp))
                                val suffix = if (!config.use24Hour && config.showAmPm) " • ${parts.amPm}" else ""
                                Text(
                                    text = "$dateLine$suffix",
                                    style = metaStyle.copy(color = textColor.copy(alpha = 0.85f)),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    ClockLayout.EDITORIAL -> {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val edSp = (baseSize * 0.84f * font.scaleMultiplier * config.fontScale * (if (font.isWide) 0.82f else 1f)).coerceIn(18f, 58f).sp
                            StyledClockText(
                                text = "${parts.hour}:${parts.minute}",
                                fontFamily = font.composeFontFamily,
                                fontSize = edSp,
                                tracking = tracking,
                                config = config,
                                primaryColor = textColor,
                                accentColor = accentColor,
                                textAlign = TextAlign.Start,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = if (compactPreview) 8.dp else 14.dp)
                                    .width(1.5.dp)
                                    .height(if (compactPreview) 36.dp else 58.dp)
                                    .background(accentColor.copy(alpha = 0.72f))
                            )
                            Column(horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.Center) {
                                Text(text = parts.shortWeekday, style = metaStyle, maxLines = 1)
                                StyledClockText(
                                    text = parts.dayNumber,
                                    fontFamily = font.composeFontFamily,
                                    fontSize = if (compactPreview) 20.sp else 28.sp,
                                    tracking = tracking,
                                    config = config,
                                    primaryColor = textColor,
                                    accentColor = accentColor,
                                    textAlign = TextAlign.Start
                                )
                                Text(
                                    text = if (!config.use24Hour && config.showAmPm && !compactPreview) "${parts.monthShort} · ${parts.amPm}" else parts.monthShort,
                                    style = metaStyle.copy(color = textColor.copy(alpha = 0.78f), fontSize = if (compactPreview) 8.sp else 10.sp),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    ClockLayout.FLIP_CLOCK -> {
                        val flipSp = (baseSize * 0.80f * font.scaleMultiplier * config.fontScale * (if (font.isWide) 0.78f else 0.94f)).coerceIn(18f, 54f).sp
                        FlipClockPreview(parts, config, textColor, accentColor, flipSp, tracking, metaStyle, compactPreview)
                    }

                    ClockLayout.BINARY_DOTS -> {
                        val binSp = (baseSize * 0.66f * font.scaleMultiplier * config.fontScale * (if (font.isWide) 0.78f else 0.92f)).coerceIn(16f, 44f).sp
                        BinaryDotsPreview(parts, config, textColor, accentColor, binSp, tracking, metaStyle, compactPreview)
                    }

                    ClockLayout.ROMAN_DIAL -> {
                        val romSp = (baseSize * 0.62f * font.scaleMultiplier * config.fontScale * (if (font.isWide) 0.74f else 0.90f)).coerceIn(15f, 42f).sp
                        RomanDialPreview(parts, config, textColor, accentColor, romSp, tracking, metaStyle, compactPreview)
                    }

                    ClockLayout.DAY_PROGRESS -> {
                        val daySp = (baseSize * 0.74f * font.scaleMultiplier * config.fontScale * (if (font.isWide) 0.80f else 0.94f)).coerceIn(18f, 50f).sp
                        DayProgressPreview(parts, calendar, config, textColor, accentColor, daySp, tracking, metaStyle, compactPreview)
                    }

                    ClockLayout.ARC_GAUGE -> {
                        val arcSp = (baseSize * 0.46f * font.scaleMultiplier * config.fontScale * (if (font.isWide) 0.76f else 0.92f)).coerceIn(14f, 34f).sp
                        ArcGaugePreview(parts, calendar, config, textColor, accentColor, arcSp, tracking, metaStyle, compactPreview)
                    }

                    ClockLayout.WORLD_CLOCK -> {
                        val remoteParts = remember(calendar, config.secondaryTimezoneId, config.use24Hour, config.showLeadingZero, config.uppercaseDate) {
                            ClockBitmapRenderer.formatTimeParts(config, calendar, config.secondaryTimezoneId)
                        }
                        val dualSp = (baseSize * 0.66f * font.scaleMultiplier * config.fontScale * (if (font.isWide) 0.78f else 0.92f)).coerceIn(16f, 44f).sp
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                Text(if (config.uppercaseDate) "LOCAL" else "Local", style = metaStyle, maxLines = 1)
                                StyledClockText(
                                    text = "${parts.hour}:${parts.minute}",
                                    fontFamily = font.composeFontFamily,
                                    fontSize = dualSp,
                                    tracking = tracking,
                                    config = config,
                                    primaryColor = textColor,
                                    accentColor = accentColor,
                                    textAlign = TextAlign.Center
                                )
                                if (!config.use24Hour && config.showAmPm) {
                                    Text("${parts.shortWeekday} · ${parts.amPm}", style = metaStyle.copy(color = textColor.copy(alpha = 0.78f), fontSize = 9.sp), maxLines = 1)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 8.dp)
                                    .width(1.dp)
                                    .fillMaxHeight(0.68f)
                                    .background(accentColor.copy(alpha = 0.6f))
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                Text(config.secondaryCity.code, style = metaStyle, maxLines = 1)
                                StyledClockText(
                                    text = "${remoteParts.hour}:${remoteParts.minute}",
                                    fontFamily = font.composeFontFamily,
                                    fontSize = dualSp,
                                    tracking = tracking,
                                    config = config,
                                    primaryColor = accentColor,
                                    accentColor = textColor,
                                    textAlign = TextAlign.Center
                                )
                                val offsetTag = WorldCityCatalog.offsetAndPeriodTag(config.secondaryTimezoneId, calendar.timeInMillis)
                                Text(offsetTag, style = metaStyle.copy(color = textColor.copy(alpha = 0.78f), fontSize = 8.sp), maxLines = 1)
                            }
                        }
                    }

                    ClockLayout.WORLD_TRIPLE -> {
                        val p2 = remember(calendar, config.secondaryTimezoneId, config.use24Hour, config.showLeadingZero, config.uppercaseDate) {
                            ClockBitmapRenderer.formatTimeParts(config, calendar, config.secondaryTimezoneId)
                        }
                        val p3 = remember(calendar, config.tertiaryTimezoneId, config.use24Hour, config.showLeadingZero, config.uppercaseDate) {
                            ClockBitmapRenderer.formatTimeParts(config, calendar, config.tertiaryTimezoneId)
                        }
                        val triSp = (baseSize * 0.48f * font.scaleMultiplier * config.fontScale * (if (font.isWide) 0.74f else 0.90f)).coerceIn(13f, 32f).sp
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val items = listOf(
                                Triple("LOCAL", "${parts.hour}:${parts.minute}", if (config.uppercaseDate) "HOME" else "Home"),
                                Triple(config.secondaryCity.code, "${p2.hour}:${p2.minute}", WorldCityCatalog.offsetAndPeriodTag(config.secondaryTimezoneId, calendar.timeInMillis).substringBefore(" ·")),
                                Triple(config.tertiaryCity.code, "${p3.hour}:${p3.minute}", WorldCityCatalog.offsetAndPeriodTag(config.tertiaryTimezoneId, calendar.timeInMillis).substringBefore(" ·"))
                            )
                            items.forEachIndexed { idx, (code, timeStr, sub) ->
                                if (idx > 0) {
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .fillMaxHeight(0.62f)
                                            .background(accentColor.copy(alpha = 0.45f))
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                    Text(code, style = metaStyle.copy(fontSize = if (compactPreview) 7.sp else 9.sp, color = if (idx == 0) accentColor else textColor.copy(alpha = 0.76f)), maxLines = 1)
                                    StyledClockText(
                                        text = timeStr,
                                        fontFamily = font.composeFontFamily,
                                        fontSize = triSp,
                                        tracking = tracking,
                                        config = config,
                                        primaryColor = if (idx == 1) accentColor else textColor,
                                        accentColor = if (idx == 1) textColor else accentColor,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(sub, style = metaStyle.copy(color = textColor.copy(alpha = 0.68f), fontSize = if (compactPreview) 7.sp else 8.sp), maxLines = 1)
                                }
                            }
                        }
                    }

                    ClockLayout.ANALOG_HYBRID -> {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (compactPreview) 10.dp else 16.dp)
                        ) {
                            AnalogClockDial(
                                hourOfDay = parts.hourOfDay,
                                minute = parts.minuteInt,
                                second = parts.secondInt,
                                showSeconds = config.showSeconds && !compactPreview,
                                primaryColor = textColor,
                                accentColor = accentColor,
                                modifier = Modifier
                                    .fillMaxHeight(0.84f)
                                    .aspectRatio(1f)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.Start,
                                verticalArrangement = Arrangement.Center
                            ) {
                                val hybSp = (baseSize * 0.76f * font.scaleMultiplier * config.fontScale * (if (font.isWide) 0.78f else 0.94f)).coerceIn(18f, 52f).sp
                                StyledClockText(
                                    text = "${parts.hour}:${parts.minute}",
                                    fontFamily = font.composeFontFamily,
                                    fontSize = hybSp,
                                    tracking = tracking,
                                    config = config,
                                    primaryColor = textColor,
                                    accentColor = accentColor,
                                    textAlign = TextAlign.Start
                                )
                                if (dateLine.isNotEmpty() && !compactPreview) {
                                    val suffix = if (!config.use24Hour && config.showAmPm) " · ${parts.amPm}" else ""
                                    Text(
                                        text = "$dateLine$suffix",
                                        style = metaStyle,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    ClockLayout.WORD_CLOCK -> {
                        val (hWord, mWord) = remember(calendar.get(Calendar.MINUTE), calendar.get(Calendar.HOUR)) {
                            SystemInfoProvider.formatWordTime(calendar)
                        }
                        val line1 = if (config.uppercaseDate) hWord else hWord.lowercase(Locale.getDefault()).replaceFirstChar { it.titlecase() }
                        val line2 = if (config.uppercaseDate) mWord else mWord.lowercase(Locale.getDefault()).replaceFirstChar { it.titlecase() }
                        val wordSp = (baseSize * 0.62f * font.scaleMultiplier * config.fontScale * (if (font.isWide) 0.78f else 0.96f)).coerceIn(15f, 42f).sp
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = horizontalAlign,
                            verticalArrangement = Arrangement.Center
                        ) {
                            StyledClockText(
                                text = line1,
                                fontFamily = font.composeFontFamily,
                                fontSize = wordSp,
                                tracking = tracking,
                                config = config,
                                primaryColor = textColor,
                                accentColor = accentColor,
                                textAlign = textAlign
                            )
                            StyledClockText(
                                text = line2,
                                fontFamily = font.composeFontFamily,
                                fontSize = wordSp,
                                tracking = tracking,
                                config = config,
                                primaryColor = accentColor,
                                accentColor = textColor,
                                textAlign = textAlign
                            )
                        }
                    }

                    ClockLayout.MINIMAL, ClockLayout.HORIZONTAL -> {
                        val showDate = config.layout == ClockLayout.HORIZONTAL && dateLine.isNotEmpty()
                        val mainTime = if (config.showSeconds && !compactPreview) {
                            "${parts.hour}:${parts.minute}:${parts.second}"
                        } else {
                            "${parts.hour}:${parts.minute}"
                        }
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = horizontalAlign,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = when (config.alignment) {
                                    AlignmentMode.START -> Arrangement.Start
                                    AlignmentMode.CENTER -> Arrangement.Center
                                    AlignmentMode.END -> Arrangement.End
                                }
                            ) {
                                StyledClockText(
                                    text = mainTime,
                                    fontFamily = font.composeFontFamily,
                                    fontSize = computedSp,
                                    tracking = tracking,
                                    config = config,
                                    primaryColor = textColor,
                                    accentColor = accentColor,
                                    textAlign = textAlign
                                )
                                if (!config.use24Hour && config.showAmPm) {
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = parts.amPm,
                                        style = metaStyle.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = if (compactPreview) 10.sp else 13.sp
                                        ),
                                        modifier = Modifier.padding(bottom = if (compactPreview) 3.dp else 7.dp),
                                        maxLines = 1
                                    )
                                }
                            }
                            if (showDate) {
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = dateLine,
                                    style = metaStyle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (infoLine.isNotEmpty() && !compactPreview) {
                Text(
                    text = infoLine,
                    style = metaStyle.copy(
                        color = textColor.copy(alpha = 0.80f),
                        fontSize = 10.sp,
                        letterSpacing = 0.12.em
                    ),
                    textAlign = textAlign,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
internal fun StyledClockText(
    text: String,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    fontSize: androidx.compose.ui.unit.TextUnit,
    tracking: androidx.compose.ui.unit.TextUnit,
    config: ClockWidgetConfig,
    primaryColor: Color,
    accentColor: Color,
    textAlign: TextAlign,
    modifier: Modifier = Modifier
) {
    val skew = config.italicSlant.coerceIn(0f, 0.30f)
    val baseShadow = if (config.shadowEnabled) {
        Shadow(color = Color.Black.copy(alpha = 0.50f), offset = Offset(0f, 5f), blurRadius = 14f)
    } else null

    val baseStyle = when (config.textEffect) {
        TextEffect.SOLID -> TextStyle(
            fontFamily = fontFamily,
            fontSize = fontSize,
            letterSpacing = tracking,
            color = primaryColor,
            shadow = baseShadow,
            textGeometricTransform = if (skew > 0.005f) androidx.compose.ui.text.style.TextGeometricTransform(skewX = -skew) else null,
            fontFeatureSettings = "tnum",
            lineHeight = fontSize * 0.94f
        )
        TextEffect.GRADIENT -> TextStyle(
            fontFamily = fontFamily,
            fontSize = fontSize,
            letterSpacing = tracking,
            brush = Brush.linearGradient(listOf(primaryColor, accentColor)),
            shadow = baseShadow,
            textGeometricTransform = if (skew > 0.005f) androidx.compose.ui.text.style.TextGeometricTransform(skewX = -skew) else null,
            fontFeatureSettings = "tnum",
            lineHeight = fontSize * 0.94f
        )
        TextEffect.NEON -> TextStyle(
            fontFamily = fontFamily,
            fontSize = fontSize,
            letterSpacing = tracking,
            color = primaryColor,
            shadow = Shadow(color = accentColor, offset = Offset.Zero, blurRadius = 26f),
            textGeometricTransform = if (skew > 0.005f) androidx.compose.ui.text.style.TextGeometricTransform(skewX = -skew) else null,
            fontFeatureSettings = "tnum",
            lineHeight = fontSize * 0.94f
        )
        TextEffect.OUTLINE -> TextStyle(
            fontFamily = fontFamily,
            fontSize = fontSize,
            letterSpacing = tracking,
            color = primaryColor.copy(alpha = 0.14f),
            drawStyle = Stroke(width = 3.2f),
            shadow = baseShadow,
            textGeometricTransform = if (skew > 0.005f) androidx.compose.ui.text.style.TextGeometricTransform(skewX = -skew) else null,
            fontFeatureSettings = "tnum",
            lineHeight = fontSize * 0.94f
        )
    }

    Text(
        text = text,
        style = if (config.textEffect == TextEffect.OUTLINE) baseStyle.copy(color = primaryColor) else baseStyle,
        textAlign = textAlign,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
private fun AnalogClockDial(
    hourOfDay: Int,
    minute: Int,
    second: Int,
    showSeconds: Boolean,
    primaryColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        drawCircle(
            color = primaryColor.copy(alpha = 0.78f),
            radius = radius - 2f,
            center = center,
            style = Stroke(width = (radius * 0.06f).coerceAtLeast(2.5f))
        )

        for (i in 0 until 12) {
            val angle = (i * 30.0 - 90.0) * PI / 180.0
            val major = i % 3 == 0
            val outer = radius * 0.88f
            val inner = if (major) radius * 0.70f else radius * 0.79f
            drawLine(
                color = accentColor.copy(alpha = if (major) 0.95f else 0.55f),
                start = Offset(center.x + (cos(angle) * inner).toFloat(), center.y + (sin(angle) * inner).toFloat()),
                end = Offset(center.x + (cos(angle) * outer).toFloat(), center.y + (sin(angle) * outer).toFloat()),
                strokeWidth = if (major) 3.2f else 1.8f,
                cap = StrokeCap.Round
            )
        }

        val hourAngle = (((hourOfDay % 12) + minute / 60f) * 30f - 90f) * PI / 180.0
        drawLine(
            color = primaryColor,
            start = center,
            end = Offset(center.x + (cos(hourAngle) * radius * 0.48f).toFloat(), center.y + (sin(hourAngle) * radius * 0.48f).toFloat()),
            strokeWidth = (radius * 0.09f).coerceAtLeast(3.5f),
            cap = StrokeCap.Round
        )

        val minAngle = ((minute + second / 60f) * 6f - 90f) * PI / 180.0
        drawLine(
            color = accentColor,
            start = center,
            end = Offset(center.x + (cos(minAngle) * radius * 0.70f).toFloat(), center.y + (sin(minAngle) * radius * 0.70f).toFloat()),
            strokeWidth = (radius * 0.06f).coerceAtLeast(2.5f),
            cap = StrokeCap.Round
        )

        if (showSeconds) {
            val secAngle = (second * 6f - 90f) * PI / 180.0
            drawLine(
                color = Color(0xFFFF6B6B),
                start = center,
                end = Offset(center.x + (cos(secAngle) * radius * 0.78f).toFloat(), center.y + (sin(secAngle) * radius * 0.78f).toFloat()),
                strokeWidth = 1.8f,
                cap = StrokeCap.Round
            )
        }

        drawCircle(color = accentColor, radius = (radius * 0.09f).coerceAtLeast(3.5f), center = center)
    }
}
