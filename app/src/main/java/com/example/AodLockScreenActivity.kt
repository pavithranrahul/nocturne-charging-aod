package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AmbientLightState
import com.example.data.AodPreferences
import com.example.data.AodPreferencesRepository
import com.example.data.BatteryState
import com.example.data.ClockSnapshot
import com.example.data.WeatherMonitor
import com.example.data.observeAmbientLight
import com.example.data.observeBatteryState
import com.example.data.observeClock
import com.example.service.ChargingMonitorService
import com.example.ui.FullScreenAodScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.delay
import java.lang.ref.WeakReference

class AodLockScreenActivity : ComponentActivity() {

    private var powerDisconnectReceiver: BroadcastReceiver? = null
    private var exitedByUser: Boolean = false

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

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_POWER_DISCONNECTED) {
                    exitedByUser = true
                    finish()
                }
            }
        }
        powerDisconnectReceiver = receiver
        ContextCompat.registerReceiver(
            this,
            receiver,
            IntentFilter(Intent.ACTION_POWER_DISCONNECTED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        val repository = AodPreferencesRepository(applicationContext)

        setContent {
            val clockFlow = remember { observeClock(applicationContext) }
            val batteryFlow = remember { observeBatteryState(applicationContext) }
            val prefsFlow = remember { repository.preferencesFlow }
            val ambientLightFlow = remember { observeAmbientLight(applicationContext) }

            val clock by clockFlow.collectAsStateWithLifecycle(initialValue = ClockSnapshot.now())
            val battery by batteryFlow.collectAsStateWithLifecycle(initialValue = BatteryState())
            val prefs by prefsFlow.collectAsStateWithLifecycle(initialValue = AodPreferences())
            val ambientLight by ambientLightFlow.collectAsStateWithLifecycle(
                initialValue = AmbientLightState()
            )
            val weather by WeatherMonitor.weatherState.collectAsStateWithLifecycle()
            val isNightRedActive = prefs.autoNightRedMode && ambientLight.isDarkRoom

            LaunchedEffect(prefs.autoRotate) {
                requestedOrientation = if (prefs.autoRotate) {
                    ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
                } else {
                    ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                }
            }

            LaunchedEffect(prefs.showWeather) {
                if (prefs.showWeather) {
                    while (true) {
                        WeatherMonitor.refreshIfNeeded(applicationContext)
                        delay(30L * 60L * 1000L)
                    }
                }
            }

            MyApplicationTheme {
                FullScreenAodScreen(
                    clock = clock,
                    battery = battery,
                    preferences = prefs,
                    isNightRedActive = isNightRedActive,
                    weather = weather,
                    isLockScreenMode = true,
                    onExit = {
                        exitedByUser = true
                        ChargingMonitorService.markExitedToPeekNotifications()
                        finish()
                    }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        exitedByUser = false
        isActive = true
        activeInstance = WeakReference(this)
    }

    override fun onStop() {
        isActive = false
        if (!exitedByUser) {
            lastStoppedBySystemElapsedMs = SystemClock.elapsedRealtime()
        }
        super.onStop()
    }

    override fun onDestroy() {
        isActive = false
        if (activeInstance?.get() === this) {
            activeInstance = null
        }
        powerDisconnectReceiver?.let { receiver ->
            runCatching { unregisterReceiver(receiver) }
        }
        powerDisconnectReceiver = null
        super.onDestroy()
    }

    companion object {
        @Volatile
        var isActive: Boolean = false
            private set

        @Volatile
        var lastStoppedBySystemElapsedMs: Long = 0L
            private set

        @Volatile
        private var activeInstance: WeakReference<AodLockScreenActivity>? = null

        fun wasStoppedByPowerButtonRecently(windowMs: Long = 1_500L): Boolean {
            if (isActive) return true
            val stoppedAt = lastStoppedBySystemElapsedMs
            if (stoppedAt == 0L) return false
            return (SystemClock.elapsedRealtime() - stoppedAt) < windowMs
        }

        fun finishIfActive() {
            activeInstance?.get()?.let { activity ->
                activity.exitedByUser = true
                activity.finish()
            }
        }
    }
}
