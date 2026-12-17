package com.example.ui

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BatteryState
import com.example.data.ChargingSource
import com.example.data.ClockColorOption
import com.example.data.ClockLayout
import com.example.data.WeatherMonitor
import com.example.ui.components.ClockColorPickerSection
import com.example.ui.components.LockScreenSetupCard
import com.example.ui.components.MinimalistAodClock
import com.example.ui.theme.ChargingEmerald
import com.example.ui.theme.NightRedAccent
import com.example.ui.theme.NightRedHours
import com.example.util.DisplayRefreshOptimizer
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun SetupScreen(
    state: AodUiState,
    onEnterAod: () -> Unit,
    onUse24HourChange: (Boolean) -> Unit,
    onClockLayoutChange: (ClockLayout) -> Unit,
    onHoursColorChange: (ClockColorOption) -> Unit,
    onMinutesColorChange: (ClockColorOption) -> Unit,
    onClockColorsPresetSelected: (ClockColorOption, ClockColorOption) -> Unit,
    onLuminanceChange: (Float) -> Unit,
    onBurnInProtectionChange: (Boolean) -> Unit,
    onShowChargingIndicatorChange: (Boolean) -> Unit,
    onAutoShowWhenChargingChange: (Boolean) -> Unit,
    onAutoRotateChange: (Boolean) -> Unit,
    onLowPowerDisplayChange: (Boolean) -> Unit,
    onAutoNightRedModeChange: (Boolean) -> Unit,
    onLockScreenMonitorEnabledChange: (Boolean) -> Unit,
    onShowWeatherChange: (Boolean) -> Unit,
    onUseFahrenheitChange: (Boolean) -> Unit,
    onRefreshWeather: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val unavailableMessage = stringResource(R.string.screen_saver_unavailable_message)
    var previewNightRed by rememberSaveable { mutableStateOf(false) }

    val handleHoursColorChange: (ClockColorOption) -> Unit = { color ->
        previewNightRed = false
        onHoursColorChange(color)
    }
    val handleMinutesColorChange: (ClockColorOption) -> Unit = { color ->
        previewNightRed = false
        onMinutesColorChange(color)
    }
    val handleClockColorsPreset: (ClockColorOption, ClockColorOption) -> Unit = { h, m ->
        previewNightRed = false
        onClockColorsPresetSelected(h, m)
    }

    val openScreenSaverSettings: () -> Unit = {
        val dreamIntent = Intent(Settings.ACTION_DREAM_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            context.startActivity(dreamIntent)
            true
        }.getOrElse {
            runCatching {
                val displayIntent = Intent(Settings.ACTION_DISPLAY_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(displayIntent)
                true
            }.getOrDefault(false)
        }
        if (!launched) {
            scope.launch {
                snackbarHostState.showSnackbar(unavailableMessage)
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isExpanded = maxWidth >= 720.dp

            if (isExpanded) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp, vertical = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.46f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        HeaderBar(battery = state.battery)
                        LivePreviewCard(
                            state = state,
                            previewNightRed = previewNightRed,
                            onTogglePreviewNightRed = { previewNightRed = !previewNightRed },
                            onEnterAod = onEnterAod,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                        EnterAodButton(onEnterAod = onEnterAod)
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(0.54f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        item {
                            LockScreenSetupCard(
                                lockScreenMonitorEnabled = state.preferences.lockScreenMonitorEnabled,
                                onLockScreenMonitorEnabledChange = onLockScreenMonitorEnabledChange,
                                onOpenScreenSaverSettings = openScreenSaverSettings,
                                onShowMessage = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            )
                        }
                        item {
                            DisplayPreferencesCard(
                                state = state,
                                onUse24HourChange = onUse24HourChange,
                                onClockLayoutChange = onClockLayoutChange,
                                onHoursColorChange = handleHoursColorChange,
                                onMinutesColorChange = handleMinutesColorChange,
                                onClockColorsPresetSelected = handleClockColorsPreset,
                                onLuminanceChange = onLuminanceChange,
                                onBurnInProtectionChange = onBurnInProtectionChange,
                                onShowChargingIndicatorChange = onShowChargingIndicatorChange,
                                onAutoShowWhenChargingChange = onAutoShowWhenChargingChange,
                                onAutoRotateChange = onAutoRotateChange,
                                onLowPowerDisplayChange = onLowPowerDisplayChange,
                                onAutoNightRedModeChange = onAutoNightRedModeChange,
                                onShowWeatherChange = onShowWeatherChange,
                                onUseFahrenheitChange = onUseFahrenheitChange,
                                onRefreshWeather = onRefreshWeather
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 600.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        item {
                            HeaderBar(battery = state.battery)
                        }
                        item {
                            LivePreviewCard(
                                state = state,
                                previewNightRed = previewNightRed,
                                onTogglePreviewNightRed = { previewNightRed = !previewNightRed },
                                onEnterAod = onEnterAod,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(252.dp)
                            )
                        }
                        item {
                            EnterAodButton(onEnterAod = onEnterAod)
                        }
                        item {
                            LockScreenSetupCard(
                                lockScreenMonitorEnabled = state.preferences.lockScreenMonitorEnabled,
                                onLockScreenMonitorEnabledChange = onLockScreenMonitorEnabledChange,
                                onOpenScreenSaverSettings = openScreenSaverSettings,
                                onShowMessage = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            )
                        }
                        item {
                            DisplayPreferencesCard(
                                state = state,
                                onUse24HourChange = onUse24HourChange,
                                onClockLayoutChange = onClockLayoutChange,
                                onHoursColorChange = handleHoursColorChange,
                                onMinutesColorChange = handleMinutesColorChange,
                                onClockColorsPresetSelected = handleClockColorsPreset,
                                onLuminanceChange = onLuminanceChange,
                                onBurnInProtectionChange = onBurnInProtectionChange,
                                onShowChargingIndicatorChange = onShowChargingIndicatorChange,
                                onAutoShowWhenChargingChange = onAutoShowWhenChargingChange,
                                onAutoRotateChange = onAutoRotateChange,
                                onLowPowerDisplayChange = onLowPowerDisplayChange,
                                onAutoNightRedModeChange = onAutoNightRedModeChange,
                                onShowWeatherChange = onShowWeatherChange,
                                onUseFahrenheitChange = onUseFahrenheitChange,
                                onRefreshWeather = onRefreshWeather
                            )
                        }
                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderBar(
    battery: BatteryState,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.header_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        BatteryStatusBadge(battery = battery)
    }
}

@Composable
private fun BatteryStatusBadge(
    battery: BatteryState
) {
    val statusText = when {
        battery.isFull && battery.isCharging -> stringResource(R.string.status_charged_full)
        battery.isCharging -> when (battery.source) {
            ChargingSource.AC -> stringResource(R.string.status_charging_ac)
            ChargingSource.USB -> stringResource(R.string.status_charging_usb)
            ChargingSource.WIRELESS -> stringResource(R.string.status_charging_wireless)
            else -> stringResource(R.string.status_charging_generic)
        }

        else -> stringResource(R.string.status_on_battery)
    }

    val containerColor = if (battery.isCharging) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    val contentColor = if (battery.isCharging) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val borderColor = if (battery.isCharging) {
        ChargingEmerald.copy(alpha = 0.35f)
    } else {
        MaterialTheme.colorScheme.outline
    }

    Surface(
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.testTag("battery_status_badge")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (battery.isCharging) Icons.Rounded.Bolt else Icons.Outlined.BatteryStd,
                contentDescription = stringResource(R.string.cd_battery_icon),
                tint = if (battery.isCharging) ChargingEmerald else contentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "$statusText · ${battery.percentage}%",
                style = MaterialTheme.typography.labelSmall,
                color = contentColor
            )
        }
    }
}

@Composable
private fun LivePreviewCard(
    state: AodUiState,
    previewNightRed: Boolean,
    onTogglePreviewNightRed: () -> Unit,
    onEnterAod: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewDescription = stringResource(R.string.cd_preview_card)
    val nightToggleDescription = stringResource(R.string.cd_preview_night_toggle)
    val rimBrush = Brush.verticalGradient(
        colors = listOf(
            if (previewNightRed) NightRedHours.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.9f),
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    )

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, rimBrush),
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            MinimalistAodClock(
                clock = state.clock,
                battery = state.battery,
                preferences = state.preferences,
                weather = state.weather,
                isPreview = true,
                isNightRedActive = previewNightRed,
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(onClick = onEnterAod)
                    .semantics { contentDescription = previewDescription }
                    .testTag("preview_aod_card")
            )

            // Dedicated Night mode preview toggle in top-right (48dp touch target)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 8.dp)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(
                        role = Role.Switch,
                        onClick = onTogglePreviewNightRed
                    )
                    .semantics {
                        contentDescription = nightToggleDescription
                        stateDescription = if (previewNightRed) "On" else "Off"
                    }
                    .testTag("toggle_preview_night_mode"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (previewNightRed) {
                        NightRedHours.copy(alpha = 0.22f)
                    } else {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (previewNightRed) {
                            NightRedAccent.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.outline
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = null,
                            tint = if (previewNightRed) {
                                NightRedAccent
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.preview_night_toggle),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (previewNightRed) {
                                NightRedAccent
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.75f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Fullscreen,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = stringResource(R.string.preview_tap_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EnterAodButton(
    onEnterAod: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onEnterAod,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .testTag("launch_aod_button")
    ) {
        Icon(
            imageVector = Icons.Rounded.NightlightRound,
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = stringResource(R.string.action_launch_aod),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
        )
    }
}

@Composable
private fun DisplayPreferencesCard(
    state: AodUiState,
    onUse24HourChange: (Boolean) -> Unit,
    onClockLayoutChange: (ClockLayout) -> Unit,
    onHoursColorChange: (ClockColorOption) -> Unit,
    onMinutesColorChange: (ClockColorOption) -> Unit,
    onClockColorsPresetSelected: (ClockColorOption, ClockColorOption) -> Unit,
    onLuminanceChange: (Float) -> Unit,
    onBurnInProtectionChange: (Boolean) -> Unit,
    onShowChargingIndicatorChange: (Boolean) -> Unit,
    onAutoShowWhenChargingChange: (Boolean) -> Unit,
    onAutoRotateChange: (Boolean) -> Unit,
    onLowPowerDisplayChange: (Boolean) -> Unit,
    onAutoNightRedModeChange: (Boolean) -> Unit,
    onShowWeatherChange: (Boolean) -> Unit,
    onUseFahrenheitChange: (Boolean) -> Unit,
    onRefreshWeather: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = state.preferences
    val ambient = state.ambientLight
    val weather = state.weather
    val view = LocalView.current
    val refreshCaps = remember(view.display) {
        DisplayRefreshOptimizer.inspectCapabilities(view.display)
    }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        onShowWeatherChange(true)
        onRefreshWeather()
    }
    val lowPowerSubtitle = if (refreshCaps.hasMultipleRates) {
        stringResource(R.string.pref_low_power_subtitle_range, refreshCaps.maxHz, refreshCaps.minHz)
    } else {
        stringResource(R.string.pref_low_power_subtitle_generic)
    }
    val nightRedSubtitle = when {
        !ambient.hasLightSensor -> stringResource(R.string.pref_night_red_subtitle_no_sensor)
        ambient.lux != null && state.isNightRedActive ->
            stringResource(R.string.pref_night_red_subtitle_dark, ambient.lux.roundToInt())
        ambient.lux != null ->
            stringResource(R.string.pref_night_red_subtitle_bright, ambient.lux.roundToInt())
        else -> stringResource(R.string.pref_night_red_subtitle_generic)
    }
    val liveWeatherText = weather.formattedTemperatureWithUnit(prefs.useFahrenheit)
    val weatherSubtitle = when {
        !prefs.showWeather -> stringResource(R.string.pref_weather_subtitle_idle)
        weather.isLoading && !weather.isAvailable -> stringResource(R.string.pref_weather_subtitle_loading)
        liveWeatherText != null -> stringResource(R.string.pref_weather_subtitle_live, liveWeatherText)
        weather.hasError -> stringResource(R.string.pref_weather_subtitle_unavailable)
        else -> stringResource(R.string.pref_weather_subtitle_loading)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.section_display_style).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                // Clock layout selector
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.pref_clock_layout_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LayoutOptionChip(
                            label = stringResource(R.string.layout_minimal),
                            selected = prefs.clockLayout == ClockLayout.MINIMAL,
                            onClick = { onClockLayoutChange(ClockLayout.MINIMAL) },
                            tag = "layout_chip_minimal",
                            modifier = Modifier.weight(1f)
                        )
                        LayoutOptionChip(
                            label = stringResource(R.string.layout_stacked),
                            selected = prefs.clockLayout == ClockLayout.STACKED,
                            onClick = { onClockLayoutChange(ClockLayout.STACKED) },
                            tag = "layout_chip_stacked",
                            modifier = Modifier.weight(1f)
                        )
                        LayoutOptionChip(
                            label = stringResource(R.string.layout_fine),
                            selected = prefs.clockLayout == ClockLayout.FINE,
                            onClick = { onClockLayoutChange(ClockLayout.FINE) },
                            tag = "layout_chip_fine",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                PreferenceDivider()

                ClockColorPickerSection(
                    selectedHoursColor = prefs.hoursColor,
                    selectedMinutesColor = prefs.minutesColor,
                    onHoursColorSelected = onHoursColorChange,
                    onMinutesColorSelected = onMinutesColorChange,
                    onPresetSelected = onClockColorsPresetSelected
                )

                PreferenceDivider()

                // Luminance slider
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.pref_luminance_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${(prefs.luminance * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Slider(
                        value = prefs.luminance,
                        onValueChange = onLuminanceChange,
                        valueRange = 0.2f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("luminance_slider")
                    )
                }

                PreferenceDivider()

                PreferenceSwitchRow(
                    title = stringResource(R.string.pref_night_red_title),
                    subtitle = nightRedSubtitle,
                    checked = prefs.autoNightRedMode,
                    onCheckedChange = onAutoNightRedModeChange,
                    testTag = "toggle_night_red_mode"
                )

                PreferenceDivider()

                PreferenceSwitchRow(
                    title = stringResource(R.string.pref_low_power_title),
                    subtitle = lowPowerSubtitle,
                    checked = prefs.lowPowerDisplay,
                    onCheckedChange = onLowPowerDisplayChange,
                    testTag = "toggle_low_power_display"
                )

                PreferenceDivider()

                PreferenceSwitchRow(
                    title = stringResource(R.string.pref_auto_rotate_title),
                    subtitle = stringResource(R.string.pref_auto_rotate_subtitle),
                    checked = prefs.autoRotate,
                    onCheckedChange = onAutoRotateChange,
                    testTag = "toggle_auto_rotate"
                )

                PreferenceDivider()

                PreferenceSwitchRow(
                    title = stringResource(R.string.pref_auto_show_in_app_title),
                    subtitle = stringResource(R.string.pref_auto_show_in_app_subtitle),
                    checked = prefs.autoShowWhenCharging,
                    onCheckedChange = onAutoShowWhenChargingChange,
                    testTag = "toggle_auto_show"
                )

                PreferenceDivider()

                PreferenceSwitchRow(
                    title = stringResource(R.string.pref_24_hour_title),
                    subtitle = stringResource(R.string.pref_24_hour_subtitle),
                    checked = prefs.use24Hour,
                    onCheckedChange = onUse24HourChange,
                    testTag = "toggle_24_hour"
                )

                PreferenceDivider()

                PreferenceSwitchRow(
                    title = stringResource(R.string.pref_burn_in_title),
                    subtitle = stringResource(R.string.pref_burn_in_subtitle),
                    checked = prefs.burnInProtection,
                    onCheckedChange = onBurnInProtectionChange,
                    testTag = "toggle_burn_in"
                )

                PreferenceDivider()

                PreferenceSwitchRow(
                    title = stringResource(R.string.pref_weather_title),
                    subtitle = weatherSubtitle,
                    checked = prefs.showWeather,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            if (WeatherMonitor.hasCoarseLocationPermission(context)) {
                                onShowWeatherChange(true)
                                onRefreshWeather()
                            } else {
                                locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            }
                        } else {
                            onShowWeatherChange(false)
                        }
                    },
                    testTag = "toggle_show_weather"
                )

                if (prefs.showWeather) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 12.dp, bottom = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.pref_weather_unit_label),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LayoutOptionChip(
                                label = stringResource(R.string.unit_fahrenheit),
                                selected = prefs.useFahrenheit,
                                onClick = { onUseFahrenheitChange(true) },
                                tag = "unit_fahrenheit",
                                modifier = Modifier.width(56.dp)
                            )
                            LayoutOptionChip(
                                label = stringResource(R.string.unit_celsius),
                                selected = !prefs.useFahrenheit,
                                onClick = { onUseFahrenheitChange(false) },
                                tag = "unit_celsius",
                                modifier = Modifier.width(56.dp)
                            )
                            IconButton(
                                onClick = onRefreshWeather,
                                modifier = Modifier.testTag("refresh_weather_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.cd_refresh_weather),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                PreferenceDivider()

                PreferenceSwitchRow(
                    title = stringResource(R.string.pref_charging_indicator_title),
                    subtitle = stringResource(R.string.pref_charging_indicator_subtitle),
                    checked = prefs.showChargingIndicator,
                    onCheckedChange = onShowChargingIndicatorChange,
                    testTag = "toggle_charging_indicator"
                )
            }
        }
    }
}

@Composable
private fun LayoutOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        border = if (selected) {
            null
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        },
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(tag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

@Composable
private fun PreferenceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onSecondary,
                checkedTrackColor = ChargingEmerald,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                uncheckedBorderColor = MaterialTheme.colorScheme.outline
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun PreferenceDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 20.dp),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant
    )
}
