package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ShadowDarkColorScheme = darkColorScheme(
    primary = MonarchViolet,
    onPrimary = TextIce,
    primaryContainer = ObsidianElevated,
    onPrimaryContainer = MonarchVioletBright,
    secondary = SystemCyan,
    onSecondary = ObsidianVoid,
    secondaryContainer = ObsidianSurface,
    onSecondaryContainer = SystemCyanBright,
    tertiary = ArcanePurple,
    onTertiary = TextIce,
    background = ObsidianVoid,
    onBackground = TextIce,
    surface = ObsidianNight,
    onSurface = TextIce,
    surfaceVariant = ObsidianSurface,
    onSurfaceVariant = TextSlate,
    outline = MonarchViolet,
    outlineVariant = ObsidianBorderDim,
    error = CrimsonGate,
    onError = TextIce,
    errorContainer = SovereignAmberContainer,
    onErrorContainer = SovereignAmber
)

val ShadowShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun ShadowSystemTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ShadowDarkColorScheme,
        typography = ShadowTypography,
        shapes = ShadowShapes,
        content = content
    )
}
