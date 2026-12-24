package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ManaFormLightScheme = lightColorScheme(
    primary = ForestPrimary,
    onPrimary = ForestOnPrimary,
    primaryContainer = ForestPrimaryContainer,
    onPrimaryContainer = ForestOnPrimaryContainer,
    secondary = LeafSecondary,
    onSecondary = LeafOnSecondary,
    secondaryContainer = LeafSecondaryContainer,
    onSecondaryContainer = LeafOnSecondaryContainer,
    tertiary = HarvestTertiary,
    onTertiary = HarvestOnTertiary,
    tertiaryContainer = HarvestTertiaryContainer,
    onTertiaryContainer = HarvestOnTertiaryContainer,
    background = CanvasBackground,
    onBackground = CanvasOnBackground,
    surface = CardSurface,
    onSurface = CanvasOnBackground,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = SurfaceOnVariantLight,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = InputBackground,
    surfaceContainerHigh = CardTint,
    surfaceContainerHighest = Color(0xFFDCEEE0),
    outline = OutlineBotanical,
    outlineVariant = OutlineSubtle,
    error = ErrorClay,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
)

private val ManaFormDarkScheme = darkColorScheme(
    primary = DarkForestPrimary,
    onPrimary = DarkForestOnPrimary,
    primaryContainer = DarkForestPrimaryContainer,
    onPrimaryContainer = DarkForestOnPrimaryContainer,
    secondary = DarkLeafSecondary,
    onSecondary = DarkLeafOnSecondary,
    secondaryContainer = DarkLeafSecondaryContainer,
    onSecondaryContainer = DarkLeafOnSecondaryContainer,
    tertiary = DarkHarvestTertiary,
    onTertiary = DarkHarvestOnTertiary,
    tertiaryContainer = DarkHarvestTertiaryContainer,
    onTertiaryContainer = DarkHarvestOnTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnBackground,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF0A110C),
    surfaceContainerLow = DarkSurface,
    surfaceContainer = Color(0xFF1A281E),
    surfaceContainerHigh = Color(0xFF223226),
    surfaceContainerHighest = Color(0xFF2A3C2E),
    outline = DarkOutline,
    outlineVariant = DarkOutlineSubtle,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkError,
    onErrorContainer = DarkOnError,
)

val ManaFormShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ManaFormTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    // Use ManaForm's crisp high-contrast white & forest-green palette consistently
    val colorScheme = if (darkTheme) ManaFormDarkScheme else ManaFormLightScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ManaFormTypography,
        shapes = ManaFormShapes,
        content = content
    )
}
