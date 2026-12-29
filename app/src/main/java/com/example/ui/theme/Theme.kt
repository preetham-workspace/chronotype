package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ChronoDarkColorScheme = darkColorScheme(
    primary = SignalVermilion,
    onPrimary = BoneWhite,
    primaryContainer = SignalVermilionContainer,
    onPrimaryContainer = SignalVermilion,
    secondary = BoneWhite,
    onSecondary = CarbonBlack,
    tertiary = NeutralGray,
    onTertiary = CarbonBlack,
    background = CarbonBlack,
    onBackground = BoneWhite,
    surface = CarbonBlack,
    onSurface = BoneWhite,
    surfaceVariant = CarbonSurface,
    onSurfaceVariant = NeutralGray,
    surfaceContainerLowest = CarbonBlack,
    surfaceContainerLow = CarbonSurface,
    surfaceContainer = CarbonSurface,
    surfaceContainerHigh = CarbonSurfaceHigh,
    surfaceContainerHighest = CarbonSurfaceHighest,
    outline = CarbonOutline,
    outlineVariant = CarbonHairline,
    error = SignalVermilion,
    onError = BoneWhite
)

private val ChronoLightColorScheme = lightColorScheme(
    primary = PaperVermilion,
    onPrimary = PaperWhite,
    primaryContainer = PaperVermilionContainer,
    onPrimaryContainer = PaperVermilion,
    secondary = JetInk,
    onSecondary = PaperWhite,
    tertiary = GraphiteMuted,
    onTertiary = PaperWhite,
    background = PaperCream,
    onBackground = JetInk,
    surface = PaperCream,
    onSurface = JetInk,
    surfaceVariant = PaperWhite,
    onSurfaceVariant = GraphiteMuted,
    surfaceContainerLowest = PaperWhite,
    surfaceContainerLow = PaperCream,
    surfaceContainer = PaperTint,
    surfaceContainerHigh = PaperTintHigh,
    surfaceContainerHighest = PaperOutline,
    outline = PaperOutline,
    outlineVariant = PaperHairline,
    error = PaperVermilion,
    onError = PaperWhite
)

private val ChronoShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp)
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
