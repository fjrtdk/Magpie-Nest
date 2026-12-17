package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val MagpieStudioColorScheme = darkColorScheme(
    primary = VoltPrimary,
    onPrimary = VoltInk,
    primaryContainer = VoltContainer,
    onPrimaryContainer = VoltBright,
    secondary = SignalAmber,
    onSecondary = VoltInk,
    secondaryContainer = SignalAmberContainer,
    onSecondaryContainer = SignalAmber,
    tertiary = SignalMint,
    onTertiary = VoltInk,
    tertiaryContainer = SignalMintContainer,
    onTertiaryContainer = SignalMint,
    error = SignalCoral,
    onError = Color.White,
    errorContainer = SignalCoralContainer,
    onErrorContainer = SignalCoral,
    background = CarbonBg,
    onBackground = InkPrimary,
    surface = CarbonSurface,
    onSurface = InkPrimary,
    surfaceVariant = CarbonSurfaceRaised,
    onSurfaceVariant = InkSecondary,
    outline = CarbonHairline,
    outlineVariant = CarbonHairlineStrong
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MagpieStudioColorScheme,
        typography = Typography,
        content = content
    )
}
