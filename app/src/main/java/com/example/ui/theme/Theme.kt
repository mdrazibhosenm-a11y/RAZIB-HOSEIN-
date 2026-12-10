package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = MidnightVoid,
    primaryContainer = CyanContainer,
    onPrimaryContainer = ElectricCyan,
    secondary = NeonMagenta,
    onSecondary = TextPrimary,
    secondaryContainer = MagentaContainer,
    onSecondaryContainer = NeonMagenta,
    tertiary = CrownGold,
    onTertiary = MidnightVoid,
    tertiaryContainer = GoldContainer,
    onTertiaryContainer = CrownGold,
    background = MidnightVoid,
    onBackground = TextPrimary,
    surface = CosmicNavy,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = MidnightVoid,
    surfaceContainerLow = CosmicNavy,
    surfaceContainer = ElevatedCard,
    surfaceContainerHigh = SurfaceHighlight,
    outline = OutlineSubtle,
    error = CrimsonAlert,
    onError = TextPrimary
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightSurface,
    primaryContainer = ElectricCyan.copy(alpha = 0.16f),
    onPrimaryContainer = LightPrimary,
    secondary = LightSecondary,
    onSecondary = LightSurface,
    tertiary = CrownGold,
    onTertiary = MidnightVoid,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightCard,
    onSurfaceVariant = LightTextSecondary,
    outline = OutlineSubtle.copy(alpha = 0.25f),
    error = CrimsonAlert,
    onError = LightSurface
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RazibPlaceTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
