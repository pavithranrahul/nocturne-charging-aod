package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.data.ClockColorOption

val TrueOledBlack = Color(0xFF000000)
val ObsidianSurface = Color(0xFF0C0D10)
val ObsidianSurfaceHigh = Color(0xFF14161B)
val ObsidianOutline = Color(0xFF23262F)
val ObsidianOutlineSubtle = Color(0xFF191B22)

val AlabasterPrimary = Color(0xFFF4F4F6)
val SilverSecondary = Color(0xFF989CA6)
val MutedZinc = Color(0xFF636873)

val ChargingEmerald = Color(0xFF34D399)
val ChargingEmeraldContainer = Color(0xFF0B2920)
val ChargingEmeraldOnContainer = Color(0xFF6EE7B7)

val LowBatteryAmber = Color(0xFFF59E0B)
val CriticalBatteryCoral = Color(0xFFF87171)

// Bright OLED clock color tokens
val ClockCyanPulse = Color(0xFF22D3EE)
val ClockHotCoral = Color(0xFFFB7185)
val ClockSolarYellow = Color(0xFFFACC15)
val ClockTangerine = Color(0xFFFB923C)
val ClockNeonMagenta = Color(0xFFF472B6)
val ClockHyperViolet = Color(0xFFA78BFA)
val ClockLimeZing = Color(0xFFA3E635)
val ClockSkyGlow = Color(0xFF60A5FA)

// Warm, low-blue-light nocturnal crimson palette for dark-room Night Mode
val NightRedHours = Color(0xFFDC2626)
val NightRedMinutes = Color(0xFFB91C1C)
val NightRedSecondary = Color(0xFF991B1B)
val NightRedAccent = Color(0xFFEF4444)

fun ClockColorOption.toColor(): Color = when (this) {
    ClockColorOption.ALABASTER -> AlabasterPrimary
    ClockColorOption.CYAN_PULSE -> ClockCyanPulse
    ClockColorOption.HOT_CORAL -> ClockHotCoral
    ClockColorOption.ELECTRIC_MINT -> ChargingEmerald
    ClockColorOption.SOLAR_YELLOW -> ClockSolarYellow
    ClockColorOption.TANGERINE -> ClockTangerine
    ClockColorOption.NEON_MAGENTA -> ClockNeonMagenta
    ClockColorOption.HYPER_VIOLET -> ClockHyperViolet
    ClockColorOption.LIME_ZING -> ClockLimeZing
    ClockColorOption.SKY_GLOW -> ClockSkyGlow
}
