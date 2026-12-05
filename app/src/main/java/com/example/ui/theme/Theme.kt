package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ChillHubDarkColorScheme = darkColorScheme(
    primary = ChillCrimson,
    onPrimary = ChillWhite,
    primaryContainer = ChillCrimsonContainer,
    onPrimaryContainer = ChillWhite,
    secondary = ChillWhite,
    onSecondary = ChillBlack,
    secondaryContainer = ChillSurfaceHighest,
    onSecondaryContainer = ChillWhite,
    tertiary = ChillCrimsonDark,
    onTertiary = ChillWhite,
    background = ChillBlack,
    onBackground = ChillWhite,
    surface = ChillSurface,
    onSurface = ChillWhite,
    surfaceVariant = ChillSurfaceElevated,
    onSurfaceVariant = ChillMuted,
    surfaceContainerLowest = ChillBlack,
    surfaceContainerLow = ChillSurface,
    surfaceContainer = ChillSurfaceElevated,
    surfaceContainerHigh = ChillSurfaceHighest,
    outline = ChillOutline,
    outlineVariant = ChillOutline,
    error = ChillCrimson,
    onError = ChillWhite
)

val ChillHubShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ChillHubTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ChillHubDarkColorScheme,
        typography = ChillHubTypography,
        shapes = ChillHubShapes,
        content = content
    )
}
