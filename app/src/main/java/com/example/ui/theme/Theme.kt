package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LargusDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = Color(0xFF0E2A3A),
    onPrimaryContainer = Color(0xFFA5F3FC),
    secondary = LuminousViolet,
    onSecondary = TextPrimary,
    secondaryContainer = Color(0xFF23163B),
    onSecondaryContainer = Color(0xFFE9D5FF),
    tertiary = NeonPink,
    onTertiary = TextPrimary,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianElevated,
    surfaceContainerHigh = ObsidianCard,
    outline = GlassBorder,
    outlineVariant = GlassBorderSubtle,
    error = RoseEnd,
    onError = ObsidianVoid
)

@Composable
fun LargusTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LargusDarkColorScheme,
        typography = Typography,
        content = content
    )
}
