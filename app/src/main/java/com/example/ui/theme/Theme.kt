package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = NeonMint,
    onPrimary = Color(0xFF002117),
    primaryContainer = NeonMintContainer,
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = SkyCyan,
    onSecondary = Color(0xFF001F2E),
    secondaryContainer = SkyCyanContainer,
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = Color(0xFFA5B4FC),
    onTertiary = Color(0xFF1E1B4B),
    background = ObsidianCanvas,
    onBackground = LightSlateText,
    surface = ObsidianSurface,
    onSurface = LightSlateText,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = MutedDarkText,
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = Color(0xFF23304A),
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF1F2B40),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = OfflineRedDarkContainer,
    onErrorContainer = Color(0xFFFECACA)
)

private val LightColorScheme = lightColorScheme(
    primary = ElectricTeal,
    onPrimary = Color.White,
    primaryContainer = ElectricTealContainer,
    onPrimaryContainer = OnElectricTealContainer,
    secondary = CobaltBlue,
    onSecondary = Color.White,
    secondaryContainer = CobaltContainer,
    onSecondaryContainer = OnCobaltContainer,
    tertiary = IndigoAccent,
    onTertiary = Color.White,
    tertiaryContainer = IndigoContainer,
    onTertiaryContainer = Color(0xFF1E1B4B),
    background = CoolCanvas,
    onBackground = SlateInk,
    surface = PureSurface,
    onSurface = SlateInk,
    surfaceVariant = SoftSlateContainer,
    onSurfaceVariant = MutedSlateText,
    surfaceContainerLowest = PureSurface,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = SoftSlateContainer,
    outline = SlateOutline,
    outlineVariant = SlateOutlineSubtle,
    error = OfflineRed,
    onError = Color.White,
    errorContainer = OfflineRedContainer,
    onErrorContainer = Color(0xFF7F1D1D)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DecideOfflineTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
