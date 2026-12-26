package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorOutlineVariant = androidx.compose.ui.graphics.Color(0xFF1A243D)

private val SarfeDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = ObsidianBlack,
    primaryContainer = ElectricBlueContainer,
    onPrimaryContainer = OnElectricBlueContainer,
    secondary = NeonViolet,
    onSecondary = ObsidianBlack,
    secondaryContainer = VioletContainer,
    onSecondaryContainer = OnVioletContainer,
    tertiary = EmeraldOnline,
    onTertiary = ObsidianBlack,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = EmeraldOnline,
    background = ObsidianBlack,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = ObsidianSurfaceHigh,
    outline = ObsidianBorder,
    outlineVariant = ColorOutlineVariant,
    error = CoralStop,
    onError = ObsidianBlack,
    errorContainer = CoralContainer,
    onErrorContainer = CoralStop
)

val SarfeShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SarfeAITheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SarfeDarkColorScheme,
        typography = SarfeTypography,
        shapes = SarfeShapes,
        content = content
    )
}
