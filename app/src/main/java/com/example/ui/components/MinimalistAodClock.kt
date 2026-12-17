package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AodPreferences
import com.example.data.BatteryState
import com.example.data.ClockColorOption
import com.example.data.ClockLayout
import com.example.data.ClockSnapshot
import com.example.data.WeatherCondition
import com.example.data.WeatherState
import com.example.ui.theme.BungeeFontFamily
import com.example.ui.theme.ChargingEmerald
import com.example.ui.theme.CriticalBatteryCoral
import com.example.ui.theme.LowBatteryAmber
import com.example.ui.theme.NightRedAccent
import com.example.ui.theme.NightRedHours
import com.example.ui.theme.NightRedMinutes
import com.example.ui.theme.NightRedSecondary
import com.example.ui.theme.RighteousFontFamily
import com.example.ui.theme.SyneFontFamily
import com.example.ui.theme.toColor
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private const val GOLDEN_ANGLE_RAD = 2.399963229728653
private const val GOLDEN_RATIO = 1.618033988749895

@Composable
fun MinimalistAodClock(
    clock: ClockSnapshot,
    battery: BatteryState,
    preferences: AodPreferences,
    modifier: Modifier = Modifier,
    weather: WeatherState = WeatherState(),
    isPreview: Boolean = false,
    rotationDegrees: Float = 0f,
    isNightRedActive: Boolean = false
) {
    val shiftStep = (clock.epochMinute % 720L).toDouble()
    val animatedRotation by animateFloatAsState(
        targetValue = rotationDegrees,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "aod_orientation_rotation"
    )

    val colorTransitionMs = if (isNightRedActive) 650 else 320
    val hoursColor by animateColorAsState(
        targetValue = if (isNightRedActive) NightRedHours else preferences.hoursColor.toColor(),
        animationSpec = tween(durationMillis = colorTransitionMs),
        label = "clock_hours_color"
    )
    val minutesColor by animateColorAsState(
        targetValue = if (isNightRedActive) NightRedMinutes else preferences.minutesColor.toColor(),
        animationSpec = tween(durationMillis = colorTransitionMs),
        label = "clock_minutes_color"
    )

    val baseLuminance = preferences.luminance.coerceIn(0.2f, 1.0f)
    val targetAlpha = if (isNightRedActive && !isPreview) {
        (baseLuminance * 0.68f).coerceIn(0.18f, 0.72f)
    } else {
        baseLuminance
    }
    val contentAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = 600),
        label = "aod_night_alpha"
    )

    val primaryColor by animateColorAsState(
        targetValue = if (isNightRedActive) NightRedHours else MaterialTheme.colorScheme.onBackground,
        animationSpec = tween(durationMillis = colorTransitionMs),
        label = "aod_primary_color"
    )
    val secondaryColor by animateColorAsState(
        targetValue = if (isNightRedActive) NightRedSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = colorTransitionMs),
        label = "aod_secondary_color"
    )
    val isBothWhite = preferences.hoursColor == ClockColorOption.ALABASTER &&
        preferences.minutesColor == ClockColorOption.ALABASTER

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag(if (isPreview) "aod_preview_canvas" else "aod_fullscreen_canvas"),
        contentAlignment = Alignment.Center
    ) {
        val isQuarterTurn = abs(rotationDegrees) % 180f == 90f
        val effectiveWidth = if (isQuarterTurn) maxHeight else maxWidth
        val effectiveHeight = if (isQuarterTurn) maxWidth else maxHeight
        val isLandscape = effectiveWidth > effectiveHeight

        // Golden-angle Lissajous drift spreads pixel wear uniformly across a 12-hour cycle
        // while animating only on minute ticks so LTPO OLED panels drop refresh rate while idle.
        val maxShiftX = if (isLandscape) 10.0 else 8.0
        val maxShiftY = if (isLandscape) 6.0 else 14.0

        val shiftX by animateDpAsState(
            targetValue = if (preferences.burnInProtection && !isPreview) {
                (sin(shiftStep * GOLDEN_ANGLE_RAD) * maxShiftX).dp
            } else {
                0.dp
            },
            animationSpec = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            label = "burn_in_shift_x"
        )
        val shiftY by animateDpAsState(
            targetValue = if (preferences.burnInProtection && !isPreview) {
                (cos(shiftStep * GOLDEN_ANGLE_RAD * GOLDEN_RATIO) * maxShiftY).dp
            } else {
                0.dp
            },
            animationSpec = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            label = "burn_in_shift_y"
        )

        val showChargePulse = battery.isCharging && preferences.showChargingIndicator
        val allowContinuousPulse = showChargePulse && (!preferences.lowPowerDisplay || isPreview)
        val colonColor = when {
            isNightRedActive -> NightRedSecondary
            showChargePulse && isBothWhite -> ChargingEmerald
            else -> primaryColor.copy(alpha = 0.78f)
        }
        val weatherTempText = if (preferences.showWeather) {
            weather.formattedTemperature(preferences.useFahrenheit)
        } else {
            null
        }
        val weatherCondition = if (preferences.showWeather) weather.condition else null

        Column(
            modifier = Modifier
                .requiredSize(width = effectiveWidth, height = effectiveHeight)
                .graphicsLayer { rotationZ = animatedRotation }
                .padding(
                    top = if (isPreview) 8.dp else 18.dp,
                    bottom = if (isPreview) 40.dp else 18.dp,
                    start = if (isPreview) 10.dp else 20.dp,
                    end = if (isPreview) 10.dp else 20.dp
                )
                .offset(x = shiftX, y = shiftY)
                .alpha(contentAlpha),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Dedicated flexible clock zone (~75% of screen) so battery & weather readout below is never clipped
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                if (isLandscape) {
                    GiantLandscapeClock(
                        clock = clock,
                        layout = preferences.clockLayout,
                        use24Hour = preferences.use24Hour,
                        animatePulse = allowContinuousPulse,
                        availableWidth = maxWidth,
                        availableHeight = maxHeight,
                        hoursColor = hoursColor,
                        minutesColor = minutesColor,
                        colonColor = colonColor
                    )
                } else {
                    GiantPortraitClock(
                        clock = clock,
                        layout = preferences.clockLayout,
                        use24Hour = preferences.use24Hour,
                        availableWidth = maxWidth,
                        availableHeight = maxHeight,
                        hoursColor = hoursColor,
                        minutesColor = minutesColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (isPreview) 4.dp else 8.dp))

            BoldBatteryReadout(
                battery = battery,
                amPmLabel = if (preferences.use24Hour) null else clock.amPm,
                weatherCondition = weatherCondition,
                weatherTempText = weatherTempText,
                weatherIsLoading = preferences.showWeather && weather.isLoading && !weather.isAvailable,
                showChargingIndicator = preferences.showChargingIndicator,
                animatePulse = allowContinuousPulse,
                isNightRedActive = isNightRedActive,
                isPreview = isPreview,
                isLandscape = isLandscape,
                primaryColor = primaryColor,
                secondaryColor = secondaryColor,
                idleAccentColor = minutesColor
            )
        }
    }
}

@Composable
private fun GiantPortraitClock(
    clock: ClockSnapshot,
    layout: ClockLayout,
    use24Hour: Boolean,
    availableWidth: Dp,
    availableHeight: Dp,
    hoursColor: Color,
    minutesColor: Color
) {
    val fontFamily = layout.fontFamily()
    val fontWeight = layout.fontWeight()
    val widthFactor = when (layout) {
        ClockLayout.MINIMAL -> 0.74f
        ClockLayout.STACKED -> 0.60f
        ClockLayout.FINE -> 0.62f
    }
    val heightFactor = when (layout) {
        ClockLayout.MINIMAL -> 0.42f
        ClockLayout.STACKED -> 0.40f
        ClockLayout.FINE -> 0.38f
    }
    val lineHeightRatio = when (layout) {
        ClockLayout.MINIMAL -> 0.88f
        ClockLayout.STACKED -> 0.90f
        ClockLayout.FINE -> 0.92f
    }

    val digitSizeDp = min(availableWidth * widthFactor, availableHeight * heightFactor)
    val digitFontSize = digitSizeDp.toUnscaledSp()
    val digitLineHeight = (digitSizeDp * lineHeightRatio).toUnscaledSp()
    val staggerOffset = if (layout == ClockLayout.STACKED) (digitSizeDp * 0.06f) else 0.dp
    val letterSpacing = when (layout) {
        ClockLayout.MINIMAL -> (digitSizeDp * -0.025f).toUnscaledSp()
        ClockLayout.STACKED -> 0.sp
        ClockLayout.FINE -> (digitSizeDp * -0.03f).toUnscaledSp()
    }

    val digitStyle = TextStyle(
        fontFamily = fontFamily,
        fontWeight = fontWeight,
        fontSize = digitFontSize,
        lineHeight = digitLineHeight,
        letterSpacing = letterSpacing,
        fontFeatureSettings = "tnum",
        platformStyle = PlatformTextStyle(includeFontPadding = false),
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.Both
        )
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.testTag("aod_clock_time")
    ) {
        Text(
            text = clock.formattedHours(use24Hour).padStart(2, '0'),
            style = digitStyle,
            color = hoursColor,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.Center,
            modifier = Modifier.offset(x = -staggerOffset)
        )
        Text(
            text = clock.formattedMinutes(),
            style = digitStyle,
            color = minutesColor,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.Center,
            modifier = Modifier.offset(x = staggerOffset)
        )
    }
}

@Composable
private fun GiantLandscapeClock(
    clock: ClockSnapshot,
    layout: ClockLayout,
    use24Hour: Boolean,
    animatePulse: Boolean,
    availableWidth: Dp,
    availableHeight: Dp,
    hoursColor: Color,
    minutesColor: Color,
    colonColor: Color
) {
    val fontFamily = layout.fontFamily()
    val fontWeight = layout.fontWeight()
    val colonAlpha = rememberChargingPulseAlpha(enabled = animatePulse)

    val hoursText = clock.formattedHours(use24Hour)
    val charCountFactor = if (hoursText.length == 1) 1.12f else 1.0f

    val widthFactor = when (layout) {
        ClockLayout.MINIMAL -> 0.31f * charCountFactor
        ClockLayout.STACKED -> 0.26f * charCountFactor
        ClockLayout.FINE -> 0.27f * charCountFactor
    }
    // Sized against the dedicated weight(1f) clock zone so tall ascenders/descenders never clip
    val heightFactor = when (layout) {
        ClockLayout.MINIMAL -> 0.80f
        ClockLayout.STACKED -> 0.74f
        ClockLayout.FINE -> 0.70f
    }

    val digitSizeDp = min(availableWidth * widthFactor, availableHeight * heightFactor)
    val digitFontSize = digitSizeDp.toUnscaledSp()
    val digitLineHeight = (digitSizeDp * 1.02f).toUnscaledSp()
    val colonFontSize = (digitSizeDp * 0.82f).toUnscaledSp()
    val letterSpacing = when (layout) {
        ClockLayout.MINIMAL -> (digitSizeDp * -0.02f).toUnscaledSp()
        ClockLayout.STACKED -> 0.sp
        ClockLayout.FINE -> (digitSizeDp * -0.025f).toUnscaledSp()
    }

    val digitStyle = TextStyle(
        fontFamily = fontFamily,
        fontWeight = fontWeight,
        fontSize = digitFontSize,
        lineHeight = digitLineHeight,
        letterSpacing = letterSpacing,
        fontFeatureSettings = "tnum",
        platformStyle = PlatformTextStyle(includeFontPadding = false),
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.Both
        )
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier.testTag("aod_clock_time")
    ) {
        Text(
            text = hoursText,
            style = digitStyle,
            color = hoursColor,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = ":",
            style = digitStyle.copy(fontSize = colonFontSize),
            color = colonColor.copy(alpha = colonAlpha),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .padding(horizontal = digitSizeDp * 0.02f)
                .offset(y = -(digitSizeDp * 0.05f))
        )
        Text(
            text = clock.formattedMinutes(),
            style = digitStyle,
            color = minutesColor,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun BoldBatteryReadout(
    battery: BatteryState,
    amPmLabel: String?,
    weatherCondition: WeatherCondition?,
    weatherTempText: String?,
    weatherIsLoading: Boolean,
    showChargingIndicator: Boolean,
    animatePulse: Boolean,
    isNightRedActive: Boolean,
    isPreview: Boolean,
    isLandscape: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    idleAccentColor: Color
) {
    val scale = when {
        isPreview -> 0.65f
        isLandscape -> 0.90f
        else -> 1.05f
    }

    val accentColor = when {
        isNightRedActive -> NightRedAccent
        battery.isCharging -> ChargingEmerald
        battery.percentage <= 15 -> CriticalBatteryCoral
        battery.percentage <= 25 -> LowBatteryAmber
        else -> idleAccentColor
    }

    val pulseAlpha = rememberChargingPulseAlpha(enabled = animatePulse)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.testTag("aod_battery_readout")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (battery.isCharging && showChargingIndicator) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = stringResource(R.string.cd_charging_icon),
                    tint = accentColor.copy(alpha = pulseAlpha),
                    modifier = Modifier.size((24 * scale).dp)
                )
                Spacer(modifier = Modifier.width((4 * scale).dp))
            }
            Text(
                text = "${battery.percentage}%",
                style = TextStyle(
                    fontFamily = RighteousFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (26 * scale).sp,
                    letterSpacing = (1.2f * scale).sp,
                    fontFeatureSettings = "tnum",
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = if (battery.isCharging && showChargingIndicator) {
                    primaryColor
                } else {
                    secondaryColor
                }
            )
            if (amPmLabel != null) {
                Spacer(modifier = Modifier.width((12 * scale).dp))
                Text(
                    text = amPmLabel,
                    style = TextStyle(
                        fontFamily = RighteousFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (18 * scale).sp,
                        letterSpacing = (1.8f * scale).sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = secondaryColor.copy(alpha = 0.85f)
                )
            }
            if (weatherCondition != null && weatherTempText != null) {
                Spacer(modifier = Modifier.width((12 * scale).dp))
                Text(
                    text = "·",
                    style = TextStyle(
                        fontFamily = RighteousFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (20 * scale).sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = secondaryColor.copy(alpha = 0.45f)
                )
                Spacer(modifier = Modifier.width((10 * scale).dp))
                Icon(
                    imageVector = weatherCondition.icon(),
                    contentDescription = stringResource(R.string.cd_weather_icon),
                    tint = if (isNightRedActive) {
                        NightRedSecondary
                    } else {
                        primaryColor.copy(alpha = 0.82f)
                    },
                    modifier = Modifier.size((21 * scale).dp)
                )
                Spacer(modifier = Modifier.width((4 * scale).dp))
                Text(
                    text = weatherTempText,
                    style = TextStyle(
                        fontFamily = RighteousFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (24 * scale).sp,
                        letterSpacing = (0.8f * scale).sp,
                        fontFeatureSettings = "tnum",
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = if (isNightRedActive) {
                        NightRedHours
                    } else {
                        primaryColor.copy(alpha = 0.86f)
                    },
                    modifier = Modifier.testTag("aod_weather_readout")
                )
            } else if (weatherIsLoading) {
                Spacer(modifier = Modifier.width((12 * scale).dp))
                Text(
                    text = "·",
                    style = TextStyle(
                        fontFamily = RighteousFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (20 * scale).sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = secondaryColor.copy(alpha = 0.35f)
                )
                Spacer(modifier = Modifier.width((10 * scale).dp))
                Icon(
                    imageVector = Icons.Rounded.CloudQueue,
                    contentDescription = stringResource(R.string.cd_weather_icon),
                    tint = secondaryColor.copy(alpha = 0.45f),
                    modifier = Modifier.size((20 * scale).dp)
                )
                Spacer(modifier = Modifier.width((4 * scale).dp))
                Text(
                    text = "--°",
                    style = TextStyle(
                        fontFamily = RighteousFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (22 * scale).sp,
                        fontFeatureSettings = "tnum",
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = secondaryColor.copy(alpha = 0.45f),
                    modifier = Modifier.testTag("aod_weather_loading")
                )
            }
        }

        Spacer(modifier = Modifier.height((8 * scale).dp))

        val progress = (battery.percentage.coerceIn(0, 100)) / 100f
        val barWidth = (104 * scale).dp
        val barHeight = (5f * scale).dp
        val trackColor = secondaryColor.copy(alpha = 0.24f)
        val fillColor = if (battery.isCharging && showChargingIndicator) {
            accentColor.copy(alpha = 0.92f)
        } else {
            accentColor.copy(alpha = 0.72f)
        }

        Canvas(
            modifier = Modifier
                .width(barWidth)
                .height(barHeight)
        ) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(
                color = trackColor,
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = radius
            )
            if (progress > 0f) {
                drawRoundRect(
                    color = fillColor,
                    topLeft = Offset.Zero,
                    size = Size(width = size.width * progress, height = size.height),
                    cornerRadius = radius
                )
            }
        }
    }
}

private fun WeatherCondition.icon(): ImageVector = when (this) {
    WeatherCondition.CLEAR_DAY -> Icons.Rounded.WbSunny
    WeatherCondition.CLEAR_NIGHT -> Icons.Rounded.NightsStay
    WeatherCondition.PARTLY_CLOUDY -> Icons.Rounded.WbCloudy
    WeatherCondition.CLOUDY -> Icons.Rounded.Cloud
    WeatherCondition.FOG -> Icons.Rounded.CloudQueue
    WeatherCondition.DRIZZLE -> Icons.Rounded.WaterDrop
    WeatherCondition.RAIN -> Icons.Rounded.WaterDrop
    WeatherCondition.SNOW -> Icons.Rounded.AcUnit
    WeatherCondition.THUNDERSTORM -> Icons.Rounded.Thunderstorm
}

private fun ClockLayout.fontFamily(): FontFamily = when (this) {
    ClockLayout.MINIMAL -> RighteousFontFamily
    ClockLayout.STACKED -> BungeeFontFamily
    ClockLayout.FINE -> SyneFontFamily
}

private fun ClockLayout.fontWeight(): FontWeight = when (this) {
    ClockLayout.MINIMAL -> FontWeight.Bold
    ClockLayout.STACKED -> FontWeight.Bold
    ClockLayout.FINE -> FontWeight.ExtraBold
}

@Composable
private fun Dp.toUnscaledSp(): TextUnit {
    val density = LocalDensity.current
    return (this.value / density.fontScale).sp
}

@Composable
private fun rememberChargingPulseAlpha(enabled: Boolean): Float {
    if (!enabled) return 1.0f
    val infiniteTransition = rememberInfiniteTransition(label = "charging_pulse")
    val animated by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    return animated
}
