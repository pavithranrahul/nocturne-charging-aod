package com.example.data

import android.content.Context
import android.text.format.DateFormat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale

private val Context.aodDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "nocturne_aod_preferences"
)

enum class ClockLayout {
    MINIMAL,
    STACKED,
    FINE
}

enum class ClockColorOption {
    ALABASTER,
    CYAN_PULSE,
    HOT_CORAL,
    ELECTRIC_MINT,
    SOLAR_YELLOW,
    TANGERINE,
    NEON_MAGENTA,
    HYPER_VIOLET,
    LIME_ZING,
    SKY_GLOW
}

data class AodPreferences(
    val use24Hour: Boolean = false,
    val clockLayout: ClockLayout = ClockLayout.MINIMAL,
    val hoursColor: ClockColorOption = ClockColorOption.CYAN_PULSE,
    val minutesColor: ClockColorOption = ClockColorOption.HOT_CORAL,
    val luminance: Float = 0.85f,
    val burnInProtection: Boolean = true,
    val showChargingIndicator: Boolean = true,
    val autoShowWhenCharging: Boolean = true,
    val autoRotate: Boolean = true,
    val lowPowerDisplay: Boolean = true,
    val autoNightRedMode: Boolean = true,
    val lockScreenMonitorEnabled: Boolean = false,
    val showWeather: Boolean = true,
    val useFahrenheit: Boolean = defaultUseFahrenheit()
)

private fun defaultUseFahrenheit(): Boolean {
    return Locale.getDefault().country.uppercase() in setOf("US", "BS", "KY", "LR", "PW", "FM", "MH")
}

class AodPreferencesRepository(private val context: Context) {

    private object Keys {
        val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
        val CLOCK_LAYOUT = stringPreferencesKey("clock_layout")
        val HOURS_COLOR = stringPreferencesKey("hours_color")
        val MINUTES_COLOR = stringPreferencesKey("minutes_color")
        val LUMINANCE = floatPreferencesKey("luminance")
        val BURN_IN_PROTECTION = booleanPreferencesKey("burn_in_protection")
        val SHOW_CHARGING_INDICATOR = booleanPreferencesKey("show_charging_indicator")
        val AUTO_SHOW_WHEN_CHARGING = booleanPreferencesKey("auto_show_when_charging")
        val AUTO_ROTATE = booleanPreferencesKey("auto_rotate")
        val LOW_POWER_DISPLAY = booleanPreferencesKey("low_power_display")
        val AUTO_NIGHT_RED_MODE = booleanPreferencesKey("auto_night_red_mode")
        val LOCK_SCREEN_MONITOR_ENABLED = booleanPreferencesKey("lock_screen_monitor_enabled")
        val SHOW_WEATHER = booleanPreferencesKey("show_weather")
        val USE_FAHRENHEIT = booleanPreferencesKey("use_fahrenheit")
    }

    val preferencesFlow: Flow<AodPreferences> = context.aodDataStore.data.map { prefs ->
        val default24Hour = DateFormat.is24HourFormat(context)
        val layoutName = prefs[Keys.CLOCK_LAYOUT]
        val layout = ClockLayout.entries.firstOrNull { it.name == layoutName } ?: ClockLayout.MINIMAL
        val hoursColorName = prefs[Keys.HOURS_COLOR]
        val hoursColor = ClockColorOption.entries.firstOrNull { it.name == hoursColorName }
            ?: ClockColorOption.CYAN_PULSE
        val minutesColorName = prefs[Keys.MINUTES_COLOR]
        val minutesColor = ClockColorOption.entries.firstOrNull { it.name == minutesColorName }
            ?: ClockColorOption.HOT_CORAL
        AodPreferences(
            use24Hour = prefs[Keys.USE_24_HOUR] ?: default24Hour,
            clockLayout = layout,
            hoursColor = hoursColor,
            minutesColor = minutesColor,
            luminance = (prefs[Keys.LUMINANCE] ?: 0.85f).coerceIn(0.2f, 1.0f),
            burnInProtection = prefs[Keys.BURN_IN_PROTECTION] ?: true,
            showChargingIndicator = prefs[Keys.SHOW_CHARGING_INDICATOR] ?: true,
            autoShowWhenCharging = prefs[Keys.AUTO_SHOW_WHEN_CHARGING] ?: true,
            autoRotate = prefs[Keys.AUTO_ROTATE] ?: true,
            lowPowerDisplay = prefs[Keys.LOW_POWER_DISPLAY] ?: true,
            autoNightRedMode = prefs[Keys.AUTO_NIGHT_RED_MODE] ?: true,
            lockScreenMonitorEnabled = prefs[Keys.LOCK_SCREEN_MONITOR_ENABLED] ?: false,
            showWeather = prefs[Keys.SHOW_WEATHER] ?: true,
            useFahrenheit = prefs[Keys.USE_FAHRENHEIT] ?: defaultUseFahrenheit()
        )
    }

    suspend fun setUse24Hour(enabled: Boolean) {
        context.aodDataStore.edit { it[Keys.USE_24_HOUR] = enabled }
    }

    suspend fun setClockLayout(layout: ClockLayout) {
        context.aodDataStore.edit { it[Keys.CLOCK_LAYOUT] = layout.name }
    }

    suspend fun setHoursColor(color: ClockColorOption) {
        context.aodDataStore.edit { it[Keys.HOURS_COLOR] = color.name }
    }

    suspend fun setMinutesColor(color: ClockColorOption) {
        context.aodDataStore.edit { it[Keys.MINUTES_COLOR] = color.name }
    }

    suspend fun setClockColors(hoursColor: ClockColorOption, minutesColor: ClockColorOption) {
        context.aodDataStore.edit {
            it[Keys.HOURS_COLOR] = hoursColor.name
            it[Keys.MINUTES_COLOR] = minutesColor.name
        }
    }

    suspend fun setLuminance(luminance: Float) {
        context.aodDataStore.edit { it[Keys.LUMINANCE] = luminance.coerceIn(0.2f, 1.0f) }
    }

    suspend fun setBurnInProtection(enabled: Boolean) {
        context.aodDataStore.edit { it[Keys.BURN_IN_PROTECTION] = enabled }
    }

    suspend fun setShowChargingIndicator(enabled: Boolean) {
        context.aodDataStore.edit { it[Keys.SHOW_CHARGING_INDICATOR] = enabled }
    }

    suspend fun setAutoShowWhenCharging(enabled: Boolean) {
        context.aodDataStore.edit { it[Keys.AUTO_SHOW_WHEN_CHARGING] = enabled }
    }

    suspend fun setAutoRotate(enabled: Boolean) {
        context.aodDataStore.edit { it[Keys.AUTO_ROTATE] = enabled }
    }

    suspend fun setLowPowerDisplay(enabled: Boolean) {
        context.aodDataStore.edit { it[Keys.LOW_POWER_DISPLAY] = enabled }
    }

    suspend fun setAutoNightRedMode(enabled: Boolean) {
        context.aodDataStore.edit { it[Keys.AUTO_NIGHT_RED_MODE] = enabled }
    }

    suspend fun setLockScreenMonitorEnabled(enabled: Boolean) {
        context.aodDataStore.edit { it[Keys.LOCK_SCREEN_MONITOR_ENABLED] = enabled }
    }

    suspend fun setShowWeather(enabled: Boolean) {
        context.aodDataStore.edit { it[Keys.SHOW_WEATHER] = enabled }
    }

    suspend fun setUseFahrenheit(useFahrenheit: Boolean) {
        context.aodDataStore.edit { it[Keys.USE_FAHRENHEIT] = useFahrenheit }
    }
}
