package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ClockWidgetConfig
import com.example.widget.ClockBitmapRenderer
import com.example.widget.SystemInfoProvider
import java.util.Calendar
import kotlin.math.roundToInt

@Composable
fun FlipClockPreview(
    parts: ClockBitmapRenderer.TimeParts,
    config: ClockWidgetConfig,
    primaryColor: Color,
    accentColor: Color,
    fontSize: TextUnit,
    tracking: TextUnit,
    metaStyle: TextStyle,
    compactPreview: Boolean
) {
    val dateStr = buildList {
        if (config.showWeekday) add(parts.shortWeekday)
        if (config.showDate) add(parts.date)
    }.joinToString("  •  ")

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(if (compactPreview) 8.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(parts.hour to false, parts.minute to true).forEach { (digits, isMin) ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(if (compactPreview) 0.92f else 0.88f)
                        .clip(RoundedCornerShape(if (compactPreview) 10.dp else 16.dp))
                        .background(Color(0xD80A0C12))
                        .border(BorderStroke(1.dp, accentColor.copy(alpha = 0.44f)), RoundedCornerShape(if (compactPreview) 10.dp else 16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    StyledClockText(
                        text = digits,
                        fontFamily = config.font.composeFontFamily,
                        fontSize = fontSize,
                        tracking = tracking,
                        config = config,
                        primaryColor = if (isMin) accentColor else primaryColor,
                        accentColor = if (isMin) primaryColor else accentColor,
                        textAlign = TextAlign.Center
                    )
                    // Mechanical split-flap seam line
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (compactPreview) 1.5.dp else 2.5.dp)
                            .background(Color.Black.copy(alpha = 0.86f))
                    )
                    if (!isMin && !config.use24Hour && config.showAmPm && !compactPreview) {
                        Text(
                            text = parts.amPm,
                            style = metaStyle.copy(fontSize = 9.sp, color = accentColor),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
        if (dateStr.isNotEmpty() && !compactPreview) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = dateStr,
                style = metaStyle.copy(color = primaryColor.copy(alpha = 0.82f)),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun BinaryDotsPreview(
    parts: ClockBitmapRenderer.TimeParts,
    config: ClockWidgetConfig,
    primaryColor: Color,
    accentColor: Color,
    fontSize: TextUnit,
    tracking: TextUnit,
    metaStyle: TextStyle,
    compactPreview: Boolean
) {
    val hourVal = if (config.use24Hour) parts.hourOfDay else (parts.hourOfDay % 12).let { if (it == 0) 12 else it }
    val digits = listOf(hourVal / 10, hourVal % 10, parts.minuteInt / 10, parts.minuteInt % 10)

    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compactPreview) 10.dp else 18.dp)
    ) {
        // 4x4 BCD LED matrix
        Column(
            modifier = Modifier
                .fillMaxHeight(0.84f)
                .aspectRatio(1f),
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            for (row in 0..3) {
                val bit = 3 - row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    digits.forEachIndexed { col, digit ->
                        val isOn = (digit and (1 shl bit)) != 0
                        val dotColor = when {
                            !isOn -> primaryColor.copy(alpha = 0.16f)
                            col < 2 -> primaryColor
                            else -> accentColor
                        }
                        Box(
                            modifier = Modifier
                                .size(if (compactPreview) 10.dp else 15.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.Center
        ) {
            StyledClockText(
                text = "${parts.hour}:${parts.minute}",
                fontFamily = config.font.composeFontFamily,
                fontSize = fontSize,
                tracking = tracking,
                config = config,
                primaryColor = primaryColor,
                accentColor = accentColor,
                textAlign = TextAlign.Start
            )
            Text(
                text = if (!config.use24Hour && config.showAmPm) "BINARY · ${parts.amPm}" else "BCD MATRIX",
                style = metaStyle,
                maxLines = 1
            )
        }
    }
}

@Composable
fun RomanDialPreview(
    parts: ClockBitmapRenderer.TimeParts,
    config: ClockWidgetConfig,
    primaryColor: Color,
    accentColor: Color,
    fontSize: TextUnit,
    tracking: TextUnit,
    metaStyle: TextStyle,
    compactPreview: Boolean
) {
    val hour12 = (parts.hourOfDay % 12).let { if (it == 0) 12 else it }
    val hRoman = SystemInfoProvider.toRomanNumeral(hour12)
    val mRoman = if (parts.minuteInt == 0) "XII" else SystemInfoProvider.toRomanNumeral(parts.minuteInt)
    val dateText = buildList {
        add("${parts.hour}:${parts.minute}")
        if (config.showDate) add(parts.date)
    }.joinToString("  •  ")

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        StyledClockText(
            text = "$hRoman · $mRoman",
            fontFamily = config.font.composeFontFamily,
            fontSize = fontSize,
            tracking = tracking,
            config = config,
            primaryColor = primaryColor,
            accentColor = accentColor,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(if (compactPreview) 4.dp else 8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth(0.56f)
        ) {
            Box(modifier = Modifier.weight(1f).height(1.dp).background(accentColor.copy(alpha = 0.7f)))
            Spacer(Modifier.width(8.dp))
            Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(accentColor))
            Spacer(Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f).height(1.dp).background(accentColor.copy(alpha = 0.7f)))
        }
        Spacer(Modifier.height(if (compactPreview) 3.dp else 6.dp))
        Text(
            text = dateText,
            style = metaStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun DayProgressPreview(
    parts: ClockBitmapRenderer.TimeParts,
    calendar: Calendar,
    config: ClockWidgetConfig,
    primaryColor: Color,
    accentColor: Color,
    fontSize: TextUnit,
    tracking: TextUnit,
    metaStyle: TextStyle,
    compactPreview: Boolean
) {
    val progress = SystemInfoProvider.dayProgressPercent(calendar)
    val pct = (progress * 100f).roundToInt()

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            StyledClockText(
                text = "${parts.hour}:${parts.minute}",
                fontFamily = config.font.composeFontFamily,
                fontSize = fontSize,
                tracking = tracking,
                config = config,
                primaryColor = primaryColor,
                accentColor = accentColor,
                textAlign = TextAlign.Start
            )
            Text(
                text = "$pct% OF DAY",
                style = metaStyle,
                modifier = Modifier.padding(bottom = if (compactPreview) 2.dp else 5.dp),
                maxLines = 1
            )
        }
        Spacer(Modifier.height(if (compactPreview) 6.dp else 10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compactPreview) 7.dp else 10.dp)
                .clip(CircleShape)
                .background(primaryColor.copy(alpha = 0.20f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0.03f, 1f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(accentColor)
            )
        }
        if (!compactPreview) {
            Spacer(Modifier.height(5.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = if (config.showDate) "${parts.shortWeekday} · ${parts.date}" else "00:00",
                    style = metaStyle.copy(color = primaryColor.copy(alpha = 0.72f), fontSize = 9.sp)
                )
                Text(
                    text = "24:00",
                    style = metaStyle.copy(color = primaryColor.copy(alpha = 0.72f), fontSize = 9.sp)
                )
            }
        }
    }
}

@Composable
fun ArcGaugePreview(
    parts: ClockBitmapRenderer.TimeParts,
    calendar: Calendar,
    config: ClockWidgetConfig,
    primaryColor: Color,
    accentColor: Color,
    fontSize: TextUnit,
    tracking: TextUnit,
    metaStyle: TextStyle,
    compactPreview: Boolean
) {
    val progress = if (config.showSeconds) {
        SystemInfoProvider.minuteProgressFraction(calendar)
    } else {
        (parts.minuteInt / 60f).coerceIn(0.02f, 1f)
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxHeight(0.94f)
                .aspectRatio(1f)
        ) {
            val strokeW = (size.minDimension * 0.08f).coerceAtLeast(4f)
            val inset = strokeW / 2f
            val arcSize = Size(size.width - strokeW, size.height - strokeW)
            drawArc(
                color = primaryColor.copy(alpha = 0.18f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeW)
            )
            drawArc(
                color = accentColor,
                startAngle = -90f,
                sweepAngle = progress * 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            StyledClockText(
                text = "${parts.hour}:${parts.minute}",
                fontFamily = config.font.composeFontFamily,
                fontSize = fontSize,
                tracking = tracking,
                config = config,
                primaryColor = primaryColor,
                accentColor = accentColor,
                textAlign = TextAlign.Center
            )
            if (!compactPreview) {
                Text(
                    text = if (!config.use24Hour && config.showAmPm) parts.amPm else parts.shortWeekday,
                    style = metaStyle.copy(fontSize = 10.sp),
                    maxLines = 1
                )
            }
        }
    }
}
