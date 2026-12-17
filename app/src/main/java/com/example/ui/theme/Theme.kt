package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val NocturneColorScheme = darkColorScheme(
    primary = AlabasterPrimary,
    onPrimary = TrueOledBlack,
    primaryContainer = ObsidianSurfaceHigh,
    onPrimaryContainer = AlabasterPrimary,
    secondary = ChargingEmerald,
    onSecondary = TrueOledBlack,
    secondaryContainer = ChargingEmeraldContainer,
    onSecondaryContainer = ChargingEmeraldOnContainer,
    tertiary = SilverSecondary,
    onTertiary = TrueOledBlack,
    background = TrueOledBlack,
    onBackground = AlabasterPrimary,
    surface = ObsidianSurface,
    onSurface = AlabasterPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = SilverSecondary,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle,
    error = CriticalBatteryCoral,
    onError = TrueOledBlack
)

private val NocturneShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NocturneColorScheme,
        typography = Typography,
        shapes = NocturneShapes,
        content = content
    )
}
