package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.model.AlignmentMode
import com.example.model.BackdropStyle
import com.example.model.ClockLayout
import com.example.model.ClockWidgetConfig
import com.example.model.DateFormatStyle
import com.example.model.TextEffect
import com.example.model.WeatherCache
import com.example.model.WorldCityCatalog
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

object ClockBitmapRenderer {

    fun formatTimeParts(
        config: ClockWidgetConfig,
        calendar: Calendar = Calendar.getInstance(),
        timeZoneId: String? = null
    ): TimeParts {
        val cal = if (timeZoneId != null) {
            Calendar.getInstance(TimeZone.getTimeZone(timeZoneId)).apply {
                timeInMillis = calendar.timeInMillis
            }
        } else calendar

        val hourRaw = if (config.use24Hour) {
            cal.get(Calendar.HOUR_OF_DAY)
        } else {
            val h = cal.get(Calendar.HOUR)
            if (h == 0) 12 else h
        }
        val hourStr = if (config.showLeadingZero) hourRaw.toString().padStart(2, '0') else hourRaw.toString()
        val minStr = cal.get(Calendar.MINUTE).toString().padStart(2, '0')
        val secStr = cal.get(Calendar.SECOND).toString().padStart(2, '0')
        val amPm = if (cal.get(Calendar.AM_PM) == Calendar.AM) "AM" else "PM"

        val tz = cal.timeZone
        val weekdayRaw = SimpleDateFormat("EEEE", Locale.getDefault()).apply { timeZone = tz }.format(cal.time)
        val shortWeekdayRaw = SimpleDateFormat("EEE", Locale.getDefault()).apply { timeZone = tz }.format(cal.time)
        val dateRaw = when (config.dateFormat) {
            DateFormatStyle.WEEKDAY_MONTH_DAY -> SimpleDateFormat("MMM d", Locale.getDefault()).apply { timeZone = tz }.format(cal.time)
            DateFormatStyle.DAY_MONTH -> SimpleDateFormat("d MMM", Locale.getDefault()).apply { timeZone = tz }.format(cal.time)
            DateFormatStyle.NUMERIC_US -> SimpleDateFormat("MM/dd/yyyy", Locale.getDefault()).apply { timeZone = tz }.format(cal.time)
            DateFormatStyle.ISO -> SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).apply { timeZone = tz }.format(cal.time)
            DateFormatStyle.WEEK_NUM -> "WEEK ${cal.get(Calendar.WEEK_OF_YEAR)}"
            DateFormatStyle.DAY_OF_YEAR -> "DAY ${cal.get(Calendar.DAY_OF_YEAR)}"
        }
        val dayNum = SimpleDateFormat("dd", Locale.getDefault()).apply { timeZone = tz }.format(cal.time)
        val monthShortRaw = SimpleDateFormat("MMM", Locale.getDefault()).apply { timeZone = tz }.format(cal.time)

        val fmtCase: (String) -> String = { s ->
            if (config.uppercaseDate) s.uppercase(Locale.getDefault()) else s
        }

        return TimeParts(
            hour = hourStr,
            minute = minStr,
            second = secStr,
            amPm = amPm,
            weekday = fmtCase(weekdayRaw),
            shortWeekday = fmtCase(shortWeekdayRaw),
            date = fmtCase(dateRaw),
            dayNumber = dayNum,
            monthShort = fmtCase(monthShortRaw),
            hourOfDay = cal.get(Calendar.HOUR_OF_DAY),
            minuteInt = cal.get(Calendar.MINUTE),
            secondInt = cal.get(Calendar.SECOND)
        )
    }

    data class TimeParts(
        val hour: String,
        val minute: String,
        val second: String,
        val amPm: String,
        val weekday: String,
        val shortWeekday: String,
        val date: String,
        val dayNumber: String,
        val monthShort: String,
        val hourOfDay: Int = 9,
        val minuteInt: Int = 41,
        val secondInt: Int = 0
    )

    fun render(
        context: Context,
        config: ClockWidgetConfig,
        widthPx: Int,
        heightPx: Int,
        compact: Boolean = false,
        weatherCache: WeatherCache? = null
    ): Bitmap {
        val safeWidth = widthPx.coerceIn(280, 1400)
        val safeHeight = heightPx.coerceIn(130, 900)
        val bitmap = Bitmap.createBitmap(safeWidth, safeHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val calendar = Calendar.getInstance()
        val parts = formatTimeParts(config, calendar)
        val infoLine = if (!compact) SystemInfoProvider.buildInfoLine(context, config, calendar, weatherCache) else ""

        val clockTypeface = runCatching {
            ResourcesCompat.getFont(context, config.font.fontRes)
        }.getOrNull() ?: Typeface.DEFAULT_BOLD
        val metaTypeface = runCatching {
            ResourcesCompat.getFont(context, config.metaFont.fontRes)
        }.getOrNull() ?: Typeface.DEFAULT

        val rect = RectF(4f, 4f, safeWidth - 4f, safeHeight - 4f)
        val densityScale = min(safeWidth / 340f, safeHeight / 160f)
        val cornerPx = (config.cornerRadiusDp * densityScale * 1.15f).coerceIn(0f, min(rect.width(), rect.height()) / 2f)

        drawBackdrop(canvas, rect, cornerPx, config, densityScale)

        val padX = rect.width() * if (compact) 0.08f else 0.07f
        val padY = rect.height() * if (compact) 0.12f else 0.10f
        val vShiftPx = config.verticalOffsetDp * densityScale * 1.2f
        val innerLeft = rect.left + padX
        val innerRight = rect.right - padX
        val innerTop = (rect.top + padY + vShiftPx).coerceIn(rect.top + 4f, rect.bottom - 52f)
        val innerBottom = (rect.bottom - padY + vShiftPx).coerceIn(innerTop + 48f, rect.bottom - 4f)
        val innerW = (innerRight - innerLeft).coerceAtLeast(100f)
        val innerH = (innerBottom - innerTop).coerceAtLeast(60f)

        val textColor = config.textColorArgb.toInt()
        val accentColor = config.accentColorArgb.toInt()

        val timePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = clockTypeface
            color = textColor
            letterSpacing = config.letterSpacing + config.font.defaultLetterSpacing
            textSkewX = -config.italicSlant.coerceIn(0f, 0.30f)
        }

        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = metaTypeface
            color = accentColor
            letterSpacing = 0.14f
            if (config.shadowEnabled) {
                setShadowLayer(8f * densityScale.coerceAtLeast(0.7f), 0f, 2f, 0x66000000)
            }
        }

        val badgeText = config.cornerBadge.trim()
        if (badgeText.isNotEmpty() && !compact) {
            metaPaint.textSize = (safeHeight * 0.068f).coerceIn(13f, 24f)
            metaPaint.textAlign = Paint.Align.RIGHT
            metaPaint.color = withAlpha(accentColor, 230)
            val label = if (config.uppercaseDate) badgeText.uppercase(Locale.getDefault()) else badgeText
            canvas.drawText(label, rect.right - padX * 0.8f, rect.top + padY * 0.9f + metaPaint.textSize * 0.5f, metaPaint)
            metaPaint.color = accentColor
        }

        val effectiveLayout = if (compact && (config.layout == ClockLayout.EDITORIAL || config.layout == ClockLayout.WORLD_CLOCK || config.layout == ClockLayout.WORLD_TRIPLE || config.layout == ClockLayout.ANALOG_HYBRID)) {
            ClockLayout.HORIZONTAL
        } else {
            config.layout
        }

        val contentBottom = if (infoLine.isNotEmpty() && !compact) innerBottom - innerH * 0.14f else innerBottom
        val contentH = (contentBottom - innerTop).coerceAtLeast(48f)

        when (effectiveLayout) {
            ClockLayout.STACKED -> drawStacked(canvas, parts, config, timePaint, metaPaint, innerLeft, innerRight, innerTop, contentBottom, innerW, contentH, densityScale)
            ClockLayout.EDITORIAL -> drawEditorial(canvas, parts, config, timePaint, metaPaint, innerLeft, innerRight, innerTop, contentBottom, innerW, contentH, accentColor, textColor, densityScale)
            ClockLayout.FLIP_CLOCK -> SpecialClockDrawers.drawFlipClock(canvas, parts, config, timePaint, metaPaint, innerLeft, innerRight, innerTop, contentBottom, innerW, contentH, accentColor, textColor)
            ClockLayout.BINARY_DOTS -> SpecialClockDrawers.drawBinaryDots(canvas, parts, config, timePaint, metaPaint, innerLeft, innerRight, innerTop, contentBottom, innerW, contentH, accentColor, textColor)
            ClockLayout.ROMAN_DIAL -> SpecialClockDrawers.drawRomanDial(canvas, parts, config, timePaint, metaPaint, innerLeft, innerRight, innerTop, contentBottom, innerW, contentH, accentColor, textColor)
            ClockLayout.DAY_PROGRESS -> SpecialClockDrawers.drawDayProgress(canvas, parts, calendar, config, timePaint, metaPaint, innerLeft, innerRight, innerTop, contentBottom, innerW, contentH, accentColor, textColor)
            ClockLayout.ARC_GAUGE -> SpecialClockDrawers.drawArcGauge(canvas, parts, calendar, config, timePaint, metaPaint, innerLeft, innerRight, innerTop, contentBottom, innerW, contentH, accentColor, textColor)
            ClockLayout.WORLD_CLOCK -> drawWorldClock(canvas, parts, calendar, config, timePaint, metaPaint, innerLeft, innerRight, innerTop, contentBottom, innerW, contentH, accentColor, textColor, densityScale)
            ClockLayout.WORLD_TRIPLE -> drawTripleWorldClock(canvas, parts, calendar, config, timePaint, metaPaint, innerLeft, innerRight, innerTop, contentBottom, innerW, contentH, accentColor, textColor, densityScale)
            ClockLayout.ANALOG_HYBRID -> drawAnalogHybrid(canvas, parts, config, timePaint, metaPaint, innerLeft, innerRight, innerTop, contentBottom, innerW, contentH, accentColor, textColor, densityScale)
            ClockLayout.WORD_CLOCK -> drawWordClock(canvas, calendar, config, timePaint, metaPaint, innerLeft, innerRight, innerTop, contentBottom, innerW, contentH, densityScale)
            ClockLayout.MINIMAL -> drawHorizontal(canvas, parts, config, timePaint, metaPaint, innerLeft, innerRight, innerTop, contentBottom, innerW, contentH, showDateRow = false, compact = compact, densityScale = densityScale)
            ClockLayout.HORIZONTAL -> drawHorizontal(canvas, parts, config, timePaint, metaPaint, innerLeft, innerRight, innerTop, contentBottom, innerW, contentH, showDateRow = true, compact = compact, densityScale = densityScale)
        }

        if (infoLine.isNotEmpty() && !compact) {
            metaPaint.textSize = (innerH * 0.095f).coerceIn(15f, 30f)
            metaPaint.color = withAlpha(textColor, 205)
            metaPaint.textAlign = when (config.alignment) {
                AlignmentMode.START -> Paint.Align.LEFT
                AlignmentMode.CENTER -> Paint.Align.CENTER
                AlignmentMode.END -> Paint.Align.RIGHT
            }
            val x = when (config.alignment) {
                AlignmentMode.START -> innerLeft
                AlignmentMode.CENTER -> (innerLeft + innerRight) / 2f
                AlignmentMode.END -> innerRight
            }
            canvas.drawText(infoLine, x, innerBottom - 2f, metaPaint)
        }

        return bitmap
    }

    private fun drawEffectText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        paint: TextPaint,
        config: ClockWidgetConfig,
        densityScale: Float,
        solidOverrideColor: Int? = null
    ) {
        val primaryColor = solidOverrideColor ?: config.textColorArgb.toInt()
        val accentColor = config.accentColorArgb.toInt()
        val prevStyle = paint.style
        val prevStroke = paint.strokeWidth
        val prevShader = paint.shader
        val prevColor = paint.color

        when (config.textEffect) {
            TextEffect.SOLID -> {
                paint.shader = null
                paint.style = Paint.Style.FILL
                paint.color = primaryColor
                if (config.shadowEnabled) {
                    paint.setShadowLayer(16f * densityScale.coerceAtLeast(0.7f), 0f, 5f * densityScale.coerceAtLeast(0.7f), 0x88000000.toInt())
                } else {
                    paint.clearShadowLayer()
                }
                canvas.drawText(text, x, y, paint)
            }
            TextEffect.GRADIENT -> {
                val w = paint.measureText(text).coerceAtLeast(40f)
                val startX = when (paint.textAlign) {
                    Paint.Align.CENTER -> x - w / 2f
                    Paint.Align.RIGHT -> x - w
                    else -> x
                }
                paint.style = Paint.Style.FILL
                paint.shader = LinearGradient(
                    startX, y - paint.textSize * 0.8f,
                    startX + w, y + paint.textSize * 0.2f,
                    intArrayOf(primaryColor, accentColor),
                    null,
                    Shader.TileMode.CLAMP
                )
                if (config.shadowEnabled) {
                    paint.setShadowLayer(14f * densityScale.coerceAtLeast(0.7f), 0f, 4f, 0x77000000)
                } else {
                    paint.clearShadowLayer()
                }
                canvas.drawText(text, x, y, paint)
            }
            TextEffect.NEON -> {
                paint.shader = null
                paint.style = Paint.Style.FILL
                paint.color = accentColor
                paint.setShadowLayer(30f * densityScale.coerceAtLeast(0.8f), 0f, 0f, accentColor)
                canvas.drawText(text, x, y, paint)
                paint.color = primaryColor
                paint.setShadowLayer(14f * densityScale.coerceAtLeast(0.8f), 0f, 0f, primaryColor)
                canvas.drawText(text, x, y, paint)
            }
            TextEffect.OUTLINE -> {
                paint.shader = null
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (paint.textSize * 0.045f).coerceIn(2.2f, 8f)
                paint.color = primaryColor
                if (config.shadowEnabled) {
                    paint.setShadowLayer(10f * densityScale.coerceAtLeast(0.7f), 0f, 3f, 0x77000000)
                } else {
                    paint.clearShadowLayer()
                }
                canvas.drawText(text, x, y, paint)
            }
        }

        paint.style = prevStyle
        paint.strokeWidth = prevStroke
        paint.shader = prevShader
        paint.color = prevColor
        paint.clearShadowLayer()
    }

    private fun drawBackdrop(canvas: Canvas, rect: RectF, radius: Float, config: ClockWidgetConfig, densityScale: Float) {
        val alphaInt = (config.backdropOpacity.coerceIn(0f, 1f) * 255).toInt()
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePx = (config.borderWidthDp.coerceIn(0f, 4f) * densityScale.coerceAtLeast(0.8f) * 1.4f)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokePx
        }
        val customColorInt = config.backdropColorArgb?.toInt()
        val customIsLight = customColorInt?.let { c ->
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            (0.299 * r + 0.587 * g + 0.114 * b) > 153.0
        } ?: (config.backdrop == BackdropStyle.SOLID_LIGHT)

        // Optional cropped + blurred photo baked right inside the widget card
        val photoBmp = config.backdropPhotoPath?.let { path ->
            BackdropEffectRenderer.loadWidgetPhoto(path, rect.width().toInt(), rect.height().toInt(), config.backdropBlur)
        }
        if (photoBmp != null) {
            BackdropEffectRenderer.drawCroppedPhotoOnCanvas(canvas, rect, radius, photoBmp)
            photoBmp.recycle()
            val tintBase = customColorInt ?: 0xFF0A0A0A.toInt()
            fillPaint.color = withAlpha(tintBase, (alphaInt * 0.62f).toInt().coerceIn(0, 220))
            canvas.drawRoundRect(rect, radius, radius, fillPaint)
            BackdropEffectRenderer.drawTextureAndroid(canvas, rect, radius, config.backdropTexture, isLightBg = false)
            if (strokePx > 0.2f) {
                borderPaint.color = if (config.backdrop == BackdropStyle.OUTLINE) withAlpha(config.accentColorArgb.toInt(), 210) else withAlpha(0xFFFFFFFF.toInt(), 42)
                canvas.drawRoundRect(rect, radius, radius, borderPaint)
            }
            return
        }

        when (config.backdrop) {
            BackdropStyle.TRANSPARENT -> Unit
            BackdropStyle.GLASS -> {
                val base = customColorInt ?: 0xFF151821.toInt()
                fillPaint.color = withAlpha(base, (alphaInt * 0.92f).toInt().coerceAtLeast(24))
                canvas.drawRoundRect(rect, radius, radius, fillPaint)
                borderPaint.color = if (customIsLight) withAlpha(0xFF14161E.toInt(), 30) else withAlpha(0xFFFFFFFF.toInt(), 46)
                if (strokePx > 0.2f) canvas.drawRoundRect(rect, radius, radius, borderPaint)
            }
            BackdropStyle.SOLID_DARK -> {
                val base = customColorInt ?: 0xFF11131A.toInt()
                fillPaint.color = withAlpha(base, alphaInt.coerceAtLeast(40))
                canvas.drawRoundRect(rect, radius, radius, fillPaint)
                borderPaint.color = if (customIsLight) withAlpha(0xFF14161E.toInt(), 30) else withAlpha(0xFFFFFFFF.toInt(), 24)
                if (strokePx > 0.2f) canvas.drawRoundRect(rect, radius, radius, borderPaint)
            }
            BackdropStyle.SOLID_LIGHT -> {
                val base = customColorInt ?: 0xFFF6F3EC.toInt()
                fillPaint.color = withAlpha(base, alphaInt.coerceAtLeast(40))
                canvas.drawRoundRect(rect, radius, radius, fillPaint)
                borderPaint.color = if (customColorInt != null && !customIsLight) withAlpha(0xFFFFFFFF.toInt(), 26) else withAlpha(0xFF14161E.toInt(), 26)
                if (strokePx > 0.2f) canvas.drawRoundRect(rect, radius, radius, borderPaint)
            }
            BackdropStyle.GRADIENT_DUSK -> {
                val a = alphaInt.coerceAtLeast(60)
                fillPaint.shader = LinearGradient(
                    rect.left, rect.top, rect.right, rect.bottom,
                    intArrayOf(
                        withAlpha(0xFF2E1E4A.toInt(), a),
                        withAlpha(0xFF7D3456.toInt(), a),
                        withAlpha(0xFFC86D52.toInt(), a)
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawRoundRect(rect, radius, radius, fillPaint)
                borderPaint.color = withAlpha(0xFFFFFFFF.toInt(), 38)
                if (strokePx > 0.2f) canvas.drawRoundRect(rect, radius, radius, borderPaint)
            }
            BackdropStyle.GRADIENT_AMBER -> {
                val a = alphaInt.coerceAtLeast(60)
                fillPaint.shader = LinearGradient(
                    rect.left, rect.top, rect.right, rect.bottom,
                    intArrayOf(
                        withAlpha(0xFF181512.toInt(), a),
                        withAlpha(0xFF3E2D13.toInt(), a),
                        withAlpha(0xFF6B4C1A.toInt(), a)
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawRoundRect(rect, radius, radius, fillPaint)
                borderPaint.color = withAlpha(config.accentColorArgb.toInt(), 90)
                if (strokePx > 0.2f) canvas.drawRoundRect(rect, radius, radius, borderPaint)
            }
            BackdropStyle.GRADIENT_AURORA -> {
                val a = alphaInt.coerceAtLeast(60)
                fillPaint.shader = LinearGradient(
                    rect.left, rect.top, rect.right, rect.bottom,
                    intArrayOf(
                        withAlpha(0xFF0E1B2B.toInt(), a),
                        withAlpha(0xFF163D49.toInt(), a),
                        withAlpha(0xFF1C2942.toInt(), a)
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawRoundRect(rect, radius, radius, fillPaint)
                borderPaint.color = withAlpha(0xFF7DE2B8.toInt(), 70)
                if (strokePx > 0.2f) canvas.drawRoundRect(rect, radius, radius, borderPaint)
            }
            BackdropStyle.OUTLINE -> {
                if (alphaInt > 0) {
                    val base = customColorInt ?: 0xFF0D0F14.toInt()
                    fillPaint.color = withAlpha(base, (alphaInt * 0.45f).toInt())
                    canvas.drawRoundRect(rect, radius, radius, fillPaint)
                }
                borderPaint.color = withAlpha(config.accentColorArgb.toInt(), 210)
                borderPaint.strokeWidth = strokePx.coerceAtLeast(3.0f)
                canvas.drawRoundRect(rect, radius, radius, borderPaint)
            }
        }
        if (config.backdrop != BackdropStyle.TRANSPARENT) {
            BackdropEffectRenderer.drawTextureAndroid(canvas, rect, radius, config.backdropTexture, isLightBg = customIsLight)
        }
    }

    private fun drawHorizontal(
        canvas: Canvas,
        parts: TimeParts,
        config: ClockWidgetConfig,
        timePaint: TextPaint,
        metaPaint: TextPaint,
        left: Float,
        right: Float,
        top: Float,
        bottom: Float,
        width: Float,
        height: Float,
        showDateRow: Boolean,
        compact: Boolean,
        densityScale: Float
    ) {
        val mainTime = if (config.showSeconds && !compact) "${parts.hour}:${parts.minute}:${parts.second}" else "${parts.hour}:${parts.minute}"
        val dateText = buildDateString(parts, config)
        val hasDate = showDateRow && dateText.isNotEmpty() && !compact

        val maxTimeHeight = if (hasDate) height * 0.64f else height * 0.78f
        val targetSize = maxTimeHeight * config.font.scaleMultiplier * config.fontScale
        val amPmSuffix = if (!config.use24Hour && config.showAmPm) parts.amPm else ""
        val measuredSize = fitTextSize(
            paint = timePaint,
            text = mainTime,
            maxWidth = if (amPmSuffix.isNotEmpty()) width * 0.84f else width * 0.96f,
            maxHeight = maxTimeHeight,
            initialSize = targetSize
        )
        timePaint.textSize = measuredSize
        timePaint.textAlign = Paint.Align.LEFT
        metaPaint.textSize = (height * 0.145f).coerceIn(17f, 42f)

        val timeWidth = timePaint.measureText(mainTime)
        val amPmWidth = if (amPmSuffix.isNotEmpty()) metaPaint.measureText(amPmSuffix) + measuredSize * 0.10f else 0f
        val totalLineWidth = timeWidth + amPmWidth

        val startX = when (config.alignment) {
            AlignmentMode.START -> left
            AlignmentMode.CENTER -> left + (width - totalLineWidth) / 2f
            AlignmentMode.END -> right - totalLineWidth
        }

        val fm = timePaint.fontMetrics
        val textVisualH = -(fm.ascent + fm.descent)
        val centerY = top + height * (if (hasDate) 0.43f else 0.50f)
        val baseline = centerY + textVisualH / 2f

        drawEffectText(canvas, mainTime, startX, baseline, timePaint, config, densityScale)

        if (amPmSuffix.isNotEmpty()) {
            metaPaint.textAlign = Paint.Align.LEFT
            metaPaint.color = withAlpha(config.accentColorArgb.toInt(), 235)
            canvas.drawText(amPmSuffix, startX + timeWidth + measuredSize * 0.08f, baseline, metaPaint)
        }

        if (hasDate) {
            metaPaint.textAlign = when (config.alignment) {
                AlignmentMode.START -> Paint.Align.LEFT
                AlignmentMode.CENTER -> Paint.Align.CENTER
                AlignmentMode.END -> Paint.Align.RIGHT
            }
            val dateX = when (config.alignment) {
                AlignmentMode.START -> left
                AlignmentMode.CENTER -> (left + right) / 2f
                AlignmentMode.END -> right
            }
            val dateY = (bottom - height * 0.04f).coerceAtLeast(baseline + metaPaint.textSize * 1.15f)
            canvas.drawText(dateText, dateX, dateY.coerceAtMost(bottom), metaPaint)
        }
    }

    private fun drawStacked(
        canvas: Canvas,
        parts: TimeParts,
        config: ClockWidgetConfig,
        timePaint: TextPaint,
        metaPaint: TextPaint,
        left: Float,
        right: Float,
        top: Float,
        bottom: Float,
        width: Float,
        height: Float,
        densityScale: Float
    ) {
        val dateText = buildDateString(parts, config)
        val lineHeightBudget = if (dateText.isNotEmpty()) height * 0.40f else height * 0.46f
        val initialSize = lineHeightBudget * config.font.scaleMultiplier * config.fontScale
        val fitted = min(
            fitTextSize(timePaint, parts.hour, width * 0.90f, lineHeightBudget, initialSize),
            fitTextSize(timePaint, parts.minute, width * 0.90f, lineHeightBudget, initialSize)
        )
        timePaint.textSize = fitted
        timePaint.textAlign = when (config.alignment) {
            AlignmentMode.START -> Paint.Align.LEFT
            AlignmentMode.CENTER -> Paint.Align.CENTER
            AlignmentMode.END -> Paint.Align.RIGHT
        }
        val x = when (config.alignment) {
            AlignmentMode.START -> left
            AlignmentMode.CENTER -> (left + right) / 2f
            AlignmentMode.END -> right
        }

        val fm = timePaint.fontMetrics
        val glyphH = -(fm.ascent + fm.descent)
        val rowGap = glyphH * 0.16f
        val blockH = glyphH * 2 + rowGap + if (dateText.isNotEmpty()) height * 0.15f else 0f
        val startTop = top + (height - blockH) / 2f
        val hourBaseline = startTop + glyphH
        val minBaseline = hourBaseline + glyphH + rowGap

        drawEffectText(canvas, parts.hour, x, hourBaseline, timePaint, config, densityScale)
        drawEffectText(canvas, parts.minute, x, minBaseline, timePaint, config, densityScale, solidOverrideColor = config.accentColorArgb.toInt())

        if (dateText.isNotEmpty()) {
            metaPaint.textSize = (height * 0.11f).coerceIn(16f, 34f)
            metaPaint.color = config.textColorArgb.toInt()
            metaPaint.textAlign = timePaint.textAlign
            val suffix = if (!config.use24Hour && config.showAmPm) " • ${parts.amPm}" else ""
            canvas.drawText("$dateText$suffix", x, (minBaseline + metaPaint.textSize * 1.45f).coerceAtMost(bottom), metaPaint)
        }
    }

    private fun drawEditorial(
        canvas: Canvas,
        parts: TimeParts,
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
        textColor: Int,
        densityScale: Float
    ) {
        val mainTime = "${parts.hour}:${parts.minute}"
        val leftAreaW = width * 0.65f
        val rightAreaLeft = left + width * 0.72f
        val dividerX = left + width * 0.69f

        val fitted = fitTextSize(
            paint = timePaint,
            text = mainTime,
            maxWidth = leftAreaW,
            maxHeight = height * 0.76f,
            initialSize = height * 0.68f * config.font.scaleMultiplier * config.fontScale
        )
        timePaint.textSize = fitted
        timePaint.textAlign = Paint.Align.LEFT
        val fm = timePaint.fontMetrics
        val centerY = (top + bottom) / 2f
        val baseline = centerY + (-(fm.ascent + fm.descent)) / 2f
        drawEffectText(canvas, mainTime, left, baseline, timePaint, config, densityScale)

        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(accentColor, 180)
            strokeWidth = 3f
        }
        canvas.drawLine(dividerX, top + height * 0.18f, dividerX, bottom - height * 0.18f, divPaint)

        metaPaint.textAlign = Paint.Align.LEFT
        val smallMeta = (height * 0.145f).coerceIn(17f, 36f)
        val bigDay = (height * 0.34f).coerceIn(30f, 82f)

        metaPaint.textSize = smallMeta
        metaPaint.color = accentColor
        canvas.drawText(parts.shortWeekday, rightAreaLeft, centerY - bigDay * 0.42f, metaPaint)

        val dayPaint = TextPaint(timePaint).apply {
            textSize = bigDay * config.font.scaleMultiplier.coerceIn(0.8f, 1.15f)
            textAlign = Paint.Align.LEFT
        }
        drawEffectText(canvas, parts.dayNumber, rightAreaLeft, centerY + bigDay * 0.34f, dayPaint, config, densityScale, solidOverrideColor = textColor)

        metaPaint.textSize = smallMeta * 0.90f
        metaPaint.color = withAlpha(textColor, 200)
        val bottomLabel = if (!config.use24Hour && config.showAmPm) "${parts.monthShort} · ${parts.amPm}" else parts.monthShort
        canvas.drawText(bottomLabel, rightAreaLeft, centerY + bigDay * 0.34f + smallMeta * 1.25f, metaPaint)
    }

    private fun drawWorldClock(
        canvas: Canvas,
        localParts: TimeParts,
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
        textColor: Int,
        densityScale: Float
    ) {
        val city = config.secondaryCity
        val remoteParts = formatTimeParts(config, calendar, city.timezoneId)
        val colW = width * 0.44f
        val dividerX = left + width * 0.50f
        val centerY = (top + bottom) / 2f

        val localTime = "${localParts.hour}:${localParts.minute}"
        val remoteTime = "${remoteParts.hour}:${remoteParts.minute}"
        val fitted = min(
            fitTextSize(timePaint, localTime, colW, height * 0.52f, height * 0.48f * config.font.scaleMultiplier * config.fontScale),
            fitTextSize(timePaint, remoteTime, colW, height * 0.52f, height * 0.48f * config.font.scaleMultiplier * config.fontScale)
        )
        timePaint.textSize = fitted
        timePaint.textAlign = Paint.Align.CENTER
        metaPaint.textSize = (height * 0.135f).coerceIn(16f, 34f)
        metaPaint.textAlign = Paint.Align.CENTER

        val fm = timePaint.fontMetrics
        val baseline = centerY + (-(fm.ascent + fm.descent)) * 0.65f

        val leftCenter = left + width * 0.24f
        val rightCenter = left + width * 0.76f

        metaPaint.color = accentColor
        canvas.drawText(if (config.uppercaseDate) "LOCAL" else "Local", leftCenter, baseline + fm.ascent - 10f, metaPaint)
        drawEffectText(canvas, localTime, leftCenter, baseline, timePaint, config, densityScale, solidOverrideColor = textColor)
        if (!config.use24Hour && config.showAmPm) {
            metaPaint.color = withAlpha(textColor, 185)
            canvas.drawText("${localParts.shortWeekday} · ${localParts.amPm}", leftCenter, (baseline + metaPaint.textSize * 1.25f).coerceAtMost(bottom), metaPaint)
        }

        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(accentColor, 140)
            strokeWidth = 2.5f
        }
        canvas.drawLine(dividerX, top + height * 0.18f, dividerX, bottom - height * 0.18f, divPaint)

        metaPaint.color = accentColor
        canvas.drawText(city.code, rightCenter, baseline + fm.ascent - 10f, metaPaint)
        drawEffectText(canvas, remoteTime, rightCenter, baseline, timePaint, config, densityScale, solidOverrideColor = accentColor)
        metaPaint.color = withAlpha(textColor, 185)
        val offsetTag = WorldCityCatalog.offsetAndPeriodTag(city.timezoneId, calendar.timeInMillis)
        canvas.drawText(offsetTag, rightCenter, (baseline + metaPaint.textSize * 1.25f).coerceAtMost(bottom), metaPaint)
    }

    private fun drawTripleWorldClock(
        canvas: Canvas,
        localParts: TimeParts,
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
        textColor: Int,
        densityScale: Float
    ) {
        val c2 = config.secondaryCity
        val c3 = config.tertiaryCity
        val p2 = formatTimeParts(config, calendar, c2.timezoneId)
        val p3 = formatTimeParts(config, calendar, c3.timezoneId)
        val colW = width / 3f
        val centerY = (top + bottom) / 2f

        val t1 = "${localParts.hour}:${localParts.minute}"
        val t2 = "${p2.hour}:${p2.minute}"
        val t3 = "${p3.hour}:${p3.minute}"
        val fitted = min(
            min(
                fitTextSize(timePaint, t1, colW * 0.88f, height * 0.42f, height * 0.36f * config.font.scaleMultiplier * config.fontScale),
                fitTextSize(timePaint, t2, colW * 0.88f, height * 0.42f, height * 0.36f * config.font.scaleMultiplier * config.fontScale)
            ),
            fitTextSize(timePaint, t3, colW * 0.88f, height * 0.42f, height * 0.36f * config.font.scaleMultiplier * config.fontScale)
        )
        timePaint.textSize = fitted
        timePaint.textAlign = Paint.Align.CENTER
        metaPaint.textSize = (height * 0.115f).coerceIn(13f, 26f)
        metaPaint.textAlign = Paint.Align.CENTER

        val fm = timePaint.fontMetrics
        val baseline = centerY + (-(fm.ascent + fm.descent)) * 0.55f
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(accentColor, 110)
            strokeWidth = 2f
        }
        canvas.drawLine(left + colW, top + height * 0.20f, left + colW, bottom - height * 0.20f, divPaint)
        canvas.drawLine(left + colW * 2f, top + height * 0.20f, left + colW * 2f, bottom - height * 0.20f, divPaint)

        val entries = listOf(
            Triple("LOCAL", t1, if (config.uppercaseDate) "HOME" else "Home"),
            Triple(c2.code, t2, WorldCityCatalog.offsetAndPeriodTag(c2.timezoneId, calendar.timeInMillis).substringBefore(" ·")),
            Triple(c3.code, t3, WorldCityCatalog.offsetAndPeriodTag(c3.timezoneId, calendar.timeInMillis).substringBefore(" ·"))
        )
        entries.forEachIndexed { idx, (code, timeStr, sub) ->
            val cx = left + colW * idx + colW / 2f
            metaPaint.color = if (idx == 0) accentColor else withAlpha(textColor, 190)
            canvas.drawText(code, cx, baseline + fm.ascent - 8f, metaPaint)
            drawEffectText(
                canvas, timeStr, cx, baseline, timePaint, config, densityScale,
                solidOverrideColor = if (idx == 1) accentColor else textColor
            )
            metaPaint.color = withAlpha(textColor, 165)
            canvas.drawText(sub, cx, (baseline + metaPaint.textSize * 1.3f).coerceAtMost(bottom), metaPaint)
        }
    }

    private fun drawAnalogHybrid(
        canvas: Canvas,
        parts: TimeParts,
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
        textColor: Int,
        densityScale: Float
    ) {
        val dialRadius = (min(height * 0.44f, width * 0.19f)).coerceAtLeast(28f)
        val cx = left + dialRadius + width * 0.02f
        val cy = (top + bottom) / 2f

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (dialRadius * 0.06f).coerceAtLeast(2.5f)
            color = withAlpha(textColor, 190)
        }
        canvas.drawCircle(cx, cy, dialRadius, ringPaint)

        // 12 precision tick marks
        val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeCap = Paint.Cap.ROUND
            color = withAlpha(accentColor, 220)
        }
        for (i in 0 until 12) {
            val angle = (i * 30.0 - 90.0) * PI / 180.0
            val major = i % 3 == 0
            tickPaint.strokeWidth = if (major) 3.5f else 1.8f
            val outer = dialRadius * 0.88f
            val inner = if (major) dialRadius * 0.72f else dialRadius * 0.79f
            canvas.drawLine(
                cx + (cos(angle) * inner).toFloat(),
                cy + (sin(angle) * inner).toFloat(),
                cx + (cos(angle) * outer).toFloat(),
                cy + (sin(angle) * outer).toFloat(),
                tickPaint
            )
        }

        // Hour hand
        val hourAngle = (((parts.hourOfDay % 12) + parts.minuteInt / 60f) * 30f - 90f) * PI / 180.0
        val hourPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            strokeWidth = (dialRadius * 0.09f).coerceAtLeast(4f)
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(cx, cy, cx + (cos(hourAngle) * dialRadius * 0.50f).toFloat(), cy + (sin(hourAngle) * dialRadius * 0.50f).toFloat(), hourPaint)

        // Minute hand
        val minAngle = ((parts.minuteInt + parts.secondInt / 60f) * 6f - 90f) * PI / 180.0
        val minPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            strokeWidth = (dialRadius * 0.06f).coerceAtLeast(3f)
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(cx, cy, cx + (cos(minAngle) * dialRadius * 0.70f).toFloat(), cy + (sin(minAngle) * dialRadius * 0.70f).toFloat(), minPaint)

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        canvas.drawCircle(cx, cy, (dialRadius * 0.09f).coerceAtLeast(4f), dotPaint)

        // Digital clock beside dial
        val textLeft = cx + dialRadius + width * 0.06f
        val textW = (right - textLeft).coerceAtLeast(80f)
        val mainTime = "${parts.hour}:${parts.minute}"
        val fitted = fitTextSize(
            paint = timePaint,
            text = mainTime,
            maxWidth = textW,
            maxHeight = height * 0.62f,
            initialSize = height * 0.56f * config.font.scaleMultiplier * config.fontScale
        )
        timePaint.textSize = fitted
        timePaint.textAlign = Paint.Align.LEFT
        val fm = timePaint.fontMetrics
        val baseline = cy + (-(fm.ascent + fm.descent)) * 0.30f
        drawEffectText(canvas, mainTime, textLeft, baseline, timePaint, config, densityScale)

        val dateText = buildDateString(parts, config)
        if (dateText.isNotEmpty()) {
            metaPaint.textSize = (height * 0.135f).coerceIn(16f, 36f)
            metaPaint.textAlign = Paint.Align.LEFT
            metaPaint.color = accentColor
            val suffix = if (!config.use24Hour && config.showAmPm) " · ${parts.amPm}" else ""
            canvas.drawText("$dateText$suffix", textLeft, (baseline + metaPaint.textSize * 1.45f).coerceAtMost(bottom), metaPaint)
        }
    }

    private fun drawWordClock(
        canvas: Canvas,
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
        densityScale: Float
    ) {
        val (hourWord, minWord) = SystemInfoProvider.formatWordTime(calendar)
        val line1 = if (config.uppercaseDate) hourWord else hourWord.lowercase(Locale.getDefault()).replaceFirstChar { it.titlecase() }
        val line2 = if (config.uppercaseDate) minWord else minWord.lowercase(Locale.getDefault()).replaceFirstChar { it.titlecase() }

        val maxLineH = height * 0.38f
        val fitted = min(
            fitTextSize(timePaint, line1, width * 0.94f, maxLineH, maxLineH * config.font.scaleMultiplier * config.fontScale),
            fitTextSize(timePaint, line2, width * 0.94f, maxLineH, maxLineH * config.font.scaleMultiplier * config.fontScale)
        )
        timePaint.textSize = fitted
        timePaint.textAlign = when (config.alignment) {
            AlignmentMode.START -> Paint.Align.LEFT
            AlignmentMode.CENTER -> Paint.Align.CENTER
            AlignmentMode.END -> Paint.Align.RIGHT
        }
        val x = when (config.alignment) {
            AlignmentMode.START -> left
            AlignmentMode.CENTER -> (left + right) / 2f
            AlignmentMode.END -> right
        }

        val fm = timePaint.fontMetrics
        val glyphH = -(fm.ascent + fm.descent)
        val gap = glyphH * 0.24f
        val blockH = glyphH * 2 + gap
        val startTop = top + (height - blockH) / 2f
        val y1 = startTop + glyphH
        val y2 = y1 + glyphH + gap

        drawEffectText(canvas, line1, x, y1, timePaint, config, densityScale)
        drawEffectText(canvas, line2, x, y2, timePaint, config, densityScale, solidOverrideColor = config.accentColorArgb.toInt())
        metaPaint.textAlign = timePaint.textAlign
    }

    private fun buildDateString(parts: TimeParts, config: ClockWidgetConfig): String {
        return when (config.dateFormat) {
            DateFormatStyle.WEEKDAY_MONTH_DAY -> buildList {
                if (config.showWeekday) add(parts.weekday)
                if (config.showDate) add(parts.date)
            }.joinToString(config.metaDivider.glyph)
            DateFormatStyle.DAY_MONTH,
            DateFormatStyle.NUMERIC_US,
            DateFormatStyle.ISO,
            DateFormatStyle.WEEK_NUM,
            DateFormatStyle.DAY_OF_YEAR -> buildList {
                if (config.showWeekday) add(parts.shortWeekday)
                if (config.showDate) add(parts.date)
            }.joinToString(config.metaDivider.glyph)
        }
    }

    private fun fitTextSize(
        paint: TextPaint,
        text: String,
        maxWidth: Float,
        maxHeight: Float,
        initialSize: Float
    ): Float {
        var size = initialSize.coerceIn(24f, 360f)
        paint.textSize = size
        val measured = paint.measureText(text).coerceAtLeast(1f)
        if (measured > maxWidth) {
            size *= (maxWidth / measured) * 0.95f
        }
        paint.textSize = size
        val glyphH = (-(paint.fontMetrics.ascent + paint.fontMetrics.descent)).coerceAtLeast(1f)
        if (glyphH > maxHeight) {
            size *= (maxHeight / glyphH) * 0.94f
        }
        return size.coerceIn(20f, 360f)
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        (color and 0x00FFFFFF) or (alpha.coerceIn(0, 255) shl 24)
}
