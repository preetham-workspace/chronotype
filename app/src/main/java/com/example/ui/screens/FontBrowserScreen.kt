package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ClockFontCatalog
import com.example.model.ClockFontStyle
import com.example.model.FontCategory
import com.example.ui.ChronoUiState
import com.example.ui.theme.NumericReadoutStyle
import com.example.ui.theme.SlateInactive
import com.example.widget.ClockBitmapRenderer
import java.util.Calendar
import java.util.Locale

@Composable
fun FontBrowserScreen(
    uiState: ChronoUiState,
    nowMillis: Long,
    isWideScreen: Boolean,
    onSelectFont: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSelectCategory: (FontCategory) -> Unit,
    onUpdateQuery: (String) -> Unit,
    onToggleOnlyFavorites: () -> Unit,
    modifier: Modifier = Modifier
) {
    var gridMode by remember { mutableStateOf(false) }

    val filteredFonts = remember(
        uiState.selectedCategory,
        uiState.searchQuery,
        uiState.favoriteFonts,
        uiState.onlyFavorites
    ) {
        ClockFontCatalog.filter(
            category = uiState.selectedCategory,
            query = uiState.searchQuery,
            favorites = uiState.favoriteFonts,
            onlyFavorites = uiState.onlyFavorites
        )
    }

    val calendar = remember(nowMillis / 60000L) {
        Calendar.getInstance().apply { timeInMillis = nowMillis }
    }
    val timeSample = remember(calendar, uiState.config.use24Hour, uiState.config.showLeadingZero) {
        val parts = ClockBitmapRenderer.formatTimeParts(uiState.config, calendar)
        "${parts.hour}:${parts.minute}"
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Active font header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Active typeface · ${filteredFonts.size} of ${ClockFontCatalog.allFonts.size}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = uiState.config.font.displayName,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = timeSample,
                style = TextStyle(
                    fontFamily = uiState.config.font.composeFontFamily,
                    fontSize = (34f * uiState.config.font.scaleMultiplier.coerceIn(0.60f, 1.15f)).sp,
                    letterSpacing = uiState.config.font.defaultLetterSpacing.em,
                    fontFeatureSettings = "tnum",
                    color = MaterialTheme.colorScheme.onBackground
                ),
                maxLines = 1,
                softWrap = false
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)

        // Clean search bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(start = 18.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (uiState.searchQuery.isEmpty()) {
                    Text(
                        text = stringResource(R.string.search_fonts_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BasicTextField(
                    value = uiState.searchQuery,
                    onValueChange = onUpdateQuery,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onBackground),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("font_search_input")
                )
            }
            if (uiState.searchQuery.isNotEmpty()) {
                IconButton(onClick = { onUpdateQuery("") }) {
                    Icon(Icons.Rounded.Clear, contentDescription = "Clear search", modifier = Modifier.size(18.dp))
                }
            }
            IconButton(
                onClick = { gridMode = !gridMode },
                modifier = Modifier.testTag("toggle_font_layout_button")
            ) {
                Icon(
                    imageVector = if (gridMode) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                    contentDescription = if (gridMode) "Switch to list view" else "Switch to grid view",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)

        // Calm sentence-case category tabs
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(MaterialTheme.colorScheme.surface),
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                CategoryTabItem(
                    label = "Saved (${uiState.favoriteFonts.size})",
                    selected = uiState.onlyFavorites,
                    onClick = onToggleOnlyFavorites,
                    testTag = "filter_favorites_chip"
                )
            }
            items(FontCategory.entries) { category ->
                CategoryTabItem(
                    label = category.label.lowercase(Locale.getDefault()).replaceFirstChar { it.uppercase() },
                    selected = !uiState.onlyFavorites && uiState.selectedCategory == category,
                    onClick = {
                        if (uiState.onlyFavorites) onToggleOnlyFavorites()
                        onSelectCategory(category)
                    },
                    testTag = "filter_cat_${category.name.lowercase()}"
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)

        if (filteredFonts.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.empty_font_search),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else if (gridMode) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(if (isWideScreen) 3 else 2),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(filteredFonts, key = { _, f -> f.id }) { index, font ->
                    SpecimenGridCell(
                        index = index + 1,
                        font = font,
                        timeSample = timeSample,
                        isSelected = font.id == uiState.config.fontId,
                        isFavorite = font.id in uiState.favoriteFonts,
                        onClick = { onSelectFont(font.id) },
                        onToggleFavorite = { onToggleFavorite(font.id) }
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                itemsIndexed(filteredFonts, key = { _, f -> f.id }) { index, font ->
                    SpecimenRow(
                        index = index + 1,
                        font = font,
                        timeSample = timeSample,
                        isSelected = font.id == uiState.config.fontId,
                        isFavorite = font.id in uiState.favoriteFonts,
                        onClick = { onSelectFont(font.id) },
                        onToggleFavorite = { onToggleFavorite(font.id) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
                }
            }
        }
    }
}

@Composable
private fun CategoryTabItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = if (selected) androidx.compose.ui.text.font.FontWeight.Medium else androidx.compose.ui.text.font.FontWeight.Normal
            ),
            color = if (selected) MaterialTheme.colorScheme.onBackground else SlateInactive,
            maxLines = 1
        )
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .width(24.dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.onBackground)
            )
        }
    }
}

@Composable
private fun SpecimenRow(
    index: Int,
    font: ClockFontStyle,
    timeSample: String,
    isSelected: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.background
            )
            .clickable(onClick = onClick)
            .padding(start = 18.dp, end = 6.dp, top = 14.dp, bottom = 14.dp)
            .testTag("font_list_card_${font.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.width(30.dp),
            horizontalAlignment = Alignment.Start
        ) {
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onBackground)
                )
            } else {
                Text(
                    text = index.toString().padStart(2, '0'),
                    style = NumericReadoutStyle.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = font.displayName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = font.descriptor,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.width(12.dp))

        Text(
            text = timeSample,
            style = TextStyle(
                fontFamily = font.composeFontFamily,
                fontSize = (31f * font.scaleMultiplier.coerceIn(0.58f, 1.16f)).sp,
                letterSpacing = font.defaultLetterSpacing.em,
                fontFeatureSettings = "tnum",
                color = MaterialTheme.colorScheme.onBackground
            ),
            maxLines = 1,
            softWrap = false
        )

        IconButton(onClick = onToggleFavorite) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = stringResource(R.string.cd_font_favorite),
                tint = if (isFavorite) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun SpecimenGridCell(
    index: Int,
    font: ClockFontStyle,
    timeSample: String,
    isSelected: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer
            )
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .testTag("font_card_${font.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopStart)
                .padding(start = 14.dp, end = 2.dp, top = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onBackground)
                    )
                }
                Text(
                    text = index.toString().padStart(2, '0'),
                    style = NumericReadoutStyle.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = stringResource(R.string.cd_font_favorite),
                    tint = if (isFavorite) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        Text(
            text = timeSample,
            style = TextStyle(
                fontFamily = font.composeFontFamily,
                fontSize = (32f * font.scaleMultiplier.coerceIn(0.56f, 1.12f)).sp,
                letterSpacing = font.defaultLetterSpacing.em,
                fontFeatureSettings = "tnum",
                color = MaterialTheme.colorScheme.onBackground
            ),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            modifier = Modifier.align(Alignment.Center).padding(top = 6.dp, bottom = 10.dp)
        )

        Text(
            text = font.displayName,
            style = MaterialTheme.typography.labelSmall,
            color = if (isSelected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 14.dp, vertical = 12.dp)
        )
    }
}
