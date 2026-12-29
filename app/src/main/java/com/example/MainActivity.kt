package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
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
import androidx.compose.ui.draw.clip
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
}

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
            ChronoTab.STUDIO to "STUDIO",
            ChronoTab.FONTS to "TYPE",
            ChronoTab.PRESETS to "GALLERY"
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .padding(start = 16.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (uiState.canUndo) {
                                IconButton(
                                    onClick = viewModel::undo,
                                    modifier = Modifier.testTag("undo_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", modifier = Modifier.size(19.dp))
                                }
                            }
                            if (uiState.canRedo) {
                                IconButton(
                                    onClick = viewModel::redo,
                                    modifier = Modifier.testTag("redo_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo", modifier = Modifier.size(19.dp))
                                }
                            }
                            IconButton(
                                onClick = { viewModel.setDeskClockOpen(true) },
                                modifier = Modifier.testTag("topbar_desk_clock_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Fullscreen,
                                    contentDescription = "Open Desk Clock",
                                    tint = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Box {
                                IconButton(
                                    onClick = { showMenu = true },
                                    modifier = Modifier.testTag("topbar_more_menu")
                                ) {
                                    Icon(Icons.Outlined.MoreVert, contentDescription = "More options", modifier = Modifier.size(20.dp))
                                }
                                DropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(if (uiState.darkTheme) "Paper Light Theme" else "Carbon Dark Theme") },
                                        leadingIcon = {
                                            Icon(
                                                if (uiState.darkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                                contentDescription = null
                                            )
                                        },
                                        onClick = { showMenu = false; viewModel.toggleDarkTheme() }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Sync Widgets Now") },
                                        leadingIcon = { Icon(Icons.Outlined.Sync, contentDescription = null) },
                                        onClick = { showMenu = false; handleSyncWidgets() }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Share Style Code") },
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
                                        text = { Text("Share Image Card") },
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
                    // Minimal architectural hairline bottom navigation — zero bloated oval pills!
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                        ) {
                            tabs.forEach { (tab, label) ->
                                val selected = uiState.selectedTab == tab
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clickable { viewModel.selectTab(tab) }
                                        .testTag("nav_${tab.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (selected) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary)
                                            )
                                        }
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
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
            ) {
                if (isWideScreen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        Spacer(Modifier.weight(1f))
                        tabs.forEach { (tab, label) ->
                            val selected = uiState.selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                                    )
                                },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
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
            shape = RoundedCornerShape(10.dp),
            title = { Text(stringResource(R.string.action_save_preset)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Name this font and style combo to reuse anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = presetNameInput,
                        onValueChange = { presetNameInput = it },
                        singleLine = true,
                        shape = RoundedCornerShape(6.dp),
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
                    shape = RoundedCornerShape(6.dp),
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
