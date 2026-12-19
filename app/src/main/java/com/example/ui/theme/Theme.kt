package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ArenaDarkColorScheme = darkColorScheme(
    primary = LaserCyan,
    onPrimary = ArenaVoid,
    primaryContainer = ColorDefaults.PrimaryContainer,
    onPrimaryContainer = LaserCyan,
    secondary = PlasmaCoral,
    onSecondary = TextPrimary,
    secondaryContainer = PlasmaCoralDark,
    onSecondaryContainer = PlasmaCoral,
    tertiary = VoltLime,
    onTertiary = ArenaVoid,
    background = ArenaVoid,
    onBackground = TextPrimary,
    surface = ArenaSurface,
    onSurface = TextPrimary,
    surfaceVariant = ArenaCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ArenaVoid,
    surfaceContainerLow = ArenaDeep,
    surfaceContainer = ArenaSurface,
    surfaceContainerHigh = ArenaCard,
    surfaceContainerHighest = ArenaCardHigh,
    outline = ArenaOutline,
    outlineVariant = ArenaOutline.copy(alpha = 0.55f),
    error = PlasmaCoral,
    onError = TextPrimary,
)

private object ColorDefaults {
    val PrimaryContainer = androidx.compose.ui.graphics.Color(0xFF0A3347)
}

private val ArenaShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun LaserArenaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ArenaDarkColorScheme,
        typography = AppTypography,
        shapes = ArenaShapes,
        content = content,
    )
}
