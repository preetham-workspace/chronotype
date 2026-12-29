package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ChronoDarkColorScheme = darkColorScheme(
    primary = SteelAccent,
    onPrimary = GraphiteCanvas,
    primaryContainer = GraphiteSelected,
    onPrimaryContainer = ChalkPrimary,
    secondary = ChalkPrimary,
    onSecondary = GraphiteCanvas,
    tertiary = SlateSecondary,
    onTertiary = GraphiteCanvas,
    background = GraphiteCanvas,
    onBackground = ChalkPrimary,
    surface = GraphiteChrome,
    onSurface = ChalkPrimary,
    surfaceVariant = GraphiteCard,
    onSurfaceVariant = SlateSecondary,
    surfaceContainerLowest = GraphiteCanvas,
    surfaceContainerLow = GraphiteChrome,
    surfaceContainer = GraphiteCard,
    surfaceContainerHigh = GraphiteSelected,
    surfaceContainerHighest = GraphiteTrackInactive,
    outline = GraphiteOutline,
    outlineVariant = GraphiteHairline,
    error = SteelAccent,
    onError = GraphiteCanvas
)

private val ChronoLightColorScheme = lightColorScheme(
    primary = MineralSteelAccent,
    onPrimary = MineralCard,
    primaryContainer = MineralSelected,
    onPrimaryContainer = InkPrimary,
    secondary = InkPrimary,
    onSecondary = MineralCard,
    tertiary = InkSecondary,
    onTertiary = MineralCard,
    background = MineralCanvas,
    onBackground = InkPrimary,
    surface = MineralChrome,
    onSurface = InkPrimary,
    surfaceVariant = MineralCard,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = MineralCard,
    surfaceContainerLow = MineralCanvas,
    surfaceContainer = MineralCard,
    surfaceContainerHigh = MineralSelected,
    surfaceContainerHighest = MineralTrackInactive,
    outline = MineralOutline,
    outlineVariant = MineralHairline,
    error = MineralSteelAccent,
    onError = MineralCard
)

private val ChronoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun ChronoTypeTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) ChronoDarkColorScheme else ChronoLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = ChronoTypography,
        shapes = ChronoShapes,
        content = content
    )
}
