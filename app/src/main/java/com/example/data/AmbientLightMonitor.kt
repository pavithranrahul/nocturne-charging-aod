package com.example.data

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

data class AmbientLightState(
    val isDarkRoom: Boolean = false,
    val lux: Float? = null,
    val hasLightSensor: Boolean = true
)

/**
 * Observes the device's hardware ambient light sensor (TYPE_LIGHT) with Schmitt-trigger
 * hysteresis (<= 5 lux enters dark-room mode; >= 15 lux exits) and short debouncing so
 * passing shadows don't cause jarring color flashes at night.
 */
fun observeAmbientLight(context: Context): Flow<AmbientLightState> = callbackFlow {
    val sensorManager = context.applicationContext
        .getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    val lightSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)

    if (sensorManager == null || lightSensor == null) {
        trySend(AmbientLightState(isDarkRoom = false, lux = null, hasLightSensor = false))
        awaitClose { }
        return@callbackFlow
    }

    val enterDarkThresholdLux = 5.0f
    val exitDarkThresholdLux = 15.0f
    val transitionDelayMs = 1_500L

    var isDark = false
    var hasInitialReading = false
    var pendingTransitionJob: Job? = null

    val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            val lux = event?.values?.firstOrNull() ?: return

            if (!hasInitialReading) {
                hasInitialReading = true
                isDark = lux <= enterDarkThresholdLux
                trySend(AmbientLightState(isDarkRoom = isDark, lux = lux, hasLightSensor = true))
                return
            }

            val wantsDark = when {
                !isDark && lux <= enterDarkThresholdLux -> true
                isDark && lux >= exitDarkThresholdLux -> false
                else -> isDark
            }

            if (wantsDark == isDark) {
                pendingTransitionJob?.cancel()
                pendingTransitionJob = null
                trySend(AmbientLightState(isDarkRoom = isDark, lux = lux, hasLightSensor = true))
            } else if (pendingTransitionJob == null) {
                pendingTransitionJob = launch {
                    delay(transitionDelayMs)
                    isDark = wantsDark
                    pendingTransitionJob = null
                    trySend(AmbientLightState(isDarkRoom = isDark, lux = lux, hasLightSensor = true))
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    sensorManager.registerListener(listener, lightSensor, SensorManager.SENSOR_DELAY_NORMAL)

    awaitClose {
        pendingTransitionJob?.cancel()
        sensorManager.unregisterListener(listener)
    }
}.distinctUntilChanged()
