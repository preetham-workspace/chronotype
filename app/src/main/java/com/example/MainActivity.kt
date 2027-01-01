package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.ClockFontCatalog
import com.example.model.WidgetSizeKind
import com.example.ui.ChronoTab
import com.example.ui.ChronoViewModel
import com.example.ui.components.AddWidgetSheet
import com.example.ui.components.rememberCurrentTimeMillis
import com.example.ui.screens.DeskClockScreen
import com.example.ui.screens.FontBrowserScreen
import com.example.ui.screens.PresetsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.ChronoTypeTheme
import com.example.util.PresetShareUtil
import com.example.widget.WidgetUpdater
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val launchedWidgetId = intent?.getIntExtra("widget_id", -1)?.takeIf { it > 0 }
        setContent {
            val viewModel: ChronoViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(uiState.darkTheme, uiState.isDeskClockOpen) {
                val useDarkBars = uiState.darkTheme || uiState.isDeskClockOpen
                val barStyle = if (useDarkBars) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }

            LaunchedEffect(launchedWidgetId) {
                viewModel.refreshPinnedWidgets()
                if (launchedWidgetId != null) {
                    viewModel.selectWidgetTarget(launchedWidgetId)
                }
            }

            ChronoTypeTheme(darkTheme = uiState.darkTheme) {
                ChronoTypeApp(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        WidgetUpdater.registerScreenWakeReceiver(applicationContext)
        WidgetUpdater.syncAll(applicationContext)
    }
}

private data class NavTabSpec(
    val tab: ChronoTab,
    val label: String,
    val selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector
)

@Composable
private fun ChronoTypeApp(viewModel: ChronoViewModel) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val nowMillis = rememberCurrentTimeMillis()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var showSaveDialog by remember { mutableStateOf(false) }
    var showAddSheet by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var presetNameInput by remember { mutableStateOf("") }

    val addedMsg = stringResource(R.string.widget_added_hint)
    val manualMsg = stringResource(R.string.widget_manual_hint)
    val syncedMsg = stringResource(R.string.widget_synced_hint)
    val savedMsg = stringResource(R.string.preset_saved_hint)

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.importCustomWallpaper(uri)
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Custom wallpaper loaded")
            }
        }
    }

    val handlePickPhoto: () -> Unit = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val widgetPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.importWidgetPhoto(uri)
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Widget photo background updated")
            }
        }
    }

    val handlePickWidgetPhoto: () -> Unit = {
        widgetPhotoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val handleAddWidget: (WidgetSizeKind) -> Unit = { sizeKind ->
        val pinned = WidgetUpdater.requestPinWidget(context, sizeKind)
        coroutineScope.launch {
            snackbarHostState.showSnackbar(if (pinned) addedMsg else manualMsg)
        }
    }

    val handleSyncWidgets: () -> Unit = {
        viewModel.syncWidgetsNow()
        coroutineScope.launch {
            snackbarHostState.showSnackbar(syncedMsg)
        }
    }

    if (uiState.isDeskClockOpen) {
        DeskClockScreen(
            config = uiState.config,
            nowMillis = nowMillis,
            weatherCache = uiState.weatherCache,
            onNextPreset = { viewModel.cycleDeskPreset(1) },
            onPreviousPreset = { viewModel.cycleDeskPreset(-1) },
            onRandomizeFont = viewModel::randomizeStyle,
            onExit = { viewModel.setDeskClockOpen(false) }
        )
        return
    }

    if (uiState.selectedTab != ChronoTab.STUDIO) {
        BackHandler { viewModel.selectTab(ChronoTab.STUDIO) }
    }

    val tabs = remember {
        listOf(
            NavTabSpec(ChronoTab.STUDIO, "Studio", Icons.Rounded.Tune, Icons.Outlined.Tune),
            NavTabSpec(ChronoTab.FONTS, "Fonts", Icons.Rounded.TextFields, Icons.Outlined.TextFields),
            NavTabSpec(ChronoTab.PRESETS, "Gallery", Icons.Rounded.GridView, Icons.Outlined.GridView)
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            },
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .padding(start = 18.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (uiState.canUndo) {
                                IconButton(
                                    onClick = viewModel::undo,
                                    modifier = Modifier.testTag("undo_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                                        contentDescription = "Undo",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            if (uiState.canRedo) {
                                IconButton(
                                    onClick = viewModel::redo,
                                    modifier = Modifier.testTag("redo_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Redo,
                                        contentDescription = "Redo",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = { viewModel.setDeskClockOpen(true) },
                                modifier = Modifier.testTag("topbar_desk_clock_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Fullscreen,
                                    contentDescription = "Open Desk Clock",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Box {
                                IconButton(
                                    onClick = { showMenu = true },
                                    modifier = Modifier.testTag("topbar_more_menu")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.MoreVert,
                                        contentDescription = "More options",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(if (uiState.darkTheme) "Light theme" else "Dark theme") },
                                        leadingIcon = {
                                            Icon(
                                                if (uiState.darkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                                contentDescription = null
                                            )
                                        },
                                        onClick = { showMenu = false; viewModel.toggleDarkTheme() }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Sync widgets now") },
                                        leadingIcon = { Icon(Icons.Outlined.Sync, contentDescription = null) },
                                        onClick = { showMenu = false; handleSyncWidgets() }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Share style code") },
                                        leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                                        onClick = {
                                            showMenu = false
                                            PresetShareUtil.sharePresetCode(
                                                context = context,
                                                name = "${uiState.config.font.displayName} Clock",
                                                config = uiState.config
                                            )
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Share image card") },
                                        leadingIcon = { Icon(Icons.Outlined.Image, contentDescription = null) },
                                        onClick = {
                                            showMenu = false
                                            PresetShareUtil.sharePresetImageCard(
                                                context = context,
                                                name = "${uiState.config.font.displayName} Clock",
                                                config = uiState.config
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
                }
            },
            bottomBar = {
                if (!isWideScreen) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            tabs.forEach { spec ->
                                val selected = uiState.selectedTab == spec.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(spec.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) spec.selectedIcon else spec.unselectedIcon,
                                            contentDescription = spec.label,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = spec.label,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onBackground,
                                        selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                        indicatorColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        unselectedIconColor = if (uiState.darkTheme) com.example.ui.theme.SlateInactive else MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = if (uiState.darkTheme) com.example.ui.theme.SlateInactive else MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_${spec.tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            ) {
                if (isWideScreen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        Spacer(Modifier.weight(1f))
                        tabs.forEach { spec ->
                            val selected = uiState.selectedTab == spec.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(spec.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) spec.selectedIcon else spec.unselectedIcon,
                                        contentDescription = spec.label,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                label = {
                                    Text(spec.label, style = MaterialTheme.typography.labelSmall)
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onBackground,
                                    selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                    indicatorColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    unselectedIconColor = if (uiState.darkTheme) com.example.ui.theme.SlateInactive else MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = if (uiState.darkTheme) com.example.ui.theme.SlateInactive else MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("rail_${spec.tab.name.lowercase()}")
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    AnimatedContent(
                        targetState = uiState.selectedTab,
                        transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(100)) },
                        label = "mainTabContent"
                    ) { tab ->
                        when (tab) {
                            ChronoTab.STUDIO -> StudioScreen(
                                uiState = uiState,
                                nowMillis = nowMillis,
                                isWideScreen = isWideScreen,
                                onSelectFont = viewModel::selectFont,
                                onOpenAllFonts = { viewModel.selectTab(ChronoTab.FONTS) },
                                onUpdateConfig = { transform -> viewModel.updateConfig(transform = transform) },
                                onCycleWallpaper = viewModel::cycleWallpaper,
                                onPickPhoto = handlePickPhoto,
                                onPickWidgetPhoto = handlePickWidgetPhoto,
                                onRefreshWeather = { cityId ->
                                    viewModel.refreshWeather(cityId) { ok ->
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (ok) "Live weather updated" else "Could not reach weather service"
                                            )
                                        }
                                    }
                                },
                                onRandomize = viewModel::randomizeStyle,
                                onReset = viewModel::resetToDefault,
                                onOpenSavePreset = {
                                    presetNameInput = "${uiState.config.font.displayName} Clock"
                                    showSaveDialog = true
                                },
                                onOpenAddSheet = { showAddSheet = true },
                                onSelectWidgetTarget = viewModel::selectWidgetTarget,
                                onApplyToAllWidgets = {
                                    viewModel.applyCurrentToAllWidgets()
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Applied to all pinned widgets")
                                    }
                                }
                            )

                            ChronoTab.FONTS -> FontBrowserScreen(
                                uiState = uiState,
                                nowMillis = nowMillis,
                                isWideScreen = isWideScreen,
                                onSelectFont = { fontId ->
                                    viewModel.selectFont(fontId)
                                    coroutineScope.launch {
                                        val name = ClockFontCatalog.getById(fontId).displayName
                                        snackbarHostState.showSnackbar("Selected $name")
                                    }
                                },
                                onToggleFavorite = viewModel::toggleFavoriteFont,
                                onSelectCategory = viewModel::selectCategory,
                                onUpdateQuery = viewModel::updateSearchQuery,
                                onToggleOnlyFavorites = viewModel::toggleOnlyFavorites
                            )

                            ChronoTab.PRESETS -> PresetsScreen(
                                uiState = uiState,
                                nowMillis = nowMillis,
                                onApplyPreset = { preset ->
                                    viewModel.applyPreset(preset)
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Applied ${preset.name}")
                                    }
                                },
                                onDeletePreset = viewModel::deleteUserPreset,
                                onToggleFavoritePreset = { presetId ->
                                    viewModel.toggleFavoritePreset(presetId)
                                },
                                onImportPreset = { preset ->
                                    viewModel.importPreset(preset)
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Imported ${preset.name}")
                                    }
                                },
                                onSavePresetBackground = { presetId, override ->
                                    viewModel.savePresetBackground(presetId, override)
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Updated preset background")
                                    }
                                },
                                onResetPresetBackground = { presetId ->
                                    viewModel.resetPresetBackground(presetId)
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Reset preset background")
                                    }
                                },
                                onImportPresetWallpaper = viewModel::importPresetWallpaper
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddWidgetSheet(
            pinnedCount = uiState.pinnedWidgets.size,
            onDismiss = { showAddSheet = false },
            onAddSize = handleAddWidget,
            onSyncAll = handleSyncWidgets,
            onSavePreset = {
                presetNameInput = "${uiState.config.font.displayName} Clock"
                showSaveDialog = true
            }
        )
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(stringResource(R.string.action_save_preset)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Name this font and style combo to reuse anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = presetNameInput,
                        onValueChange = { presetNameInput = it },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("preset_name_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveCurrentAsPreset(presetNameInput)
                        showSaveDialog = false
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(savedMsg)
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("confirm_save_preset_button")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
