package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ChalkActive
import com.example.ui.theme.GraphiteCanvas
import com.example.ui.theme.GraphiteTrackInactive
import com.example.ui.theme.NumericReadoutStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChronoSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    thumbColor: Color = MaterialTheme.colorScheme.onBackground,
    thumbRingColor: Color = MaterialTheme.colorScheme.background,
    activeTrackColor: Color = ChalkActive,
    inactiveTrackColor: Color = GraphiteTrackInactive
) {
    // Use theme-aware defaults when caller leaves standard values
    val isDark = MaterialTheme.colorScheme.background == GraphiteCanvas
    val resolvedActive = if (activeTrackColor == ChalkActive && !isDark) {
        MaterialTheme.colorScheme.onBackground
    } else activeTrackColor
    val resolvedInactive = if (inactiveTrackColor == GraphiteTrackInactive && !isDark) {
        MaterialTheme.colorScheme.surfaceContainerHighest
    } else inactiveTrackColor

    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        modifier = modifier.height(30.dp),
        thumb = {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(thumbRingColor)
                    .border(2.dp, thumbRingColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(thumbColor)
                )
            }
        },
        track = { sliderState ->
            val rangeSpan = (sliderState.valueRange.endInclusive - sliderState.valueRange.start).coerceAtLeast(0.0001f)
            val fraction = ((sliderState.value - sliderState.valueRange.start) / rangeSpan).coerceIn(0f, 1f)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
            ) {
                val strokeWidth = 3.5.dp.toPx()
                val cy = size.height / 2f
                val startX = strokeWidth / 2f
                val endX = size.width - strokeWidth / 2f
                val activeX = startX + (endX - startX) * fraction
                drawLine(
                    color = resolvedInactive,
                    start = Offset(startX, cy),
                    end = Offset(endX, cy),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
                if (activeX > startX) {
                    drawLine(
                        color = resolvedActive,
                        start = Offset(startX, cy),
                        end = Offset(activeX, cy),
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    )
}

@Composable
fun LabeledChronoSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valueText,
                style = NumericReadoutStyle,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        ChronoSlider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range
        )
    }
}
