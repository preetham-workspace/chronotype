package com.example.model

import androidx.annotation.FontRes
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.R

enum class FontCategory(val label: String) {
    ALL("All"),
    MODERN("Modern"),
    SERIF("Editorial"),
    DISPLAY("Display"),
    AVANT("Avant-Garde"),
    RETRO("Digital & Retro"),
    SCRIPT("Script")
}

data class ClockFontStyle(
    val id: String,
    val displayName: String,
    val descriptor: String,
    val category: FontCategory,
    @FontRes val fontRes: Int,
    /** Adjusts perceived cap-height & width so all 60 fonts look balanced on widgets. */
    val scaleMultiplier: Float = 1.0f,
    /** Default tracking in em-like units for clean digit spacing. */
    val defaultLetterSpacing: Float = 0f,
    val isWide: Boolean = false
) {
    val composeFontFamily: FontFamily by lazy {
        FontFamily(Font(fontRes, FontWeight.Normal))
    }
}

object ClockFontCatalog {
    val allFonts: List<ClockFontStyle> = listOf(
        // MODERN & CLEAN (8)
        ClockFontStyle("outfit", "Outfit", "Geometric Sans", FontCategory.MODERN, R.font.outfit, 1.02f, -0.02f),
        ClockFontStyle("space_grotesk", "Space Grotesk", "Tech Neo-Grotesque", FontCategory.MODERN, R.font.space_grotesk, 0.96f, -0.03f),
        ClockFontStyle("syne", "Syne", "Artistic Wide Sans", FontCategory.MODERN, R.font.syne, 0.88f, -0.02f, isWide = true),
        ClockFontStyle("plus_jakarta_sans", "Plus Jakarta", "Balanced Modern", FontCategory.MODERN, R.font.plus_jakarta_sans, 0.96f, -0.01f),
        ClockFontStyle("inter", "Inter", "Precision Swiss", FontCategory.MODERN, R.font.inter, 0.95f, -0.02f),
        ClockFontStyle("poppins", "Poppins", "Soft Circular", FontCategory.MODERN, R.font.poppins, 0.94f, -0.01f),
        ClockFontStyle("archivo_black", "Archivo Black", "Heavy Brutalist", FontCategory.MODERN, R.font.archivo_black, 0.88f, -0.02f, isWide = true),
        ClockFontStyle("chakra_petch", "Chakra Petch", "Mecha Angular", FontCategory.MODERN, R.font.chakra_petch, 0.94f, 0.02f),

        // EDITORIAL & LUXURY SERIF (11)
        ClockFontStyle("playfair_display", "Playfair Display", "Luxury Editorial", FontCategory.SERIF, R.font.playfair_display, 1.02f, 0.0f),
        ClockFontStyle("bodoni_moda", "Bodoni Moda", "Vogue High-Contrast", FontCategory.SERIF, R.font.bodoni_moda, 0.98f, 0.0f),
        ClockFontStyle("italiana", "Italiana", "Tall Runway Serif", FontCategory.SERIF, R.font.italiana, 1.12f, 0.03f),
        ClockFontStyle("prata", "Prata", "Watchmaker Didone", FontCategory.SERIF, R.font.prata, 0.96f, 0.01f),
        ClockFontStyle("yeseva_one", "Yeseva One", "Sculptural Bold Serif", FontCategory.SERIF, R.font.yeseva_one, 0.94f, 0.0f),
        ClockFontStyle("cinzel", "Cinzel", "Roman Inscription", FontCategory.SERIF, R.font.cinzel, 0.92f, 0.06f),
        ClockFontStyle("fraunces", "Fraunces", "Warm Optical Serif", FontCategory.SERIF, R.font.fraunces, 0.98f, -0.01f),
        ClockFontStyle("cormorant_garamond", "Cormorant", "Classic Fine Print", FontCategory.SERIF, R.font.cormorant_garamond, 1.16f, 0.01f),
        ClockFontStyle("libre_baskerville", "Baskerville", "Timeless Book Print", FontCategory.SERIF, R.font.libre_baskerville, 0.92f, 0.0f),
        ClockFontStyle("abril_fatface", "Abril Fatface", "Bold Magazine", FontCategory.SERIF, R.font.abril_fatface, 0.98f, 0.0f),
        ClockFontStyle("dm_serif_display", "DM Serif", "High-Contrast Chic", FontCategory.SERIF, R.font.dm_serif_display, 1.02f, 0.0f),
        ClockFontStyle("instrument_serif", "Instrument Serif", "Tall Fashion Serif", FontCategory.SERIF, R.font.instrument_serif, 1.16f, 0.01f),

        // DISPLAY & BOLD (10)
        ClockFontStyle("bebas_neue", "Bebas Neue", "Condensed Poster", FontCategory.DISPLAY, R.font.bebas_neue, 1.24f, 0.05f),
        ClockFontStyle("oswald", "Oswald", "Tall Athletic", FontCategory.DISPLAY, R.font.oswald, 1.10f, 0.02f),
        ClockFontStyle("righteous", "Righteous", "Retro Futurist", FontCategory.DISPLAY, R.font.righteous, 0.94f, 0.02f),
        ClockFontStyle("bungee", "Bungee", "Urban Block Sign", FontCategory.DISPLAY, R.font.bungee, 0.78f, 0.01f, isWide = true),
        ClockFontStyle("anton", "Anton", "Impact Headline", FontCategory.DISPLAY, R.font.anton, 1.08f, 0.01f),
        ClockFontStyle("unbounded", "Unbounded", "Expanded Sci-Fi", FontCategory.DISPLAY, R.font.unbounded, 0.76f, -0.01f, isWide = true),
        ClockFontStyle("black_ops_one", "Black Ops One", "Military Stencil", FontCategory.DISPLAY, R.font.black_ops_one, 0.90f, 0.03f),
        ClockFontStyle("titan_one", "Titan One", "Inflatable Retro", FontCategory.DISPLAY, R.font.titan_one, 0.92f, 0.0f, isWide = true),
        ClockFontStyle("shrikhand", "Shrikhand", "70s Groovy Italic", FontCategory.DISPLAY, R.font.shrikhand, 0.94f, 0.0f),
        ClockFontStyle("luckiest_guy", "Luckiest Guy", "Bold Comic Poster", FontCategory.DISPLAY, R.font.luckiest_guy, 0.96f, 0.01f),

        // AVANT-GARDE, GOTHIC & STATEMENT (10)
        ClockFontStyle("unifrakturmaguntia", "Unifraktur", "Medieval Blackletter", FontCategory.AVANT, R.font.unifrakturmaguntia, 1.06f, 0.01f),
        ClockFontStyle("rubik_glitch", "Rubik Glitch", "Distressed Cyber", FontCategory.AVANT, R.font.rubik_glitch, 0.88f, 0.0f, isWide = true),
        ClockFontStyle("bungee_shade", "Bungee Shade", "3D Drop Extrusion", FontCategory.AVANT, R.font.bungee_shade, 0.74f, 0.0f, isWide = true),
        ClockFontStyle("fascinate_inline", "Fascinate", "Art Deco Broadway", FontCategory.AVANT, R.font.fascinate_inline, 0.96f, 0.02f),
        ClockFontStyle("codystar", "Codystar", "Marquee Bulb Dots", FontCategory.AVANT, R.font.codystar, 0.88f, 0.05f, isWide = true),
        ClockFontStyle("monoton", "Monoton", "Neon Inline Tube", FontCategory.AVANT, R.font.monoton, 0.84f, 0.04f, isWide = true),
        ClockFontStyle("syncopate", "Syncopate", "Ultra-Wide Luxury", FontCategory.AVANT, R.font.syncopate, 0.74f, 0.04f, isWide = true),
        ClockFontStyle("bruno_ace_sc", "Bruno Ace", "Racing Cockpit HUD", FontCategory.AVANT, R.font.bruno_ace_sc, 0.78f, 0.03f, isWide = true),
        ClockFontStyle("wallpoet", "Wallpoet", "Heavy Industrial", FontCategory.AVANT, R.font.wallpoet, 0.86f, 0.03f, isWide = true),
        ClockFontStyle("tourney", "Tourney", "Outline Scoreboard", FontCategory.AVANT, R.font.tourney, 0.94f, 0.03f),

        // DIGITAL, RETRO & MONO (10)
        ClockFontStyle("jetbrains_mono", "JetBrains Mono", "Developer Terminal", FontCategory.RETRO, R.font.jetbrains_mono, 0.88f, -0.02f),
        ClockFontStyle("orbitron", "Orbitron", "Cyberpunk HUD", FontCategory.RETRO, R.font.orbitron, 0.80f, 0.04f, isWide = true),
        ClockFontStyle("audiowide", "Audiowide", "Vaporwave Tech", FontCategory.RETRO, R.font.audiowide, 0.86f, 0.03f, isWide = true),
        ClockFontStyle("press_start_2p", "Press Start 2P", "8-Bit Arcade", FontCategory.RETRO, R.font.press_start_2p, 0.56f, 0.0f, isWide = true),
        ClockFontStyle("silkscreen", "Silkscreen", "Crisp Pixel LED", FontCategory.RETRO, R.font.silkscreen, 0.76f, 0.02f, isWide = true),
        ClockFontStyle("dotgothic16", "DotGothic16", "LED Matrix Sign", FontCategory.RETRO, R.font.dotgothic16, 0.96f, 0.04f),
        ClockFontStyle("vt323", "VT323", "Vintage CRT", FontCategory.RETRO, R.font.vt323, 1.24f, 0.04f),
        ClockFontStyle("space_mono", "Space Mono", "Typewriter Tech", FontCategory.RETRO, R.font.space_mono, 0.86f, 0.0f),
        ClockFontStyle("share_tech_mono", "Share Tech", "Aerospace Blueprint", FontCategory.RETRO, R.font.share_tech_mono, 1.02f, 0.02f),
        ClockFontStyle("syne_mono", "Syne Mono", "Brutalist Terminal", FontCategory.RETRO, R.font.syne_mono, 0.88f, 0.0f),
        ClockFontStyle("major_mono_display", "Major Mono", "Geometric Glitch", FontCategory.RETRO, R.font.major_mono_display, 0.76f, 0.01f, isWide = true),

        // HANDWRITTEN & SCRIPT (9)
        ClockFontStyle("pacifico", "Pacifico", "Surf Brush Script", FontCategory.SCRIPT, R.font.pacifico, 0.96f, 0.0f),
        ClockFontStyle("permanent_marker", "Marker", "Thick Street Sharpie", FontCategory.SCRIPT, R.font.permanent_marker, 0.94f, 0.01f),
        ClockFontStyle("caveat", "Caveat", "Casual Marker", FontCategory.SCRIPT, R.font.caveat, 1.24f, 0.01f),
        ClockFontStyle("dancing_script", "Dancing Script", "Warm Calligraphy", FontCategory.SCRIPT, R.font.dancing_script, 1.12f, 0.0f),
        ClockFontStyle("great_vibes", "Great Vibes", "Formal Flourish", FontCategory.SCRIPT, R.font.great_vibes, 1.18f, 0.0f),
        ClockFontStyle("alex_brush", "Alex Brush", "Silky Calligraphy", FontCategory.SCRIPT, R.font.alex_brush, 1.14f, 0.0f),
        ClockFontStyle("lobster", "Lobster", "Classic Signpaint", FontCategory.SCRIPT, R.font.lobster, 1.02f, 0.01f),
        ClockFontStyle("satisfy", "Satisfy", "Fluid Brush Pen", FontCategory.SCRIPT, R.font.satisfy, 1.04f, 0.0f),
        ClockFontStyle("shadows_into_light", "Shadows Light", "Fine Notebook Ink", FontCategory.SCRIPT, R.font.shadows_into_light, 1.10f, 0.03f)
    )

    private val byId = allFonts.associateBy { it.id }

    fun getById(id: String): ClockFontStyle = byId[id] ?: allFonts.first()

    fun filter(category: FontCategory, query: String, favorites: Set<String> = emptySet(), onlyFavorites: Boolean = false): List<ClockFontStyle> {
        val trimmed = query.trim().lowercase()
        return allFonts.filter { font ->
            val matchesCategory = category == FontCategory.ALL || font.category == category
            val matchesFav = !onlyFavorites || font.id in favorites
            val matchesQuery = trimmed.isEmpty() ||
                font.displayName.lowercase().contains(trimmed) ||
                font.descriptor.lowercase().contains(trimmed) ||
                font.category.label.lowercase().contains(trimmed)
            matchesCategory && matchesFav && matchesQuery
        }
    }
}
