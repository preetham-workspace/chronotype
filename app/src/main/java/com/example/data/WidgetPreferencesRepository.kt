package com.example.data

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AlignmentMode
import com.example.model.BackdropStyle
import com.example.model.BackdropTexture
import com.example.model.ClockLayout
import com.example.model.ClockPreset
import com.example.model.ClockWidgetConfig
import com.example.model.DateFormatStyle
import com.example.model.MetaDivider
import com.example.model.PresetBackgroundOverride
import com.example.model.PresetMood
import com.example.model.PreviewWallpaper
import com.example.model.TextEffect
import com.example.model.WeatherCache
import com.example.model.WidgetTapAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private val Context.widgetDataStore: DataStore<Preferences> by preferencesDataStore(name = "chronotype_prefs")

class WidgetPreferencesRepository(private val context: Context) {

    private object Keys {
        val DEFAULT_CONFIG_JSON = stringPreferencesKey("default_config_json")
        val PER_WIDGET_CONFIGS_JSON = stringPreferencesKey("per_widget_configs_json")
        val FAVORITE_FONTS = stringSetPreferencesKey("favorite_fonts")
        val FAVORITE_PRESETS = stringSetPreferencesKey("favorite_presets")
        val SAVED_PRESETS_JSON = stringPreferencesKey("saved_presets_json")
        val PREVIEW_WALLPAPER = stringPreferencesKey("preview_wallpaper")
        val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
        val DARK_APP_THEME = booleanPreferencesKey("dark_app_theme")
        val PRESET_BACKGROUNDS_JSON = stringPreferencesKey("preset_backgrounds_json")
        val WEATHER_CACHE_JSON = stringPreferencesKey("weather_cache_json")
    }

    val widgetConfigFlow: Flow<ClockWidgetConfig> = context.widgetDataStore.data.map { prefs ->
        decodeDefaultConfig(prefs)
    }

    val perWidgetConfigsFlow: Flow<Map<Int, ClockWidgetConfig>> = context.widgetDataStore.data.map { prefs ->
        decodePerWidgetMap(prefs[Keys.PER_WIDGET_CONFIGS_JSON].orEmpty())
    }

    val favoriteFontsFlow: Flow<Set<String>> = context.widgetDataStore.data.map { prefs ->
        prefs[Keys.FAVORITE_FONTS] ?: setOf("playfair_display", "bebas_neue", "orbitron", "great_vibes")
    }

    val favoritePresetsFlow: Flow<Set<String>> = context.widgetDataStore.data.map { prefs ->
        prefs[Keys.FAVORITE_PRESETS] ?: setOf("preset_airport_flip", "preset_editorial_noir", "preset_triple_hub")
    }

    val savedPresetsFlow: Flow<List<ClockPreset>> = context.widgetDataStore.data.map { prefs ->
        decodePresets(prefs[Keys.SAVED_PRESETS_JSON].orEmpty())
    }

    val wallpaperFlow: Flow<PreviewWallpaper> = context.widgetDataStore.data.map { prefs ->
        val id = prefs[Keys.PREVIEW_WALLPAPER] ?: PreviewWallpaper.MIDNIGHT.id
        PreviewWallpaper.entries.firstOrNull { it.id == id } ?: PreviewWallpaper.MIDNIGHT
    }

    val customWallpaperPathFlow: Flow<String?> = context.widgetDataStore.data.map { prefs ->
        prefs[Keys.CUSTOM_WALLPAPER_PATH]?.takeIf { it.isNotBlank() && File(it).exists() }
    }

    val darkThemeFlow: Flow<Boolean> = context.widgetDataStore.data.map { prefs ->
        prefs[Keys.DARK_APP_THEME] ?: true
    }

    val presetBackgroundsFlow: Flow<Map<String, PresetBackgroundOverride>> = context.widgetDataStore.data.map { prefs ->
        decodePresetBackgrounds(prefs[Keys.PRESET_BACKGROUNDS_JSON].orEmpty())
    }

    val weatherCacheFlow: Flow<WeatherCache?> = context.widgetDataStore.data.map { prefs ->
        decodeWeatherCache(prefs[Keys.WEATHER_CACHE_JSON].orEmpty())
    }

    suspend fun getCurrentConfig(appWidgetId: Int? = null): ClockWidgetConfig {
        val prefs = context.widgetDataStore.data.first()
        if (appWidgetId != null) {
            val map = decodePerWidgetMap(prefs[Keys.PER_WIDGET_CONFIGS_JSON].orEmpty())
            map[appWidgetId]?.let { return it }
        }
        return decodeDefaultConfig(prefs)
    }

    suspend fun getWeatherCache(): WeatherCache? {
        val prefs = context.widgetDataStore.data.first()
        return decodeWeatherCache(prefs[Keys.WEATHER_CACHE_JSON].orEmpty())
    }

    suspend fun saveWeatherCache(cache: WeatherCache) {
        context.widgetDataStore.edit { prefs ->
            prefs[Keys.WEATHER_CACHE_JSON] = JSONObject().apply {
                put("cityId", cache.cityId)
                put("cityCode", cache.cityCode)
                put("tempC", cache.tempC)
                put("tempF", cache.tempF)
                put("condition", cache.condition)
                put("updatedAtMillis", cache.updatedAtMillis)
            }.toString()
        }
    }

    suspend fun getFavoritePresetIds(): Set<String> {
        val prefs = context.widgetDataStore.data.first()
        return prefs[Keys.FAVORITE_PRESETS] ?: setOf("preset_airport_flip", "preset_editorial_noir", "preset_triple_hub")
    }

    suspend fun getSavedPresetsSnapshot(): List<ClockPreset> {
        val prefs = context.widgetDataStore.data.first()
        return decodePresets(prefs[Keys.SAVED_PRESETS_JSON].orEmpty())
    }

    suspend fun getPresetBackgroundsSnapshot(): Map<String, PresetBackgroundOverride> {
        val prefs = context.widgetDataStore.data.first()
        return decodePresetBackgrounds(prefs[Keys.PRESET_BACKGROUNDS_JSON].orEmpty())
    }

    suspend fun toggleFavoritePreset(presetId: String) {
        context.widgetDataStore.edit { prefs ->
            val current = (prefs[Keys.FAVORITE_PRESETS]
                ?: setOf("preset_airport_flip", "preset_editorial_noir", "preset_triple_hub")).toMutableSet()
            if (!current.add(presetId)) current.remove(presetId)
            prefs[Keys.FAVORITE_PRESETS] = current
        }
    }

    suspend fun saveConfig(config: ClockWidgetConfig, appWidgetId: Int? = null) {
        context.widgetDataStore.edit { prefs ->
            if (appWidgetId == null) {
                prefs[Keys.DEFAULT_CONFIG_JSON] = encodeConfigObject(config).toString()
            } else {
                val map = decodePerWidgetMap(prefs[Keys.PER_WIDGET_CONFIGS_JSON].orEmpty()).toMutableMap()
                map[appWidgetId] = config
                prefs[Keys.PER_WIDGET_CONFIGS_JSON] = encodePerWidgetMap(map)
            }
        }
    }

    suspend fun removeWidgetConfig(appWidgetId: Int) {
        context.widgetDataStore.edit { prefs ->
            val map = decodePerWidgetMap(prefs[Keys.PER_WIDGET_CONFIGS_JSON].orEmpty()).toMutableMap()
            if (map.remove(appWidgetId) != null) {
                prefs[Keys.PER_WIDGET_CONFIGS_JSON] = encodePerWidgetMap(map)
            }
        }
    }

    suspend fun copyConfigToAllWidgets(config: ClockWidgetConfig, widgetIds: List<Int>) {
        context.widgetDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_CONFIG_JSON] = encodeConfigObject(config).toString()
            val map = decodePerWidgetMap(prefs[Keys.PER_WIDGET_CONFIGS_JSON].orEmpty()).toMutableMap()
            widgetIds.forEach { id -> map[id] = config }
            prefs[Keys.PER_WIDGET_CONFIGS_JSON] = encodePerWidgetMap(map)
        }
    }

    suspend fun toggleFavoriteFont(fontId: String) {
        context.widgetDataStore.edit { prefs ->
            val current = (prefs[Keys.FAVORITE_FONTS] ?: setOf("playfair_display", "bebas_neue", "orbitron", "great_vibes")).toMutableSet()
            if (!current.add(fontId)) {
                current.remove(fontId)
            }
            prefs[Keys.FAVORITE_FONTS] = current
        }
    }

    suspend fun saveWallpaper(wallpaper: PreviewWallpaper) {
        context.widgetDataStore.edit { prefs ->
            prefs[Keys.PREVIEW_WALLPAPER] = wallpaper.id
        }
    }

    suspend fun saveCustomWallpaperFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dest = File(context.filesDir, "custom_preview_wall.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return@runCatching null
            context.widgetDataStore.edit { prefs ->
                prefs[Keys.CUSTOM_WALLPAPER_PATH] = dest.absolutePath
                prefs[Keys.PREVIEW_WALLPAPER] = PreviewWallpaper.CUSTOM.id
            }
            dest.absolutePath
        }.getOrNull()
    }

    suspend fun saveWidgetPhotoFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dest = File(context.filesDir, "widget_bg_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return@runCatching null
            dest.absolutePath
        }.getOrNull()
    }

    suspend fun saveDarkTheme(dark: Boolean) {
        context.widgetDataStore.edit { prefs ->
            prefs[Keys.DARK_APP_THEME] = dark
        }
    }

    suspend fun addUserPreset(preset: ClockPreset) {
        context.widgetDataStore.edit { prefs ->
            val list = decodePresets(prefs[Keys.SAVED_PRESETS_JSON].orEmpty()).toMutableList()
            list.add(0, preset)
            prefs[Keys.SAVED_PRESETS_JSON] = encodePresets(list)
        }
    }

    suspend fun deleteUserPreset(presetId: String) {
        var oldPath: String? = null
        var oldBgPhoto: String? = null
        context.widgetDataStore.edit { prefs ->
            val list = decodePresets(prefs[Keys.SAVED_PRESETS_JSON].orEmpty()).filterNot { it.id == presetId }
            prefs[Keys.SAVED_PRESETS_JSON] = encodePresets(list)
            val bgMap = decodePresetBackgrounds(prefs[Keys.PRESET_BACKGROUNDS_JSON].orEmpty()).toMutableMap()
            val removed = bgMap.remove(presetId)
            if (removed != null) {
                prefs[Keys.PRESET_BACKGROUNDS_JSON] = encodePresetBackgrounds(bgMap)
                oldPath = removed.customWallpaperPath
                oldBgPhoto = removed.backdropPhotoPath
            }
            val favs = (prefs[Keys.FAVORITE_PRESETS] ?: emptySet()).toMutableSet()
            if (favs.remove(presetId)) prefs[Keys.FAVORITE_PRESETS] = favs
        }
        withContext(Dispatchers.IO) {
            oldPath?.let { runCatching { File(it).delete() } }
            oldBgPhoto?.let { runCatching { File(it).delete() } }
        }
    }

    suspend fun savePresetBackground(presetId: String, override: PresetBackgroundOverride) {
        context.widgetDataStore.edit { prefs ->
            val map = decodePresetBackgrounds(prefs[Keys.PRESET_BACKGROUNDS_JSON].orEmpty()).toMutableMap()
            if (override.hasAnyOverride) {
                map[presetId] = override
            } else {
                map.remove(presetId)
            }
            prefs[Keys.PRESET_BACKGROUNDS_JSON] = encodePresetBackgrounds(map)
        }
    }

    suspend fun clearPresetBackground(presetId: String) {
        var oldPath: String? = null
        var oldBgPhoto: String? = null
        context.widgetDataStore.edit { prefs ->
            val map = decodePresetBackgrounds(prefs[Keys.PRESET_BACKGROUNDS_JSON].orEmpty()).toMutableMap()
            val removed = map.remove(presetId)
            oldPath = removed?.customWallpaperPath
            oldBgPhoto = removed?.backdropPhotoPath
            prefs[Keys.PRESET_BACKGROUNDS_JSON] = encodePresetBackgrounds(map)
        }
        withContext(Dispatchers.IO) {
            oldPath?.let { runCatching { File(it).delete() } }
            oldBgPhoto?.let { runCatching { File(it).delete() } }
        }
    }

    suspend fun savePresetWallpaperFromUri(presetId: String, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = presetId.replace(Regex("[^a-zA-Z0-9_]"), "_")
            val dest = File(context.filesDir, "preset_wall_$safeName.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return@runCatching null
            dest.absolutePath
        }.getOrNull()
    }

    suspend fun applyPresetWallpaperToStudio(override: PresetBackgroundOverride?) {
        val wp = override?.wallpaper ?: return
        if (wp == PreviewWallpaper.CUSTOM) {
            val srcPath = override.customWallpaperPath ?: return
            withContext(Dispatchers.IO) {
                runCatching {
                    val src = File(srcPath)
                    if (src.exists()) {
                        val dest = File(context.filesDir, "custom_preview_wall.jpg")
                        src.copyTo(dest, overwrite = true)
                        context.widgetDataStore.edit { prefs ->
                            prefs[Keys.CUSTOM_WALLPAPER_PATH] = dest.absolutePath
                            prefs[Keys.PREVIEW_WALLPAPER] = PreviewWallpaper.CUSTOM.id
                        }
                    }
                }
            }
        } else {
            saveWallpaper(wp)
        }
    }

    private fun decodeDefaultConfig(prefs: Preferences): ClockWidgetConfig {
        val raw = prefs[Keys.DEFAULT_CONFIG_JSON]
        if (!raw.isNullOrBlank()) {
            return runCatching { decodeConfigObject(JSONObject(raw)) }.getOrDefault(ClockWidgetConfig())
        }
        return ClockWidgetConfig()
    }

    private fun encodeConfigObject(c: ClockWidgetConfig): JSONObject = JSONObject().apply {
        put("fontId", c.fontId)
        put("metaFontId", c.metaFontId)
        put("use24Hour", c.use24Hour)
        put("showSeconds", c.showSeconds)
        put("showAmPm", c.showAmPm)
        put("showDate", c.showDate)
        put("showWeekday", c.showWeekday)
        put("showLeadingZero", c.showLeadingZero)
        put("uppercaseDate", c.uppercaseDate)
        put("layout", c.layout.id)
        put("alignment", c.alignment.id)
        put("backdrop", c.backdrop.id)
        put("textEffect", c.textEffect.id)
        put("textColorArgb", c.textColorArgb)
        put("accentColorArgb", c.accentColorArgb)
        put("backdropOpacity", c.backdropOpacity.toDouble())
        put("fontScale", c.fontScale.toDouble())
        put("letterSpacing", c.letterSpacing.toDouble())
        put("italicSlant", c.italicSlant.toDouble())
        put("shadowEnabled", c.shadowEnabled)
        put("cornerRadiusDp", c.cornerRadiusDp.toDouble())
        put("showBattery", c.showBattery)
        put("showNextAlarm", c.showNextAlarm)
        put("autoGreeting", c.autoGreeting)
        put("customGreeting", c.customGreeting)
        put("secondaryTimezoneId", c.secondaryTimezoneId)
        put("tertiaryTimezoneId", c.tertiaryTimezoneId)
        put("tapAction", c.tapAction.id)
        c.backdropColorArgb?.let { put("backdropColorArgb", it) }
        put("dateFormat", c.dateFormat.id)
        put("metaDivider", c.metaDivider.id)
        put("backdropTexture", c.backdropTexture.id)
        c.backdropPhotoPath?.let { put("backdropPhotoPath", it) }
        put("backdropBlur", c.backdropBlur.toDouble())
        put("borderWidthDp", c.borderWidthDp.toDouble())
        put("verticalOffsetDp", c.verticalOffsetDp.toDouble())
        put("cornerBadge", c.cornerBadge)
        put("autoDayNight", c.autoDayNight)
        put("showWeather", c.showWeather)
        put("weatherCityId", c.weatherCityId)
        put("weatherFahrenheit", c.weatherFahrenheit)
        put("showNextEvent", c.showNextEvent)
    }

    private fun decodeConfigObject(obj: JSONObject): ClockWidgetConfig = ClockWidgetConfig(
        fontId = obj.optString("fontId", "playfair_display"),
        metaFontId = obj.optString("metaFontId", "plus_jakarta_sans"),
        use24Hour = obj.optBoolean("use24Hour", false),
        showSeconds = obj.optBoolean("showSeconds", false),
        showAmPm = obj.optBoolean("showAmPm", true),
        showDate = obj.optBoolean("showDate", true),
        showWeekday = obj.optBoolean("showWeekday", true),
        showLeadingZero = obj.optBoolean("showLeadingZero", true),
        uppercaseDate = obj.optBoolean("uppercaseDate", true),
        layout = ClockLayout.entries.firstOrNull { it.id == obj.optString("layout") } ?: ClockLayout.HORIZONTAL,
        alignment = AlignmentMode.entries.firstOrNull { it.id == obj.optString("alignment") } ?: AlignmentMode.CENTER,
        backdrop = BackdropStyle.entries.firstOrNull { it.id == obj.optString("backdrop") } ?: BackdropStyle.GLASS,
        textEffect = TextEffect.entries.firstOrNull { it.id == obj.optString("textEffect") } ?: TextEffect.SOLID,
        textColorArgb = obj.optLong("textColorArgb", 0xFFF2F3F5),
        accentColorArgb = obj.optLong("accentColorArgb", 0xFFC8CFD8),
        backdropOpacity = obj.optDouble("backdropOpacity", 0.42).toFloat(),
        fontScale = obj.optDouble("fontScale", 1.0).toFloat(),
        letterSpacing = obj.optDouble("letterSpacing", 0.0).toFloat(),
        italicSlant = obj.optDouble("italicSlant", 0.0).toFloat(),
        shadowEnabled = obj.optBoolean("shadowEnabled", true),
        cornerRadiusDp = obj.optDouble("cornerRadiusDp", 24.0).toFloat(),
        showBattery = obj.optBoolean("showBattery", false),
        showNextAlarm = obj.optBoolean("showNextAlarm", false),
        autoGreeting = obj.optBoolean("autoGreeting", false),
        customGreeting = obj.optString("customGreeting", ""),
        secondaryTimezoneId = obj.optString("secondaryTimezoneId", "Europe/London"),
        tertiaryTimezoneId = obj.optString("tertiaryTimezoneId", "Asia/Tokyo"),
        tapAction = WidgetTapAction.entries.firstOrNull { it.id == obj.optString("tapAction") } ?: WidgetTapAction.OPEN_STUDIO,
        backdropColorArgb = if (obj.has("backdropColorArgb") && !obj.isNull("backdropColorArgb")) {
            obj.optLong("backdropColorArgb")
        } else null,
        dateFormat = DateFormatStyle.entries.firstOrNull { it.id == obj.optString("dateFormat") } ?: DateFormatStyle.WEEKDAY_MONTH_DAY,
        metaDivider = MetaDivider.entries.firstOrNull { it.id == obj.optString("metaDivider") } ?: MetaDivider.DOT,
        backdropTexture = BackdropTexture.entries.firstOrNull { it.id == obj.optString("backdropTexture") } ?: BackdropTexture.NONE,
        backdropPhotoPath = obj.optString("backdropPhotoPath", "").takeIf { it.isNotBlank() && File(it).exists() },
        backdropBlur = obj.optDouble("backdropBlur", 0.0).toFloat(),
        borderWidthDp = obj.optDouble("borderWidthDp", 0.0).toFloat(),
        verticalOffsetDp = obj.optDouble("verticalOffsetDp", 0.0).toFloat(),
        cornerBadge = obj.optString("cornerBadge", ""),
        autoDayNight = obj.optBoolean("autoDayNight", false),
        showWeather = obj.optBoolean("showWeather", false),
        weatherCityId = obj.optString("weatherCityId", "london"),
        weatherFahrenheit = obj.optBoolean("weatherFahrenheit", false),
        showNextEvent = obj.optBoolean("showNextEvent", false)
    )

    private fun encodePerWidgetMap(map: Map<Int, ClockWidgetConfig>): String {
        val root = JSONObject()
        map.forEach { (id, config) -> root.put(id.toString(), encodeConfigObject(config)) }
        return root.toString()
    }

    private fun decodePerWidgetMap(json: String): Map<Int, ClockWidgetConfig> {
        if (json.isBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(json)
            buildMap {
                root.keys().forEach { key ->
                    val id = key.toIntOrNull() ?: return@forEach
                    put(id, decodeConfigObject(root.getJSONObject(key)))
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun encodePresets(presets: List<ClockPreset>): String {
        val array = JSONArray()
        presets.forEach { preset ->
            val obj = encodeConfigObject(preset.config).apply {
                put("id", preset.id)
                put("name", preset.name)
                put("subtitle", preset.subtitle)
                put("mood", preset.mood.id)
            }
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodePresets(json: String): List<ClockPreset> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(json)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val config = decodeConfigObject(obj)
                    add(
                        ClockPreset(
                            id = obj.optString("id", "saved_$i"),
                            name = obj.optString("name", "Custom Clock"),
                            subtitle = obj.optString("subtitle", config.font.displayName),
                            config = config,
                            mood = PresetMood.entries.firstOrNull { it.id == obj.optString("mood") } ?: PresetMood.MINIMAL,
                            isUserSaved = true
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodePresetBackgrounds(map: Map<String, PresetBackgroundOverride>): String {
        val root = JSONObject()
        map.forEach { (presetId, ov) ->
            val obj = JSONObject().apply {
                ov.backdrop?.let { put("backdrop", it.id) }
                ov.backdropOpacity?.let { put("backdropOpacity", it.toDouble()) }
                ov.backdropColorArgb?.let { put("backdropColorArgb", it) }
                ov.backdropTexture?.let { put("backdropTexture", it.id) }
                ov.backdropBlur?.let { put("backdropBlur", it.toDouble()) }
                ov.backdropPhotoPath?.let { put("backdropPhotoPath", it) }
                ov.wallpaper?.let { put("wallpaper", it.id) }
                ov.customWallpaperPath?.let { put("customWallpaperPath", it) }
            }
            root.put(presetId, obj)
        }
        return root.toString()
    }

    private fun decodePresetBackgrounds(json: String): Map<String, PresetBackgroundOverride> {
        if (json.isBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(json)
            buildMap {
                root.keys().forEach { presetId ->
                    val obj = root.optJSONObject(presetId) ?: return@forEach
                    val backdrop = if (obj.has("backdrop")) BackdropStyle.entries.firstOrNull { it.id == obj.optString("backdrop") } else null
                    val opacity = if (obj.has("backdropOpacity") && !obj.isNull("backdropOpacity")) obj.optDouble("backdropOpacity").toFloat() else null
                    val colorArgb = if (obj.has("backdropColorArgb") && !obj.isNull("backdropColorArgb")) obj.optLong("backdropColorArgb") else null
                    val texture = if (obj.has("backdropTexture")) BackdropTexture.entries.firstOrNull { it.id == obj.optString("backdropTexture") } else null
                    val blur = if (obj.has("backdropBlur") && !obj.isNull("backdropBlur")) obj.optDouble("backdropBlur").toFloat() else null
                    val bgPhoto = obj.optString("backdropPhotoPath", "").takeIf { it.isNotBlank() && File(it).exists() }
                    val wallpaper = if (obj.has("wallpaper")) PreviewWallpaper.entries.firstOrNull { it.id == obj.optString("wallpaper") } else null
                    val customPath = obj.optString("customWallpaperPath", "").takeIf { it.isNotBlank() && File(it).exists() }
                    val ov = PresetBackgroundOverride(
                        backdrop = backdrop,
                        backdropOpacity = opacity,
                        backdropColorArgb = colorArgb,
                        backdropTexture = texture,
                        backdropBlur = blur,
                        backdropPhotoPath = bgPhoto,
                        wallpaper = wallpaper,
                        customWallpaperPath = customPath
                    )
                    if (ov.hasAnyOverride) put(presetId, ov)
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun decodeWeatherCache(json: String): WeatherCache? {
        if (json.isBlank()) return null
        return runCatching {
            val obj = JSONObject(json)
            WeatherCache(
                cityId = obj.optString("cityId", "london"),
                cityCode = obj.optString("cityCode", "LON"),
                tempC = obj.optInt("tempC", 0),
                tempF = obj.optInt("tempF", 32),
                condition = obj.optString("condition", "CLR"),
                updatedAtMillis = obj.optLong("updatedAtMillis", 0L)
            )
        }.getOrNull()
    }
}
