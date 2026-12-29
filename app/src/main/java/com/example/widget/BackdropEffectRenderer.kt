package com.example.widget

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.example.model.BackdropTexture
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object BackdropEffectRenderer {

    /**
     * Loads and center-crops a photo file, optionally applying a fast downsample blur.
     */
    fun loadWidgetPhoto(path: String, targetW: Int, targetH: Int, blurFraction: Float): Bitmap? {
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            val srcW = bounds.outWidth
            val srcH = bounds.outHeight
            if (srcW <= 0 || srcH <= 0) return null

            var sample = 1
            while (srcW / (sample * 2) >= targetW && srcH / (sample * 2) >= targetH) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = BitmapFactory.decodeFile(path, opts) ?: return null

            val cropped = centerCropBitmap(decoded, targetW.coerceAtLeast(100), targetH.coerceAtLeast(60))
            if (cropped !== decoded) decoded.recycle()

            val b = blurFraction.coerceIn(0f, 1f)
            if (b > 0.04f) {
                val factor = (1f - b * 0.86f).coerceIn(0.08f, 0.90f)
                val smallW = (cropped.width * factor).toInt().coerceAtLeast(18)
                val smallH = (cropped.height * factor).toInt().coerceAtLeast(12)
                val down = Bitmap.createScaledBitmap(cropped, smallW, smallH, true)
                val blurred = Bitmap.createScaledBitmap(down, cropped.width, cropped.height, true)
                if (down !== blurred) down.recycle()
                if (blurred !== cropped) cropped.recycle()
                blurred
            } else {
                cropped
            }
        }.getOrNull()
    }

    private fun centerCropBitmap(src: Bitmap, outW: Int, outH: Int): Bitmap {
        val scale = max(outW.toFloat() / src.width, outH.toFloat() / src.height)
        val scaledW = (src.width * scale).toInt().coerceAtLeast(outW)
        val scaledH = (src.height * scale).toInt().coerceAtLeast(outH)
        val scaled = Bitmap.createScaledBitmap(src, scaledW, scaledH, true)
        val x = ((scaledW - outW) / 2).coerceAtLeast(0)
        val y = ((scaledH - outH) / 2).coerceAtLeast(0)
        val result = Bitmap.createBitmap(scaled, x, y, min(outW, scaledW - x), min(outH, scaledH - y))
        if (result !== scaled) scaled.recycle()
        return result
    }

    fun drawTextureAndroid(canvas: Canvas, rect: RectF, radius: Float, texture: BackdropTexture, isLightBg: Boolean) {
        if (texture == BackdropTexture.NONE) return
        val saveCount = canvas.save()
        val clipPath = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
        canvas.clipPath(clipPath)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        when (texture) {
            BackdropTexture.GRAIN -> {
                val rng = Random(42)
                val count = ((rect.width() * rect.height()) / 190f).toInt().coerceIn(180, 1400)
                val dotR = 1.1f
                repeat(count) {
                    val x = rect.left + rng.nextFloat() * rect.width()
                    val y = rect.top + rng.nextFloat() * rect.height()
                    val alpha = rng.nextInt(10, 34)
                    paint.color = if (isLightBg) {
                        (alpha shl 24) or 0x111111
                    } else {
                        (alpha shl 24) or 0xFFFFFF
                    }
                    canvas.drawCircle(x, y, dotR, paint)
                }
            }
            BackdropTexture.DOT_GRID -> {
                val step = 16f
                paint.color = if (isLightBg) 0x2214161E else 0x26FFFFFF
                var y = rect.top + step / 2f
                while (y < rect.bottom) {
                    var x = rect.left + step / 2f
                    while (x < rect.right) {
                        canvas.drawCircle(x, y, 1.4f, paint)
                        x += step
                    }
                    y += step
                }
            }
            BackdropTexture.SCANLINES -> {
                val step = 6f
                paint.strokeWidth = 1.6f
                paint.color = if (isLightBg) 0x1414161E else 0x1C000000
                var y = rect.top
                while (y < rect.bottom) {
                    canvas.drawLine(rect.left, y, rect.right, y, paint)
                    y += step
                }
            }
            BackdropTexture.NONE -> Unit
        }
        canvas.restoreToCount(saveCount)
    }

    fun DrawScope.drawTextureCompose(texture: BackdropTexture, isLightBg: Boolean) {
        if (texture == BackdropTexture.NONE) return
        when (texture) {
            BackdropTexture.GRAIN -> {
                val rng = Random(42)
                val count = ((size.width * size.height) / 360f).toInt().coerceIn(120, 900)
                repeat(count) {
                    val x = rng.nextFloat() * size.width
                    val y = rng.nextFloat() * size.height
                    val alpha = rng.nextInt(12, 34) / 255f
                    drawCircle(
                        color = (if (isLightBg) Color(0xFF111111) else Color.White).copy(alpha = alpha),
                        radius = 1.0f,
                        center = Offset(x, y)
                    )
                }
            }
            BackdropTexture.DOT_GRID -> {
                val step = 14.dp.toPx()
                val c = (if (isLightBg) Color(0xFF14161E) else Color.White).copy(alpha = 0.14f)
                var y = step / 2f
                while (y < size.height) {
                    var x = step / 2f
                    while (x < size.width) {
                        drawCircle(color = c, radius = 1.2.dp.toPx(), center = Offset(x, y))
                        x += step
                    }
                    y += step
                }
            }
            BackdropTexture.SCANLINES -> {
                val step = 4.dp.toPx()
                val c = (if (isLightBg) Color(0xFF14161E) else Color.Black).copy(alpha = 0.14f)
                var y = 0f
                while (y < size.height) {
                    drawLine(color = c, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = 1.2.dp.toPx())
                    y += step
                }
            }
            BackdropTexture.NONE -> Unit
        }
    }

    fun drawCroppedPhotoOnCanvas(canvas: Canvas, rect: RectF, radius: Float, bitmap: Bitmap) {
        val saveCount = canvas.save()
        val clipPath = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
        canvas.clipPath(clipPath)
        val srcRect = Rect(0, 0, bitmap.width, bitmap.height)
        canvas.drawBitmap(bitmap, srcRect, rect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        canvas.restoreToCount(saveCount)
    }
}
