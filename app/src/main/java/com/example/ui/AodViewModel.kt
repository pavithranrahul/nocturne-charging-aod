package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AmbientLightState
import com.example.data.AodPreferences
import com.example.data.AodPreferencesRepository
import com.example.data.BatteryState
import com.example.data.ClockColorOption
import com.example.data.ClockLayout
import com.example.data.ClockSnapshot
import com.example.data.WeatherMonitor
import com.example.data.WeatherState
import com.example.data.observeAmbientLight
import com.example.data.observeBatteryState
import com.example.data.observeClock
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AodUiState(
    val clock: ClockSnapshot = ClockSnapshot.now(),
    val battery: BatteryState = BatteryState(),
    val ambientLight: AmbientLightState = AmbientLightState(),
    val weather: WeatherState = WeatherState(),
    val preferences: AodPreferences = AodPreferences(),
    val isAodModeActive: Boolean = false
) {
    val isNightRedActive: Boolean
        get() = preferences.autoNightRedMode && ambientLight.isDarkRoom
}

class AodViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AodPreferencesRepository(application)
    private val batteryFlow = observeBatteryState(application)
    private val clockFlow = observeClock(application)
    private val ambientLightFlow = observeAmbientLight(application)

    private val isAodModeActive = MutableStateFlow(false)
    private var autoEnteredByCharge = false
    private var lastObservedCharging: Boolean? = null

    private val coreSensorStateFlow = combine(
        clockFlow,
        batteryFlow,
        ambientLightFlow,
        WeatherMonitor.weatherState
    ) { clock, battery, ambientLight, weather ->
        CoreSensors(clock, battery, ambientLight, weather)
    }

    val uiState: StateFlow<AodUiState> = combine(
        coreSensorStateFlow,
        repository.preferencesFlow,
        isAodModeActive
    ) { sensors, prefs, aodActive ->
        AodUiState(
            clock = sensors.clock,
            battery = sensors.battery,
            ambientLight = sensors.ambientLight,
            weather = sensors.weather,
            preferences = prefs,
            isAodModeActive = aodActive
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AodUiState()
    )

    init {
        WeatherMonitor.syncPermissionState(application)

        viewModelScope.launch {
            combine(batteryFlow, repository.preferencesFlow) { battery, prefs ->
                battery.isCharging to prefs.autoShowWhenCharging
            }.collect { (isCharging, autoShowEnabled) ->
                val previous = lastObservedCharging
                lastObservedCharging = isCharging
                if (previous != null) {
                    if (!previous && isCharging && autoShowEnabled) {
                        autoEnteredByCharge = true
                        isAodModeActive.value = true
                    } else if (previous && !isCharging && autoEnteredByCharge) {
                        autoEnteredByCharge = false
                        isAodModeActive.value = false
                    }
                }
            }
        }

        viewModelScope.launch {
            repository.preferencesFlow
                .map { it.showWeather }
                .distinctUntilChanged()
                .collectLatest { showWeather ->
                    if (showWeather) {
                        while (true) {
                            WeatherMonitor.refreshIfNeeded(getApplication())
                            val nextDelayMs = if (WeatherMonitor.weatherState.value.isAvailable) {
                                30L * 60L * 1000L
                            } else {
                                60L * 1000L
                            }
                            delay(nextDelayMs)
                        }
                    } else {
                        WeatherMonitor.syncPermissionState(getApplication())
                    }
                }
        }
    }

    fun enterAodMode() {
        autoEnteredByCharge = false
        isAodModeActive.value = true
    }

    fun exitAodMode() {
        autoEnteredByCharge = false
        isAodModeActive.value = false
    }

    fun setUse24Hour(enabled: Boolean) {
        viewModelScope.launch { repository.setUse24Hour(enabled) }
    }

    fun setClockLayout(layout: ClockLayout) {
        viewModelScope.launch { repository.setClockLayout(layout) }
    }

    fun setHoursColor(color: ClockColorOption) {
        viewModelScope.launch { repository.setHoursColor(color) }
    }

    fun setMinutesColor(color: ClockColorOption) {
        viewModelScope.launch { repository.setMinutesColor(color) }
    }

    fun setClockColors(hoursColor: ClockColorOption, minutesColor: ClockColorOption) {
        viewModelScope.launch { repository.setClockColors(hoursColor, minutesColor) }
    }

    fun setLuminance(luminance: Float) {
        viewModelScope.launch { repository.setLuminance(luminance) }
    }

    fun setBurnInProtection(enabled: Boolean) {
        viewModelScope.launch { repository.setBurnInProtection(enabled) }
    }

    fun setShowChargingIndicator(enabled: Boolean) {
        viewModelScope.launch { repository.setShowChargingIndicator(enabled) }
    }

    fun setAutoShowWhenCharging(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoShowWhenCharging(enabled) }
    }

    fun setAutoRotate(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoRotate(enabled) }
    }

    fun setLowPowerDisplay(enabled: Boolean) {
        viewModelScope.launch { repository.setLowPowerDisplay(enabled) }
    }

    fun setAutoNightRedMode(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoNightRedMode(enabled) }
    }

    fun setLockScreenMonitorEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setLockScreenMonitorEnabled(enabled) }
    }

    fun setShowWeather(enabled: Boolean) {
        viewModelScope.launch { repository.setShowWeather(enabled) }
    }

    fun setUseFahrenheit(useFahrenheit: Boolean) {
        viewModelScope.launch { repository.setUseFahrenheit(useFahrenheit) }
    }

    fun refreshWeatherNow() {
        viewModelScope.launch {
            WeatherMonitor.refreshIfNeeded(getApplication(), force = true)
        }
    }

    private data class CoreSensors(
        val clock: ClockSnapshot,
        val battery: BatteryState,
        val ambientLight: AmbientLightState,
        val weather: WeatherState
    )
}
