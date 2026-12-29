package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.model.AlignmentMode
import com.example.model.BackdropStyle
import com.example.model.BackdropTexture
import com.example.model.ClockLayout
import com.example.model.ClockPreset
import com.example.model.ClockWidgetConfig
import com.example.model.DateFormatStyle
import com.example.model.MetaDivider
import com.example.model.PresetMood
import com.example.model.TextEffect
import com.example.model.WidgetTapAction
import com.example.widget.ClockBitmapRenderer
import org.json.JSONObject
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

object PresetShareUtil {

    private const val PREFIX = "CT1:"

    fun encodePresetCode(name: String, config: ClockWidgetConfig): String {
        val json = JSONObject().apply {
            put("n", name.take(36))
            put("f", config.fontId)
            put("mf", config.metaFontId)
            put("l", config.layout.id)
            put("a", config.alignment.id)
            put("b", config.backdrop.id)
            put("tx", config.backdropTexture.id)
            put("e", config.textEffect.id)
            put("tc", config.textColorArgb)
            put("ac", config.accentColorArgb)
            config.backdropColorArgb?.let { put("bc", it) }
            put("op", config.backdropOpacity.toDouble())
            put("fs", config.fontScale.toDouble())
            put("ls", config.letterSpacing.toDouble())
            put("sl", config.italicSlant.toDouble())
            put("cr", config.cornerRadiusDp.toDouble())
            put("bw", config.borderWidthDp.toDouble())
            put("vo", config.verticalOffsetDp.toDouble())
            put("df", config.dateFormat.id)
            put("dv", config.metaDivider.id)
            put("cb", config.cornerBadge)
            put("h24", config.use24Hour)
            put("sec", config.showSeconds)
            put("ap", config.showAmPm)
            put("sd", config.showDate)
            put("sw", config.showWeekday)
            put("lz", config.showLeadingZero)
            put("uc", config.uppercaseDate)
            put("sh", config.shadowEnabled)
            put("dn", config.autoDayNight)
            put("tz2", config.secondaryTimezoneId)
            put("tz3", config.tertiaryTimezoneId)
            put("ta", config.tapAction.id)
        }.toString()
        val encoded = Base64.encodeToString(json.toByteArray(Charsets.UTF_8), Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        return "$PREFIX$encoded"
    }

    fun decodePresetCode(rawCode: String): ClockPreset? {
        val cleaned = rawCode.trim()
        if (!cleaned.startsWith(PREFIX)) return null
        return runCatching {
            val payload = cleaned.removePrefix(PREFIX)
            val bytes = Base64.decode(payload, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
            val obj = JSONObject(String(bytes, Charsets.UTF_8))
            val name = obj.optString("n", "Shared Clock").ifBlank { "Shared Clock" }.take(36)
            val cfg = ClockWidgetConfig(
                fontId = obj.optString("f", "playfair_display"),
                metaFontId = obj.optString("mf", "plus_jakarta_sans"),
                layout = ClockLayout.entries.firstOrNull { it.id == obj.optString("l") } ?: ClockLayout.HORIZONTAL,
                alignment = AlignmentMode.entries.firstOrNull { it.id == obj.optString("a") } ?: AlignmentMode.CENTER,
                backdrop = BackdropStyle.entries.firstOrNull { it.id == obj.optString("b") } ?: BackdropStyle.GLASS,
                backdropTexture = BackdropTexture.entries.firstOrNull { it.id == obj.optString("tx") } ?: BackdropTexture.NONE,
                textEffect = TextEffect.entries.firstOrNull { it.id == obj.optString("e") } ?: TextEffect.SOLID,
                textColorArgb = obj.optLong("tc", 0xFFF6F3EC),
                accentColorArgb = obj.optLong("ac", 0xFFFF4F17),
                backdropColorArgb = if (obj.has("bc") && !obj.isNull("bc")) obj.optLong("bc") else null,
                backdropOpacity = obj.optDouble("op", 0.5).toFloat().coerceIn(0f, 1f),
                fontScale = obj.optDouble("fs", 1.0).toFloat().coerceIn(0.65f, 1.45f),
                letterSpacing = obj.optDouble("ls", 0.0).toFloat().coerceIn(-0.08f, 0.22f),
                italicSlant = obj.optDouble("sl", 0.0).toFloat().coerceIn(0f, 0.26f),
                cornerRadiusDp = obj.optDouble("cr", 24.0).toFloat().coerceIn(0f, 36f),
                borderWidthDp = obj.optDouble("bw", 1.0).toFloat().coerceIn(0f, 4f),
                verticalOffsetDp = obj.optDouble("vo", 0.0).toFloat().coerceIn(-18f, 18f),
                dateFormat = DateFormatStyle.entries.firstOrNull { it.id == obj.optString("df") } ?: DateFormatStyle.WEEKDAY_MONTH_DAY,
                metaDivider = MetaDivider.entries.firstOrNull { it.id == obj.optString("dv") } ?: MetaDivider.DOT,
                cornerBadge = obj.optString("cb", "").take(18),
                use24Hour = obj.optBoolean("h24", false),
                showSeconds = obj.optBoolean("sec", false),
                showAmPm = obj.optBoolean("ap", true),
                showDate = obj.optBoolean("sd", true),
                showWeekday = obj.optBoolean("sw", true),
                showLeadingZero = obj.optBoolean("lz", true),
                uppercaseDate = obj.optBoolean("uc", true),
                shadowEnabled = obj.optBoolean("sh", true),
                autoDayNight = obj.optBoolean("dn", false),
                secondaryTimezoneId = obj.optString("tz2", "Europe/London"),
                tertiaryTimezoneId = obj.optString("tz3", "Asia/Tokyo"),
                tapAction = WidgetTapAction.entries.firstOrNull { it.id == obj.optString("ta") } ?: WidgetTapAction.OPEN_STUDIO
            )
            ClockPreset(
                id = "import_${UUID.randomUUID()}",
                name = name,
                subtitle = "${cfg.font.displayName} • ${cfg.layout.label}",
                config = cfg,
                mood = PresetMood.MINIMAL,
                isUserSaved = true
            )
        }.getOrNull()
    }

    fun sharePresetCode(context: Context, name: String, config: ClockWidgetConfig) {
        val code = encodePresetCode(name, config)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "ChronoType Clock: $name")
            putExtra(Intent.EXTRA_TEXT, "ChronoType preset — $name\n\n$code")
        }
        context.startActivity(Intent.createChooser(intent, "Share Preset Code"))
    }

    fun sharePresetImageCard(context: Context, name: String, config: ClockWidgetConfig) {
        runCatching {
            val bitmap = ClockBitmapRenderer.render(
                context = context,
                config = config,
                widthPx = 1080,
                heightPx = 520,
                compact = false
            )
            val dir = File(context.cacheDir, "shared_clocks").apply { mkdirs() }
            val file = File(dir, "chronotype_card.png")
            file.outputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            bitmap.recycle()
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "ChronoType — $name\n${encodePresetCode(name, config)}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Clock Card"))
        }
    }

    fun estimateEffectiveBackdropArgb(config: ClockWidgetConfig): Long {
        if (config.backdropColorArgb != null && config.backdrop != BackdropStyle.TRANSPARENT) {
            return config.backdropColorArgb
        }
        return when (config.backdrop) {
            BackdropStyle.SOLID_LIGHT -> 0xFFF6F3EC
            BackdropStyle.GRADIENT_DUSK -> 0xFF5D2A4E
            BackdropStyle.GRADIENT_AMBER -> 0xFF3E2D13
            BackdropStyle.GRADIENT_AURORA -> 0xFF163D49
            BackdropStyle.SOLID_DARK, BackdropStyle.GLASS, BackdropStyle.OUTLINE -> 0xFF11131A
            BackdropStyle.TRANSPARENT -> 0xFF0E0E0E
        }
    }

    /**
     * WCAG relative luminance contrast ratio (1.0 .. 21.0)
     */
    fun contrastRatio(fgArgb: Long, bgArgb: Long): Float {
        val l1 = relativeLuminance(fgArgb)
        val l2 = relativeLuminance(bgArgb)
        val bright = max(l1, l2)
        val dark = min(l1, l2)
        return ((bright + 0.05) / (dark + 0.05)).toFloat()
    }

    private fun relativeLuminance(argb: Long): Double {
        fun channel(v: Int): Double {
            val s = v / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        val r = channel(((argb shr 16) and 0xFF).toInt())
        val g = channel(((argb shr 8) and 0xFF).toInt())
        val b = channel((argb and 0xFF).toInt())
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    fun suggestedContrastTextArgb(bgArgb: Long): Long {
        val whiteRatio = contrastRatio(0xFFF5F4F0, bgArgb)
        val blackRatio = contrastRatio(0xFF121212, bgArgb)
        return if (whiteRatio >= blackRatio) 0xFFF5F4F0 else 0xFF121212
    }
}
