package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MetroDashColorScheme = darkColorScheme(
    primary = MetroCyan,
    onPrimary = MidnightInk,
    primaryContainer = MidnightElevated,
    onPrimaryContainer = CrispWhite,
    secondary = MetroCoral,
    onSecondary = CrispWhite,
    secondaryContainer = MetroCoralDeep,
    onSecondaryContainer = CrispWhite,
    tertiary = MetroGold,
    onTertiary = MidnightInk,
    tertiaryContainer = MetroGoldDeep,
    onTertiaryContainer = MidnightInk,
    background = MidnightInk,
    onBackground = CrispWhite,
    surface = MidnightSurface,
    onSurface = CrispWhite,
    surfaceVariant = MidnightCard,
    onSurfaceVariant = MutedBlueGrey,
    error = DangerRed,
    onError = CrispWhite,
    outline = GlassBorder
)

private val MetroDashShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MetroDashTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MetroDashColorScheme,
        typography = Typography,
        shapes = MetroDashShapes,
        content = content
    )
}
