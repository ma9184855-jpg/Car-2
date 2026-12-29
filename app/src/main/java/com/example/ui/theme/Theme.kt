package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val MotorsportColorScheme = darkColorScheme(
    primary = SpeedAmber,
    onPrimary = ObsidianBg,
    primaryContainer = ObsidianCard,
    onPrimaryContainer = SpeedAmberGlow,
    secondary = NitroCyan,
    onSecondary = ObsidianBg,
    secondaryContainer = ObsidianSurface,
    onSecondaryContainer = NitroCyan,
    tertiary = ThrottleGreen,
    error = BrakeRed,
    background = ObsidianBg,
    onBackground = PureWhite,
    surface = ObsidianSurface,
    onSurface = PureWhite,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = MutedSlate,
    outline = ObsidianBorder
)

@Composable
fun InfiniteDriveTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MotorsportColorScheme,
        typography = Typography,
        content = content
    )
}
