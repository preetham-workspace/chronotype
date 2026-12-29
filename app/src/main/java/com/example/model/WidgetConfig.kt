package com.example.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R

enum class ClockLayout(val id: String, val label: String) {
    HORIZONTAL("horizontal", "Wide"),
    STACKED("stacked", "Stacked"),
    MINIMAL("minimal", "Pure Time"),
    EDITORIAL("editorial", "Split Date"),
    FLIP_CLOCK("flip_clock", "Flip Board"),
    BINARY_DOTS("binary_dots", "Binary LED"),
    ROMAN_DIAL("roman_dial", "Roman"),
    DAY_PROGRESS("day_progress", "Day Meter"),
    ARC_GAUGE("arc_gauge", "Radial Arc"),
    WORLD_CLOCK("world_clock", "Dual City"),
    WORLD_TRIPLE("world_triple", "3-City"),
    ANALOG_HYBRID("analog_hybrid", "Analog+"),
    WORD_CLOCK("word_clock", "Word Clock")
}

enum class TextEffect(val id: String, val label: String) {
    SOLID("solid", "Solid"),
    GRADIENT("gradient", "Gradient"),
    NEON("neon", "Neon Glow"),
    OUTLINE("outline", "Outline")
}

enum class WidgetTapAction(val id: String, val label: String) {
    OPEN_STUDIO("open_studio", "Open ChronoType"),
    OPEN_CLOCK("open_clock", "System Alarms"),
    OPEN_CALENDAR("open_calendar", "Calendar App"),
    CYCLE_FAVORITE("cycle_favorite", "Next Favorite"),
    REFRESH_ONLY("refresh_only", "Refresh Time")
}

enum class BackdropStyle(val id: String, val label: String) {
    TRANSPARENT("transparent", "Clear"),
    GLASS("glass", "Frosted"),
    SOLID_DARK("solid_dark", "Obsidian"),
    SOLID_LIGHT("solid_light", "Alabaster"),
    GRADIENT_DUSK("gradient_dusk", "Dusk"),
    GRADIENT_AMBER("gradient_amber", "Gold Glow"),
    GRADIENT_AURORA("gradient_aurora", "Aurora"),
    OUTLINE("outline", "Hairline")
}

enum class PreviewWallpaper(
    val id: String,
    val label: String,
    @DrawableRes val drawableRes: Int
) {
    MIDNIGHT("midnight", "Midnight", R.drawable.img_wall_midnight_1798518275998),
    SUNSET("sunset", "Dusk", R.drawable.img_wall_sunset_1798518276272),
    ALABASTER("alabaster", "Alabaster", R.drawable.img_wall_alabaster_1798518299470),
    CUSTOM("custom", "My Photo", R.drawable.img_wall_midnight_1798518275998)
}

enum class AlignmentMode(val id: String, val label: String) {
    START("start", "Left"),
    CENTER("center", "Center"),
    END("end", "Right")
}

data class ClockWidgetConfig(
    val fontId: String = "playfair_display",
    val metaFontId: String = "plus_jakarta_sans",
    val use24Hour: Boolean = false,
    val showSeconds: Boolean = false,
    val showAmPm: Boolean = true,
    val showDate: Boolean = true,
    val showWeekday: Boolean = true,
    val showLeadingZero: Boolean = true,
    val uppercaseDate: Boolean = true,
    val layout: ClockLayout = ClockLayout.HORIZONTAL,
    val alignment: AlignmentMode = AlignmentMode.CENTER,
    val backdrop: BackdropStyle = BackdropStyle.GLASS,
    val textEffect: TextEffect = TextEffect.SOLID,
    val textColorArgb: Long = 0xFFF6F3EC,
    val accentColorArgb: Long = 0xFFF5B841,
    val backdropOpacity: Float = 0.42f,
    val fontScale: Float = 1.0f,
    val letterSpacing: Float = 0f,
    val italicSlant: Float = 0f,
    val shadowEnabled: Boolean = true,
    val cornerRadiusDp: Float = 26f,
    val showBattery: Boolean = false,
    val showNextAlarm: Boolean = false,
    val autoGreeting: Boolean = false,
    val customGreeting: String = "",
    val secondaryTimezoneId: String = "Europe/London",
    val tertiaryTimezoneId: String = "Asia/Tokyo",
    val tapAction: WidgetTapAction = WidgetTapAction.OPEN_STUDIO,
    val backdropColorArgb: Long? = null,
    val dateFormat: DateFormatStyle = DateFormatStyle.WEEKDAY_MONTH_DAY,
    val metaDivider: MetaDivider = MetaDivider.DOT,
    val backdropTexture: BackdropTexture = BackdropTexture.NONE,
    val backdropPhotoPath: String? = null,
    val backdropBlur: Float = 0f,
    val borderWidthDp: Float = 1f,
    val verticalOffsetDp: Float = 0f,
    val cornerBadge: String = "",
    val autoDayNight: Boolean = false,
    val showWeather: Boolean = false,
    val weatherCityId: String = "london",
    val weatherFahrenheit: Boolean = false,
    val showNextEvent: Boolean = false
) {
    val font: ClockFontStyle get() = ClockFontCatalog.getById(fontId)
    val metaFont: ClockFontStyle get() = ClockFontCatalog.getById(metaFontId)
    val secondaryCity: WorldCity get() = WorldCityCatalog.getByTimezone(secondaryTimezoneId)
    val tertiaryCity: WorldCity get() = WorldCityCatalog.getByTimezone(tertiaryTimezoneId)
    val weatherCity: WorldCity get() = WorldCityCatalog.getById(weatherCityId)
    val textColor: Color get() = Color(textColorArgb)
    val accentColor: Color get() = Color(accentColorArgb)

    fun resolveForSystemTheme(isSystemDark: Boolean): ClockWidgetConfig {
        if (!autoDayNight || isSystemDark) return this
        val isDarkText = Color(textColorArgb).let {
            (0.299f * it.red + 0.587f * it.green + 0.114f * it.blue) < 0.45f
        }
        val swappedText = if (isDarkText) textColorArgb else 0xFF14161E
        val swappedBackdrop = when (backdrop) {
            BackdropStyle.SOLID_DARK, BackdropStyle.GLASS -> BackdropStyle.SOLID_LIGHT
            BackdropStyle.GRADIENT_DUSK, BackdropStyle.GRADIENT_AMBER, BackdropStyle.GRADIENT_AURORA -> BackdropStyle.SOLID_LIGHT
            else -> backdrop
        }
        val swappedCustomBg = backdropColorArgb?.let { bg ->
            val c = Color(bg)
            val isDarkBg = (0.299f * c.red + 0.587f * c.green + 0.114f * c.blue) < 0.45f
            if (isDarkBg) 0xFFF5F4EF else bg
        }
        return copy(
            textColorArgb = swappedText,
            backdrop = swappedBackdrop,
            backdropColorArgb = swappedCustomBg,
            shadowEnabled = false
        )
    }
}

data class PresetBackgroundOverride(
    val backdrop: BackdropStyle? = null,
    val backdropOpacity: Float? = null,
    val backdropColorArgb: Long? = null,
    val backdropTexture: BackdropTexture? = null,
    val backdropBlur: Float? = null,
    val backdropPhotoPath: String? = null,
    val wallpaper: PreviewWallpaper? = null,
    val customWallpaperPath: String? = null
) {
    val hasAnyOverride: Boolean
        get() = backdrop != null ||
            backdropOpacity != null ||
            backdropColorArgb != null ||
            backdropTexture != null ||
            backdropBlur != null ||
            !backdropPhotoPath.isNullOrBlank() ||
            wallpaper != null ||
            !customWallpaperPath.isNullOrBlank()
}

data class ClockPreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val config: ClockWidgetConfig,
    val mood: PresetMood = PresetMood.MINIMAL,
    val isUserSaved: Boolean = false
) {
    fun resolveConfig(override: PresetBackgroundOverride?): ClockWidgetConfig {
        if (override == null) return config
        return config.copy(
            backdrop = override.backdrop ?: config.backdrop,
            backdropOpacity = override.backdropOpacity ?: config.backdropOpacity,
            backdropColorArgb = override.backdropColorArgb ?: config.backdropColorArgb,
            backdropTexture = override.backdropTexture ?: config.backdropTexture,
            backdropBlur = override.backdropBlur ?: config.backdropBlur,
            backdropPhotoPath = override.backdropPhotoPath ?: config.backdropPhotoPath
        )
    }
}

object ColorSwatches {
    val textPalette: List<Pair<String, Long>> = listOf(
        "Ivory" to 0xFFF6F3EC,
        "Pure White" to 0xFFFFFFFF,
        "Obsidian" to 0xFF14161E,
        "Amber" to 0xFFF5B841,
        "Coral" to 0xFFFF8C6B,
        "Rose" to 0xFFF4A9C7,
        "Lavender" to 0xFFC5B4FF,
        "Sky" to 0xFF8CD3FF,
        "Mint" to 0xFF7DE2B8,
        "Lime" to 0xFFD4F26E,
        "Sand" to 0xFFE5CFA6,
        "Crimson" to 0xFFFF5C6C
    )

    val accentPalette: List<Pair<String, Long>> = listOf(
        "Amber Gold" to 0xFFF5B841,
        "Terracotta" to 0xFFE07A5F,
        "Emerald" to 0xFF66C7A3,
        "Electric Blue" to 0xFF6BB8FF,
        "Soft Violet" to 0xFFB89EFF,
        "Blush" to 0xFFF29FBE,
        "Warm Ivory" to 0xFFF6F3EC,
        "Charcoal" to 0xFF2B2F3D,
        "Acid Lime" to 0xFFC8F04D,
        "Crimson" to 0xFFFF5C6C
    )

    val backdropPalette: List<Pair<String, Long>> = listOf(
        "Carbon" to 0xFF0E0E0E,
        "Obsidian" to 0xFF171921,
        "Graphite" to 0xFF2B2C30,
        "Deep Navy" to 0xFF101C2E,
        "Forest" to 0xFF122620,
        "Espresso" to 0xFF261C17,
        "Burgundy" to 0xFF33151C,
        "Plum" to 0xFF24182E,
        "Stone" to 0xFFD9D5CC,
        "Alabaster" to 0xFFF5F4EF,
        "Vermilion" to 0xFFC93B10,
        "Cobalt" to 0xFF193C7A
    )
}

object CuratedPresets {
    val builtIn: List<ClockPreset> = listOf(
        ClockPreset(
            id = "preset_airport_flip",
            name = "Airport Flip",
            subtitle = "Share Tech Mono • Flip Board",
            mood = PresetMood.RETRO,
            config = ClockWidgetConfig(
                fontId = "share_tech_mono",
                metaFontId = "jetbrains_mono",
                layout = ClockLayout.FLIP_CLOCK,
                backdrop = BackdropStyle.SOLID_DARK,
                textColorArgb = 0xFFF6F3EC,
                accentColorArgb = 0xFFF5B841,
                backdropOpacity = 0.92f,
                fontScale = 1.04f,
                showBattery = true,
                cornerRadiusDp = 24f
            )
        ),
        ClockPreset(
            id = "preset_binary_matrix",
            name = "Binary Matrix",
            subtitle = "DotGothic16 • LED Dots",
            mood = PresetMood.RETRO,
            config = ClockWidgetConfig(
                fontId = "dotgothic16",
                metaFontId = "space_mono",
                use24Hour = true,
                showAmPm = false,
                layout = ClockLayout.BINARY_DOTS,
                backdrop = BackdropStyle.GRADIENT_AURORA,
                textColorArgb = 0xFF7DE2B8,
                accentColorArgb = 0xFFD4F26E,
                backdropOpacity = 0.80f,
                shadowEnabled = true,
                cornerRadiusDp = 24f
            )
        ),
        ClockPreset(
            id = "preset_vogue_romana",
            name = "Vogue Romana",
            subtitle = "Bodoni Moda • Roman Numerals",
            mood = PresetMood.EDITORIAL,
            config = ClockWidgetConfig(
                fontId = "bodoni_moda",
                metaFontId = "italiana",
                layout = ClockLayout.ROMAN_DIAL,
                backdrop = BackdropStyle.GRADIENT_AMBER,
                textColorArgb = 0xFFF6F3EC,
                accentColorArgb = 0xFFF5B841,
                backdropOpacity = 0.72f,
                cornerRadiusDp = 28f
            )
        ),
        ClockPreset(
            id = "preset_daylight_meter",
            name = "Daylight Meter",
            subtitle = "Chakra Petch • Day Progress",
            mood = PresetMood.DESK,
            config = ClockWidgetConfig(
                fontId = "chakra_petch",
                metaFontId = "share_tech_mono",
                use24Hour = true,
                showAmPm = false,
                layout = ClockLayout.DAY_PROGRESS,
                backdrop = BackdropStyle.GLASS,
                textColorArgb = 0xFFF6F3EC,
                accentColorArgb = 0xFF6BB8FF,
                backdropOpacity = 0.56f,
                cornerRadiusDp = 26f
            )
        ),
        ClockPreset(
            id = "preset_radial_chrono",
            name = "Chrono Arc",
            subtitle = "Bruno Ace • Radial Ring",
            mood = PresetMood.DESK,
            config = ClockWidgetConfig(
                fontId = "bruno_ace_sc",
                metaFontId = "outfit",
                layout = ClockLayout.ARC_GAUGE,
                backdrop = BackdropStyle.SOLID_DARK,
                textColorArgb = 0xFFF6F3EC,
                accentColorArgb = 0xFFFF8C6B,
                backdropOpacity = 0.90f,
                showSeconds = true,
                cornerRadiusDp = 30f
            )
        ),
        ClockPreset(
            id = "preset_blackletter",
            name = "Gothic Cathedral",
            subtitle = "Unifraktur • Gradient Gold",
            mood = PresetMood.EDITORIAL,
            config = ClockWidgetConfig(
                fontId = "unifrakturmaguntia",
                metaFontId = "cinzel",
                layout = ClockLayout.HORIZONTAL,
                textEffect = TextEffect.GRADIENT,
                backdrop = BackdropStyle.SOLID_DARK,
                textColorArgb = 0xFFF6F3EC,
                accentColorArgb = 0xFFF5B841,
                backdropOpacity = 0.85f,
                fontScale = 1.12f,
                cornerRadiusDp = 24f
            )
        ),
        ClockPreset(
            id = "preset_broadway_deco",
            name = "Broadway Marquee",
            subtitle = "Fascinate Inline • Neon",
            mood = PresetMood.RETRO,
            config = ClockWidgetConfig(
                fontId = "fascinate_inline",
                metaFontId = "codystar",
                layout = ClockLayout.HORIZONTAL,
                textEffect = TextEffect.NEON,
                backdrop = BackdropStyle.GRADIENT_DUSK,
                textColorArgb = 0xFFFFE59E,
                accentColorArgb = 0xFFFF6B9E,
                backdropOpacity = 0.82f,
                fontScale = 1.06f,
                cornerRadiusDp = 28f
            )
        ),
        ClockPreset(
            id = "preset_glitch_core",
            name = "Glitch Signal",
            subtitle = "Rubik Glitch • Cyber Outline",
            mood = PresetMood.RETRO,
            config = ClockWidgetConfig(
                fontId = "rubik_glitch",
                metaFontId = "syne_mono",
                use24Hour = true,
                showAmPm = false,
                layout = ClockLayout.HORIZONTAL,
                textEffect = TextEffect.NEON,
                backdrop = BackdropStyle.SOLID_DARK,
                textColorArgb = 0xFF8CD3FF,
                accentColorArgb = 0xFFFF5C6C,
                backdropOpacity = 0.90f,
                showBattery = true,
                cornerRadiusDp = 18f
            )
        ),
        ClockPreset(
            id = "preset_editorial_noir",
            name = "Editorial Noir",
            subtitle = "Playfair Display • Split Date",
            mood = PresetMood.EDITORIAL,
            config = ClockWidgetConfig(
                fontId = "playfair_display",
                metaFontId = "plus_jakarta_sans",
                layout = ClockLayout.EDITORIAL,
                backdrop = BackdropStyle.GLASS,
                textColorArgb = 0xFFF6F3EC,
                accentColorArgb = 0xFFF5B841,
                backdropOpacity = 0.45f,
                fontScale = 1.05f,
                shadowEnabled = true,
                cornerRadiusDp = 28f
            )
        ),
        ClockPreset(
            id = "preset_analog_watchmaker",
            name = "Horology Dial",
            subtitle = "Cinzel • Analog + Digital",
            mood = PresetMood.DESK,
            config = ClockWidgetConfig(
                fontId = "cinzel",
                metaFontId = "outfit",
                layout = ClockLayout.ANALOG_HYBRID,
                backdrop = BackdropStyle.GRADIENT_AMBER,
                textColorArgb = 0xFFF6F3EC,
                accentColorArgb = 0xFFF5B841,
                backdropOpacity = 0.78f,
                showBattery = true,
                cornerRadiusDp = 28f
            )
        ),
        ClockPreset(
            id = "preset_word_poet",
            name = "Word Poet",
            subtitle = "Instrument Serif • Word Clock",
            mood = PresetMood.EDITORIAL,
            config = ClockWidgetConfig(
                fontId = "instrument_serif",
                metaFontId = "plus_jakarta_sans",
                layout = ClockLayout.WORD_CLOCK,
                backdrop = BackdropStyle.GLASS,
                textEffect = TextEffect.GRADIENT,
                textColorArgb = 0xFFF6F3EC,
                accentColorArgb = 0xFFF5B841,
                backdropOpacity = 0.50f,
                italicSlant = 0.12f,
                autoGreeting = true,
                cornerRadiusDp = 28f
            )
        ),
        ClockPreset(
            id = "preset_dual_tokyo",
            name = "Global Nomad",
            subtitle = "Space Grotesk • Local + Tokyo",
            mood = PresetMood.DESK,
            config = ClockWidgetConfig(
                fontId = "space_grotesk",
                metaFontId = "jetbrains_mono",
                layout = ClockLayout.WORLD_CLOCK,
                secondaryTimezoneId = "Asia/Tokyo",
                backdrop = BackdropStyle.SOLID_DARK,
                textColorArgb = 0xFFF6F3EC,
                accentColorArgb = 0xFF8CD3FF,
                backdropOpacity = 0.90f,
                showBattery = true,
                cornerRadiusDp = 26f
            )
        ),
        ClockPreset(
            id = "preset_cyber_hud",
            name = "Cyber HUD",
            subtitle = "Orbitron • Neon Glow",
            mood = PresetMood.DESK,
            config = ClockWidgetConfig(
                fontId = "orbitron",
                metaFontId = "jetbrains_mono",
                use24Hour = true,
                showSeconds = true,
                showAmPm = false,
                layout = ClockLayout.HORIZONTAL,
                textEffect = TextEffect.NEON,
                backdrop = BackdropStyle.GRADIENT_AURORA,
                textColorArgb = 0xFF7DE2B8,
                accentColorArgb = 0xFF8CD3FF,
                backdropOpacity = 0.72f,
                fontScale = 0.96f,
                letterSpacing = 0.05f,
                showBattery = true,
                showNextAlarm = true,
                cornerRadiusDp = 22f
            )
        ),
        ClockPreset(
            id = "preset_poster_stack",
            name = "Poster Stack",
            subtitle = "Bebas Neue • Stacked Outline",
            mood = PresetMood.EDITORIAL,
            config = ClockWidgetConfig(
                fontId = "bebas_neue",
                metaFontId = "outfit",
                layout = ClockLayout.STACKED,
                textEffect = TextEffect.OUTLINE,
                backdrop = BackdropStyle.SOLID_DARK,
                textColorArgb = 0xFFF6F3EC,
                accentColorArgb = 0xFFFF8C6B,
                backdropOpacity = 0.88f,
                fontScale = 1.12f,
                letterSpacing = 0.04f,
                shadowEnabled = false,
                cornerRadiusDp = 26f
            )
        ),
        ClockPreset(
            id = "preset_arcade_pixel",
            name = "8-Bit Arcade",
            subtitle = "Silkscreen • Retro Pixel",
            mood = PresetMood.RETRO,
            config = ClockWidgetConfig(
                fontId = "silkscreen",
                metaFontId = "press_start_2p",
                use24Hour = true,
                showSeconds = false,
                showAmPm = false,
                layout = ClockLayout.HORIZONTAL,
                backdrop = BackdropStyle.OUTLINE,
                textColorArgb = 0xFFD4F26E,
                accentColorArgb = 0xFFD4F26E,
                backdropOpacity = 0.45f,
                fontScale = 1.0f,
                showBattery = true,
                cornerRadiusDp = 18f
            )
        ),
        ClockPreset(
            id = "preset_sunset_script",
            name = "Golden Script",
            subtitle = "Great Vibes • Gradient Clear",
            mood = PresetMood.EDITORIAL,
            config = ClockWidgetConfig(
                fontId = "great_vibes",
                metaFontId = "cormorant_garamond",
                layout = ClockLayout.HORIZONTAL,
                textEffect = TextEffect.GRADIENT,
                backdrop = BackdropStyle.TRANSPARENT,
                textColorArgb = 0xFFF6F3EC,
                accentColorArgb = 0xFFF5B841,
                backdropOpacity = 0f,
                fontScale = 1.15f,
                autoGreeting = true,
                shadowEnabled = true,
                cornerRadiusDp = 28f
            )
        ),
        ClockPreset(
            id = "preset_swiss_paper",
            name = "Swiss Alabaster",
            subtitle = "Space Grotesk • Light Card",
            mood = PresetMood.MINIMAL,
            config = ClockWidgetConfig(
                fontId = "space_grotesk",
                metaFontId = "inter",
                use24Hour = true,
                showAmPm = false,
                layout = ClockLayout.EDITORIAL,
                backdrop = BackdropStyle.SOLID_LIGHT,
                textColorArgb = 0xFF14161E,
                accentColorArgb = 0xFFA56D05,
                backdropOpacity = 0.94f,
                fontScale = 1.0f,
                letterSpacing = -0.02f,
                shadowEnabled = false,
                cornerRadiusDp = 28f
            )
        ),
        ClockPreset(
            id = "preset_neon_monoton",
            name = "Neon Marquee",
            subtitle = "Monoton • Dusk Gradient",
            mood = PresetMood.RETRO,
            config = ClockWidgetConfig(
                fontId = "monoton",
                metaFontId = "syne",
                layout = ClockLayout.MINIMAL,
                textEffect = TextEffect.NEON,
                backdrop = BackdropStyle.GRADIENT_DUSK,
                textColorArgb = 0xFFF4A9C7,
                accentColorArgb = 0xFFF5B841,
                backdropOpacity = 0.80f,
                fontScale = 1.04f,
                letterSpacing = 0.04f,
                shadowEnabled = true,
                cornerRadiusDp = 30f
            )
        ),
        ClockPreset(
            id = "preset_dev_console",
            name = "Dev Console",
            subtitle = "JetBrains Mono • Info Bar",
            mood = PresetMood.DESK,
            config = ClockWidgetConfig(
                fontId = "jetbrains_mono",
                metaFontId = "space_mono",
                use24Hour = true,
                showSeconds = true,
                showAmPm = false,
                layout = ClockLayout.HORIZONTAL,
                backdrop = BackdropStyle.SOLID_DARK,
                textColorArgb = 0xFF8CD3FF,
                accentColorArgb = 0xFFF5B841,
                backdropOpacity = 0.90f,
                fontScale = 0.98f,
                showBattery = true,
                showNextAlarm = true,
                shadowEnabled = false,
                cornerRadiusDp = 16f
            )
        ),
        ClockPreset(
            id = "preset_notebook",
            name = "Notebook Ink",
            subtitle = "Caveat • Casual Warm",
            mood = PresetMood.MINIMAL,
            config = ClockWidgetConfig(
                fontId = "caveat",
                metaFontId = "shadows_into_light",
                layout = ClockLayout.STACKED,
                backdrop = BackdropStyle.TRANSPARENT,
                textColorArgb = 0xFFF6F3EC,
                accentColorArgb = 0xFFE5CFA6,
                backdropOpacity = 0f,
                fontScale = 1.18f,
                italicSlant = 0.08f,
                customGreeting = "Stay Present",
                shadowEnabled = true,
                cornerRadiusDp = 24f
            )
        ),
        ClockPreset(
            id = "preset_triple_hub",
            name = "Global Desk",
            subtitle = "JetBrains Mono • 3-City Strip",
            mood = PresetMood.DESK,
            config = ClockWidgetConfig(
                fontId = "jetbrains_mono",
                metaFontId = "space_mono",
                use24Hour = true,
                showAmPm = false,
                layout = ClockLayout.WORLD_TRIPLE,
                secondaryTimezoneId = "Europe/London",
                tertiaryTimezoneId = "Asia/Tokyo",
                backdrop = BackdropStyle.SOLID_DARK,
                backdropTexture = BackdropTexture.DOT_GRID,
                textColorArgb = 0xFFF5F4F0,
                accentColorArgb = 0xFFFF4F17,
                backdropOpacity = 0.94f,
                cornerRadiusDp = 14f,
                showBattery = true
            )
        )
    )
}
