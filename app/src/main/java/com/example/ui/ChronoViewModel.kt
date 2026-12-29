package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.WidgetPreferencesRepository
import com.example.model.AlignmentMode
import com.example.model.BackdropStyle
import com.example.model.ClockFontCatalog
import com.example.model.ClockLayout
import com.example.model.ClockPreset
import com.example.model.ClockWidgetConfig
import com.example.model.ColorSwatches
import com.example.model.CuratedPresets
import com.example.model.FontCategory
import com.example.model.PresetBackgroundOverride
import com.example.model.PreviewWallpaper
import com.example.model.TextEffect
import com.example.model.WeatherCache
import com.example.model.WorldCityCatalog
import com.example.widget.PinnedWidgetInfo
import com.example.widget.WeatherAndCalendarProvider
import com.example.widget.WidgetUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.random.Random

enum class ChronoTab {
    STUDIO,
    FONTS,
    PRESETS
}

data class ChronoUiState(
    val config: ClockWidgetConfig = ClockWidgetConfig(),
    val defaultConfig: ClockWidgetConfig = ClockWidgetConfig(),
    val perWidgetConfigs: Map<Int, ClockWidgetConfig> = emptyMap(),
    val pinnedWidgets: List<PinnedWidgetInfo> = emptyList(),
    val selectedWidgetId: Int? = null,
    val favoriteFonts: Set<String> = emptySet(),
    val favoritePresetIds: Set<String> = emptySet(),
    val savedPresets: List<ClockPreset> = emptyList(),
    val presetBackgrounds: Map<String, PresetBackgroundOverride> = emptyMap(),
    val weatherCache: WeatherCache? = null,
    val wallpaper: PreviewWallpaper = PreviewWallpaper.MIDNIGHT,
    val customWallpaperPath: String? = null,
    val darkTheme: Boolean = true,
    val selectedTab: ChronoTab = ChronoTab.STUDIO,
    val selectedCategory: FontCategory = FontCategory.ALL,
    val searchQuery: String = "",
    val onlyFavorites: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isDeskClockOpen: Boolean = false
)

class ChronoViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = WidgetPreferencesRepository(application)

    private val _selectedTab = MutableStateFlow(ChronoTab.STUDIO)
    private val _selectedCategory = MutableStateFlow(FontCategory.ALL)
    private val _searchQuery = MutableStateFlow("")
    private val _onlyFavorites = MutableStateFlow(false)
    private val _selectedWidgetId = MutableStateFlow<Int?>(null)
    private val _pinnedWidgets = MutableStateFlow(WidgetUpdater.getPinnedWidgets(application))
    private val _undoStack = MutableStateFlow<List<ClockWidgetConfig>>(emptyList())
    private val _redoStack = MutableStateFlow<List<ClockWidgetConfig>>(emptyList())
    private val _isDeskClockOpen = MutableStateFlow(false)

    private var lastHistoryPushTime = 0L

    private val envDataFlow = combine(
        repository.wallpaperFlow,
        repository.customWallpaperPathFlow,
        repository.darkThemeFlow,
        repository.presetBackgroundsFlow,
        repository.weatherCacheFlow
    ) { w, path, dark, presetBgs, weather ->
        EnvData(w, path, dark, presetBgs, weather)
    }

    private val baseDataFlow = combine(
        repository.widgetConfigFlow,
        repository.perWidgetConfigsFlow,
        combine(repository.favoriteFontsFlow, repository.favoritePresetsFlow) { favFonts, favPresets ->
            favFonts to favPresets
        },
        repository.savedPresetsFlow,
        envDataFlow
    ) { defCfg, perMap, favPair, presets, env ->
        BaseData(
            defaultConfig = defCfg,
            perWidgetConfigs = perMap,
            favorites = favPair.first,
            favoritePresetIds = favPair.second,
            savedPresets = presets,
            wallpaper = env.wallpaper,
            customWallpaperPath = env.customPath,
            darkTheme = env.darkTheme,
            presetBackgrounds = env.presetBackgrounds,
            weatherCache = env.weatherCache
        )
    }

    private val uiControlsFlow = combine(
        _selectedTab,
        _selectedCategory,
        _searchQuery,
        _onlyFavorites,
        combine(_selectedWidgetId, _pinnedWidgets, _undoStack, _redoStack, _isDeskClockOpen) { wId, pinned, undo, redo, desk ->
            ControlExtras(wId, pinned, undo, redo, desk)
        }
    ) { tab, cat, q, favOnly, extras ->
        UiControls(tab, cat, q, favOnly, extras)
    }

    val uiState: StateFlow<ChronoUiState> = combine(baseDataFlow, uiControlsFlow) { data, controls ->
        val selectedId = controls.extras.selectedWidgetId
            ?.takeIf { id -> controls.extras.pinnedWidgets.any { it.appWidgetId == id } }
        val activeConfig = if (selectedId != null) {
            data.perWidgetConfigs[selectedId] ?: data.defaultConfig
        } else {
            data.defaultConfig
        }
        ChronoUiState(
            config = activeConfig,
            defaultConfig = data.defaultConfig,
            perWidgetConfigs = data.perWidgetConfigs,
            pinnedWidgets = controls.extras.pinnedWidgets,
            selectedWidgetId = selectedId,
            favoriteFonts = data.favorites,
            favoritePresetIds = data.favoritePresetIds,
            savedPresets = data.savedPresets,
            presetBackgrounds = data.presetBackgrounds,
            weatherCache = data.weatherCache,
            wallpaper = data.wallpaper,
            customWallpaperPath = data.customWallpaperPath,
            darkTheme = data.darkTheme,
            selectedTab = controls.tab,
            selectedCategory = controls.category,
            searchQuery = controls.query,
            onlyFavorites = controls.onlyFavorites,
            canUndo = controls.extras.undoStack.isNotEmpty(),
            canRedo = controls.extras.redoStack.isNotEmpty(),
            isDeskClockOpen = controls.extras.isDeskClockOpen
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ChronoUiState()
    )

    private data class EnvData(
        val wallpaper: PreviewWallpaper,
        val customPath: String?,
        val darkTheme: Boolean,
        val presetBackgrounds: Map<String, PresetBackgroundOverride>,
        val weatherCache: WeatherCache?
    )

    private data class BaseData(
        val defaultConfig: ClockWidgetConfig,
        val perWidgetConfigs: Map<Int, ClockWidgetConfig>,
        val favorites: Set<String>,
        val favoritePresetIds: Set<String>,
        val savedPresets: List<ClockPreset>,
        val wallpaper: PreviewWallpaper,
        val customWallpaperPath: String?,
        val darkTheme: Boolean,
        val presetBackgrounds: Map<String, PresetBackgroundOverride>,
        val weatherCache: WeatherCache?
    )

    private data class ControlExtras(
        val selectedWidgetId: Int?,
        val pinnedWidgets: List<PinnedWidgetInfo>,
        val undoStack: List<ClockWidgetConfig>,
        val redoStack: List<ClockWidgetConfig>,
        val isDeskClockOpen: Boolean
    )

    private data class UiControls(
        val tab: ChronoTab,
        val category: FontCategory,
        val query: String,
        val onlyFavorites: Boolean,
        val extras: ControlExtras
    )

    fun refreshPinnedWidgets() {
        _pinnedWidgets.value = WidgetUpdater.getPinnedWidgets(getApplication())
    }

    fun selectWidgetTarget(widgetId: Int?) {
        _selectedWidgetId.value = widgetId
        _undoStack.value = emptyList()
        _redoStack.value = emptyList()
    }

    fun selectTab(tab: ChronoTab) {
        _selectedTab.value = tab
    }

    fun selectCategory(category: FontCategory) {
        _selectedCategory.value = category
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleOnlyFavorites() {
        _onlyFavorites.value = !_onlyFavorites.value
    }

    fun setDeskClockOpen(open: Boolean) {
        _isDeskClockOpen.value = open
    }

    fun updateConfig(recordHistory: Boolean = true, transform: (ClockWidgetConfig) -> ClockWidgetConfig) {
        val current = uiState.value.config
        val updated = transform(current)
        if (updated == current) return

        if (recordHistory) {
            val now = System.currentTimeMillis()
            if (now - lastHistoryPushTime > 380L) {
                _undoStack.value = (_undoStack.value + current).takeLast(25)
                lastHistoryPushTime = now
            }
            _redoStack.value = emptyList()
        }

        val targetId = uiState.value.selectedWidgetId
        viewModelScope.launch {
            repository.saveConfig(updated, targetId)
            WidgetUpdater.syncAll(getApplication())
        }
    }

    fun undo() {
        val stack = _undoStack.value
        if (stack.isEmpty()) return
        val previous = stack.last()
        val current = uiState.value.config
        _undoStack.value = stack.dropLast(1)
        _redoStack.value = (_redoStack.value + current).takeLast(25)
        val targetId = uiState.value.selectedWidgetId
        viewModelScope.launch {
            repository.saveConfig(previous, targetId)
            WidgetUpdater.syncAll(getApplication())
        }
    }

    fun redo() {
        val stack = _redoStack.value
        if (stack.isEmpty()) return
        val next = stack.last()
        val current = uiState.value.config
        _redoStack.value = stack.dropLast(1)
        _undoStack.value = (_undoStack.value + current).takeLast(25)
        val targetId = uiState.value.selectedWidgetId
        viewModelScope.launch {
            repository.saveConfig(next, targetId)
            WidgetUpdater.syncAll(getApplication())
        }
    }

    fun applyCurrentToAllWidgets() {
        val current = uiState.value.config
        val ids = _pinnedWidgets.value.map { it.appWidgetId }
        viewModelScope.launch {
            repository.copyConfigToAllWidgets(current, ids)
            WidgetUpdater.syncAll(getApplication())
        }
    }

    fun selectFont(fontId: String) {
        updateConfig { it.copy(fontId = fontId) }
    }

    fun selectMetaFont(fontId: String) {
        updateConfig { it.copy(metaFontId = fontId) }
    }

    fun toggleFavoriteFont(fontId: String) {
        viewModelScope.launch {
            repository.toggleFavoriteFont(fontId)
        }
    }

    fun cycleWallpaper() {
        val hasCustom = uiState.value.customWallpaperPath != null
        val entries = if (hasCustom) {
            PreviewWallpaper.entries
        } else {
            PreviewWallpaper.entries.filter { it != PreviewWallpaper.CUSTOM }
        }
        val currentIdx = entries.indexOf(uiState.value.wallpaper).coerceAtLeast(0)
        val next = entries[(currentIdx + 1) % entries.size]
        viewModelScope.launch {
            repository.saveWallpaper(next)
        }
    }

    fun importCustomWallpaper(uri: Uri) {
        viewModelScope.launch {
            repository.saveCustomWallpaperFromUri(uri)
        }
    }

    fun toggleDarkTheme() {
        viewModelScope.launch {
            repository.saveDarkTheme(!uiState.value.darkTheme)
        }
    }

    fun applyPreset(preset: ClockPreset) {
        val current = uiState.value.config
        val override = uiState.value.presetBackgrounds[preset.id]
        val resolvedConfig = preset.resolveConfig(override)
        _undoStack.value = (_undoStack.value + current).takeLast(25)
        _redoStack.value = emptyList()
        val targetId = uiState.value.selectedWidgetId
        viewModelScope.launch {
            repository.saveConfig(resolvedConfig, targetId)
            repository.applyPresetWallpaperToStudio(override)
            WidgetUpdater.syncAll(getApplication())
            _selectedTab.value = ChronoTab.STUDIO
        }
    }

    fun savePresetBackground(presetId: String, override: PresetBackgroundOverride) {
        viewModelScope.launch {
            repository.savePresetBackground(presetId, override)
        }
    }

    fun resetPresetBackground(presetId: String) {
        viewModelScope.launch {
            repository.clearPresetBackground(presetId)
        }
    }

    fun importPresetWallpaper(presetId: String, uri: Uri, onSaved: (String) -> Unit) {
        viewModelScope.launch {
            val savedPath = repository.savePresetWallpaperFromUri(presetId, uri)
            if (savedPath != null) {
                onSaved(savedPath)
            }
        }
    }

    fun saveCurrentAsPreset(rawName: String) {
        val config = uiState.value.config
        val cleanName = rawName.trim().ifEmpty { "${config.font.displayName} Mix" }
        val preset = ClockPreset(
            id = "user_${UUID.randomUUID()}",
            name = cleanName,
            subtitle = "${config.font.displayName} • ${config.layout.label}",
            config = config,
            isUserSaved = true
        )
        viewModelScope.launch {
            repository.addUserPreset(preset)
        }
    }

    fun deleteUserPreset(presetId: String) {
        viewModelScope.launch {
            repository.deleteUserPreset(presetId)
        }
    }

    fun toggleFavoritePreset(presetId: String) {
        viewModelScope.launch {
            repository.toggleFavoritePreset(presetId)
        }
    }

    fun importPreset(preset: ClockPreset) {
        viewModelScope.launch {
            repository.addUserPreset(preset)
        }
    }

    fun importWidgetPhoto(uri: Uri) {
        viewModelScope.launch {
            val savedPath = repository.saveWidgetPhotoFromUri(uri)
            if (savedPath != null) {
                updateConfig { it.copy(backdropPhotoPath = savedPath) }
            }
        }
    }

    fun refreshWeather(cityId: String, onComplete: ((Boolean) -> Unit)? = null) {
        viewModelScope.launch {
            val city = WorldCityCatalog.getById(cityId)
            val fresh = WeatherAndCalendarProvider.fetchLiveWeather(city)
            if (fresh != null) {
                repository.saveWeatherCache(fresh)
                WidgetUpdater.syncAll(getApplication())
                onComplete?.invoke(true)
            } else {
                onComplete?.invoke(false)
            }
        }
    }

    fun cycleDeskPreset(delta: Int) {
        val state = uiState.value
        val allPresets = state.savedPresets + CuratedPresets.builtIn
        if (allPresets.isEmpty()) return
        val currentIdx = allPresets.indexOfFirst {
            it.config.fontId == state.config.fontId && it.config.layout == state.config.layout
        }.coerceAtLeast(0)
        val nextIdx = (currentIdx + delta).mod(allPresets.size)
        val preset = allPresets[nextIdx]
        val resolved = preset.resolveConfig(state.presetBackgrounds[preset.id])
        val targetId = state.selectedWidgetId
        viewModelScope.launch {
            repository.saveConfig(resolved, targetId)
            WidgetUpdater.syncAll(getApplication())
        }
    }

    fun randomizeStyle() {
        val fonts = ClockFontCatalog.allFonts
        val layouts = ClockLayout.entries
        val backdrops = BackdropStyle.entries
        val effects = TextEffect.entries
        val chosenBackdrop = backdrops[Random.nextInt(backdrops.size)]
        val textColor = if (chosenBackdrop == BackdropStyle.SOLID_LIGHT) {
            0xFF14161E
        } else {
            ColorSwatches.textPalette.filter { it.second != 0xFF14161E }.random().second
        }
        val accentColor = ColorSwatches.accentPalette.filter { it.second != 0xFF2B2F3D }.random().second
        val chosenFont = fonts.random()
        updateConfig { current ->
            current.copy(
                fontId = chosenFont.id,
                layout = layouts.random(),
                backdrop = chosenBackdrop,
                textEffect = effects.random(),
                textColorArgb = textColor,
                accentColorArgb = accentColor,
                italicSlant = if (Random.nextFloat() > 0.72f) 0.14f else 0f,
                backdropOpacity = if (chosenBackdrop == BackdropStyle.TRANSPARENT) 0f else Random.nextFloat() * 0.45f + 0.45f,
                alignment = AlignmentMode.CENTER,
                shadowEnabled = chosenBackdrop != BackdropStyle.SOLID_LIGHT
            )
        }
    }

    fun resetToDefault() {
        updateConfig { ClockWidgetConfig() }
    }

    fun syncWidgetsNow() {
        refreshPinnedWidgets()
        WidgetUpdater.syncAll(getApplication())
    }
}
