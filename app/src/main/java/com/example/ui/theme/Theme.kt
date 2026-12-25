package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ApexDarkColorScheme = darkColorScheme(
    primary = RacingCrimson,
    onPrimary = Color.White,
    primaryContainer = DangerSurface,
    onPrimaryContainer = Color(0xFFFFB4AB),
    secondary = TachAmber,
    onSecondary = AsphaltObsidian,
    secondaryContainer = AmberSurface,
    onSecondaryContainer = TachAmberSoft,
    tertiary = ApexEmerald,
    onTertiary = AsphaltObsidian,
    tertiaryContainer = EmeraldSurface,
    onTertiaryContainer = ApexEmerald,
    background = AsphaltObsidian,
    onBackground = ClusterWhite,
    surface = CockpitSlate,
    onSurface = ClusterWhite,
    surfaceVariant = CarbonPanel,
    onSurfaceVariant = ClusterMuted,
    surfaceContainerLowest = AsphaltObsidian,
    surfaceContainerLow = CockpitSlate,
    surfaceContainer = CarbonPanel,
    surfaceContainerHigh = BrushedTrim,
    surfaceContainerHighest = Color(0xFF2D394F),
    outline = GaugeBorder,
    outlineVariant = Color(0xFF222B3B),
    error = RacingCrimson,
    onError = Color.White
)

private val ApexShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ApexDriveTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ApexDarkColorScheme,
        typography = AppTypography,
        shapes = ApexShapes,
        content = content
    )
}
