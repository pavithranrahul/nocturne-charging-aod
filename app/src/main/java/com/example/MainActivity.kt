package com.example

import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AodViewModel
import com.example.ui.FullScreenAodScreen
import com.example.ui.SetupScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            MyApplicationTheme {
                val viewModel: AodViewModel = viewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(uiState.preferences.autoRotate) {
                    requestedOrientation = if (uiState.preferences.autoRotate) {
                        ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
                    } else {
                        ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    }
                }

                Crossfade(
                    targetState = uiState.isAodModeActive,
                    animationSpec = tween(durationMillis = 280),
                    label = "aod_mode_transition"
                ) { aodActive ->
                    if (aodActive) {
                        FullScreenAodScreen(
                            clock = uiState.clock,
                            battery = uiState.battery,
                            preferences = uiState.preferences,
                            isNightRedActive = uiState.isNightRedActive,
                            weather = uiState.weather,
                            onExit = viewModel::exitAodMode
                        )
                    } else {
                        SetupScreen(
                            state = uiState,
                            onEnterAod = viewModel::enterAodMode,
                            onUse24HourChange = viewModel::setUse24Hour,
                            onClockLayoutChange = viewModel::setClockLayout,
                            onHoursColorChange = viewModel::setHoursColor,
                            onMinutesColorChange = viewModel::setMinutesColor,
                            onClockColorsPresetSelected = viewModel::setClockColors,
                            onLuminanceChange = viewModel::setLuminance,
                            onBurnInProtectionChange = viewModel::setBurnInProtection,
                            onShowChargingIndicatorChange = viewModel::setShowChargingIndicator,
                            onAutoShowWhenChargingChange = viewModel::setAutoShowWhenCharging,
                            onAutoRotateChange = viewModel::setAutoRotate,
                            onLowPowerDisplayChange = viewModel::setLowPowerDisplay,
                            onAutoNightRedModeChange = viewModel::setAutoNightRedMode,
                            onLockScreenMonitorEnabledChange = viewModel::setLockScreenMonitorEnabled,
                            onShowWeatherChange = viewModel::setShowWeather,
                            onUseFahrenheitChange = viewModel::setUseFahrenheit,
                            onRefreshWeather = viewModel::refreshWeatherNow
                        )
                    }
                }
            }
        }
    }
}
