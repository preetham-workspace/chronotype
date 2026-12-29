package com.example.widget

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.text.TextPaint
import com.example.model.ClockWidgetConfig
import java.util.Calendar
import kotlin.math.min
import kotlin.math.roundToInt

object SpecialClockDrawers {

    fun drawFlipClock(
        canvas: Canvas,
        parts: ClockBitmapRenderer.TimeParts,
        config: ClockWidgetConfig,
        timePaint: TextPaint,
        metaPaint: TextPaint,
        left: Float,
        right: Float,
        top: Float,
        bottom: Float,
        width: Float,
        height: Float,
        accentColor: Int,
        textColor: Int
    ) {
        val gap = width * 0.045f
        val cardW = (width - gap) / 2f
        val cardH = height * 0.78f
        val cardTop = top + (height - cardH) * 0.36f
        val cardBottom = cardTop + cardH
        val radius = (min(cardW, cardH) * 0.14f).coerceIn(10f, 34f)

        val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(0xFF0A0C12.toInt(), 210)
        }
        val cardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = withAlpha(accentColor, 110)
        }
        val hingePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(0xFF000000.toInt(), 220)
            strokeWidth = (cardH * 0.025f).coerceAtLeast(3f)
        }

        val leftCard = RectF(left, cardTop, left + cardW, cardBottom)
        val rightCard = RectF(left + cardW + gap, cardTop, right, cardBottom)

        listOf(leftCard to parts.hour, rightCard to parts.minute).forEachIndexed { index, (rect, value) ->
            canvas.drawRoundRect(rect, radius, radius, cardBg)
            canvas.drawRoundRect(rect, radius, radius, cardBorder)

            val fitted = fitText(timePaint, value, rect.width() * 0.80f, rect.height() * 0.72f, rect.height() * 0.68f * config.font.scaleMultiplier * config.fontScale)
            timePaint.textSize = fitted
            timePaint.textAlign = Paint.Align.CENTER
            timePaint.color = if (index == 1) accentColor else textColor
            val fm = timePaint.fontMetrics
            val baseline = rect.centerY() + (-(fm.ascent + fm.descent)) / 2f
            canvas.drawText(value, rect.centerX(), baseline, timePaint)

            // Mechanical split-flap seam across middle
            canvas.drawLine(rect.left + 3f, rect.centerY(), rect.right - 3f, rect.centerY(), hingePaint)
        }

        // AM/PM pill badge on top right corner of hour card
        if (!config.use24Hour && config.showAmPm) {
            metaPaint.textSize = (height * 0.105f).coerceIn(14f, 26f)
            metaPaint.color = accentColor
            metaPaint.textAlign = Paint.Align.LEFT
            canvas.drawText(parts.amPm, leftCard.left + cardW * 0.09f, leftCard.bottom - cardH * 0.09f, metaPaint)
        }

        val dateStr = buildList {
            if (config.showWeekday) add(parts.shortWeekday)
            if (config.showDate) add(parts.date)
        }.joinToString("  •  ")
        if (dateStr.isNotEmpty()) {
            metaPaint.textSize = (height * 0.12f).coerceIn(15f, 30f)
            metaPaint.color = withAlpha(textColor, 210)
            metaPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(dateStr, (left + right) / 2f, (cardBottom + metaPaint.textSize * 1.15f).coerceAtMost(bottom), metaPaint)
        }
    }

    fun drawBinaryDots(
        canvas: Canvas,
        parts: ClockBitmapRenderer.TimeParts,
        config: ClockWidgetConfig,
        timePaint: TextPaint,
        metaPaint: TextPaint,
        left: Float,
        right: Float,
        top: Float,
        bottom: Float,
        width: Float,
        height: Float,
        accentColor: Int,
        textColor: Int
    ) {
        val hourDisplay = if (config.use24Hour) parts.hourOfDay else (parts.hourOfDay % 12).let { if (it == 0) 12 else it }
        val digits = intArrayOf(hourDisplay / 10, hourDisplay % 10, parts.minuteInt / 10, parts.minuteInt % 10)
        val matrixW = width * 0.48f
        val matrixH = height * 0.80f
        val matrixTop = top + (height - matrixH) / 2f

        val cellW = matrixW / 4f
        val cellH = matrixH / 4f
        val dotRadius = (min(cellW, cellH) * 0.34f).coerceAtLeast(6f)

        val onPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        val onHourPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = textColor }
        val offPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(textColor, 46) }

        for (col in 0..3) {
            val digit = digits[col]
            for (row in 0..3) {
                val bit = 3 - row
                val isOn = (digit and (1 shl bit)) != 0
                val cx = left + col * cellW + cellW / 2f
                val cy = matrixTop + row * cellH + cellH / 2f
                val paint = when {
                    !isOn -> offPaint
                    col < 2 -> onHourPaint
                    else -> onPaint
                }
                canvas.drawCircle(cx, cy, dotRadius, paint)
            }
        }

        // Crisp readout to the right
        val readLeft = left + matrixW + width * 0.06f
        val readW = (right - readLeft).coerceAtLeast(80f)
        val text = "${parts.hour}:${parts.minute}"
        val fitted = fitText(timePaint, text, readW, height * 0.56f, height * 0.48f * config.font.scaleMultiplier * config.fontScale)
        timePaint.textSize = fitted
        timePaint.textAlign = Paint.Align.LEFT
        timePaint.color = textColor
        val fm = timePaint.fontMetrics
        val cy = (top + bottom) / 2f
        val baseline = cy + (-(fm.ascent + fm.descent)) * 0.25f
        canvas.drawText(text, readLeft, baseline, timePaint)

        metaPaint.textSize = (height * 0.12f).coerceIn(14f, 28f)
        metaPaint.color = accentColor
        metaPaint.textAlign = Paint.Align.LEFT
        val tag = if (!config.use24Hour && config.showAmPm) "BINARY · ${parts.amPm}" else "BCD MATRIX"
        canvas.drawText(tag, readLeft, (baseline + metaPaint.textSize * 1.45f).coerceAtMost(bottom), metaPaint)
    }

    fun drawRomanDial(
        canvas: Canvas,
        parts: ClockBitmapRenderer.TimeParts,
        config: ClockWidgetConfig,
        timePaint: TextPaint,
        metaPaint: TextPaint,
        left: Float,
        right: Float,
        top: Float,
        bottom: Float,
        width: Float,
        height: Float,
        accentColor: Int,
        textColor: Int
    ) {
        val hour12 = (parts.hourOfDay % 12).let { if (it == 0) 12 else it }
        val hRoman = SystemInfoProvider.toRomanNumeral(hour12)
        val mRoman = if (parts.minuteInt == 0) "XII" else SystemInfoProvider.toRomanNumeral(parts.minuteInt)
        val romanText = "$hRoman · $mRoman"

        val fitted = fitText(timePaint, romanText, width * 0.94f, height * 0.54f, height * 0.50f * config.font.scaleMultiplier * config.fontScale)
        timePaint.textSize = fitted
        timePaint.textAlign = Paint.Align.CENTER
        timePaint.color = textColor
        val fm = timePaint.fontMetrics
        val cx = (left + right) / 2f
        val cy = top + height * 0.44f
        val baseline = cy + (-(fm.ascent + fm.descent)) / 2f
        canvas.drawText(romanText, cx, baseline, timePaint)

        // Delicate gold ornament divider
        val lineY = baseline + height * 0.14f
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(accentColor, 180)
            strokeWidth = 2.5f
        }
        val halfSpan = width * 0.24f
        canvas.drawLine(cx - halfSpan, lineY, cx - 12f, lineY, linePaint)
        canvas.drawLine(cx + 12f, lineY, cx + halfSpan, lineY, linePaint)
        val diamond = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        canvas.drawCircle(cx, lineY, 4.5f, diamond)

        metaPaint.textSize = (height * 0.13f).coerceIn(15f, 30f)
        metaPaint.color = accentColor
        metaPaint.textAlign = Paint.Align.CENTER
        val dateText = buildList {
            add("${parts.hour}:${parts.minute}")
            if (config.showDate) add(parts.date)
        }.joinToString("  •  ")
        canvas.drawText(dateText, cx, (lineY + metaPaint.textSize * 1.35f).coerceAtMost(bottom), metaPaint)
    }

    fun drawDayProgress(
        canvas: Canvas,
        parts: ClockBitmapRenderer.TimeParts,
        calendar: Calendar,
        config: ClockWidgetConfig,
        timePaint: TextPaint,
        metaPaint: TextPaint,
        left: Float,
        right: Float,
        top: Float,
        bottom: Float,
        width: Float,
        height: Float,
        accentColor: Int,
        textColor: Int
    ) {
        val progress = SystemInfoProvider.dayProgressPercent(calendar)
        val pct = (progress * 100f).roundToInt()
        val mainTime = "${parts.hour}:${parts.minute}"

        val fitted = fitText(timePaint, mainTime, width * 0.88f, height * 0.50f, height * 0.48f * config.font.scaleMultiplier * config.fontScale)
        timePaint.textSize = fitted
        timePaint.textAlign = Paint.Align.LEFT
        timePaint.color = textColor
        val fm = timePaint.fontMetrics
        val baseline = top + height * 0.42f + (-(fm.ascent + fm.descent)) * 0.35f
        canvas.drawText(mainTime, left, baseline, timePaint)

        metaPaint.textSize = (height * 0.135f).coerceIn(15f, 30f)
        metaPaint.color = accentColor
        metaPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("$pct% OF DAY", right, baseline, metaPaint)

        // Sleek progress track & pill fill
        val barH = (height * 0.10f).coerceIn(10f, 22f)
        val barTop = (baseline + height * 0.14f).coerceAtMost(bottom - barH - 22f)
        val barRect = RectF(left, barTop, right, barTop + barH)
        val fillRect = RectF(left, barTop, left + (width * progress).coerceAtLeast(barH), barTop + barH)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(textColor, 50) }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        canvas.drawRoundRect(barRect, barH / 2f, barH / 2f, trackPaint)
        canvas.drawRoundRect(fillRect, barH / 2f, barH / 2f, fillPaint)

        metaPaint.textAlign = Paint.Align.LEFT
        metaPaint.color = withAlpha(textColor, 195)
        metaPaint.textSize = (height * 0.105f).coerceIn(13f, 24f)
        val leftLabel = if (config.showDate) "${parts.shortWeekday} · ${parts.date}" else "00:00"
        canvas.drawText(leftLabel, left, (barRect.bottom + metaPaint.textSize * 1.25f).coerceAtMost(bottom), metaPaint)
        metaPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("24:00", right, (barRect.bottom + metaPaint.textSize * 1.25f).coerceAtMost(bottom), metaPaint)
    }

    fun drawArcGauge(
        canvas: Canvas,
        parts: ClockBitmapRenderer.TimeParts,
        calendar: Calendar,
        config: ClockWidgetConfig,
        timePaint: TextPaint,
        metaPaint: TextPaint,
        left: Float,
        right: Float,
        top: Float,
        bottom: Float,
        width: Float,
        height: Float,
        accentColor: Int,
        textColor: Int
    ) {
        val diameter = min(width, height) * 0.90f
        val cx = (left + right) / 2f
        val cy = (top + bottom) / 2f
        val radius = diameter / 2f
        val strokeW = (radius * 0.085f).coerceIn(6f, 16f)
        val arcRect = RectF(cx - radius + strokeW / 2f, cy - radius + strokeW / 2f, cx + radius - strokeW / 2f, cy + radius - strokeW / 2f)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokeW
            color = withAlpha(textColor, 44)
        }
        val progress = if (config.showSeconds) {
            SystemInfoProvider.minuteProgressFraction(calendar)
        } else {
            (parts.minuteInt / 60f).coerceIn(0.02f, 1f)
        }
        val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokeW
            strokeCap = Paint.Cap.ROUND
            color = accentColor
        }
        canvas.drawOval(arcRect, trackPaint)
        canvas.drawArc(arcRect, -90f, progress * 360f, false, arcPaint)

        // Centered time inside ring
        val mainTime = "${parts.hour}:${parts.minute}"
        val fitted = fitText(timePaint, mainTime, diameter * 0.68f, diameter * 0.34f, diameter * 0.30f * config.font.scaleMultiplier * config.fontScale)
        timePaint.textSize = fitted
        timePaint.textAlign = Paint.Align.CENTER
        timePaint.color = textColor
        val fm = timePaint.fontMetrics
        val baseline = cy + (-(fm.ascent + fm.descent)) * 0.32f
        canvas.drawText(mainTime, cx, baseline, timePaint)

        metaPaint.textSize = (diameter * 0.095f).coerceIn(13f, 24f)
        metaPaint.textAlign = Paint.Align.CENTER
        metaPaint.color = accentColor
        val sub = if (!config.use24Hour && config.showAmPm) parts.amPm else parts.shortWeekday
        canvas.drawText(sub, cx, baseline + metaPaint.textSize * 1.35f, metaPaint)
    }

    private fun fitText(paint: TextPaint, text: String, maxW: Float, maxH: Float, initSize: Float): Float {
        var size = initSize.coerceIn(22f, 300f)
        paint.textSize = size
        val measured = paint.measureText(text).coerceAtLeast(1f)
        if (measured > maxW) size *= (maxW / measured) * 0.94f
        paint.textSize = size
        val gh = (-(paint.fontMetrics.ascent + paint.fontMetrics.descent)).coerceAtLeast(1f)
        if (gh > maxH) size *= (maxH / gh) * 0.92f
        return size.coerceIn(18f, 300f)
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        (color and 0x00FFFFFF) or (alpha.coerceIn(0, 255) shl 24)
}
