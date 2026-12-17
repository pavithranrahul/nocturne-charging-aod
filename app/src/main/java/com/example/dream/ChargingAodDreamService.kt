package com.example.dream

import android.service.dreams.DreamService
import android.view.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.data.AmbientLightState
import com.example.data.AodPreferences
import com.example.data.AodPreferencesRepository
import com.example.data.BatteryState
import com.example.data.ClockSnapshot
import com.example.data.WeatherMonitor
import com.example.data.computeCompensationRotationDegrees
import com.example.data.observeAmbientLight
import com.example.data.observeBatteryState
import com.example.data.observeClock
import com.example.data.observePhysicalOrientationDegrees
import com.example.ui.components.MinimalistAodClock
import com.example.ui.theme.MyApplicationTheme
import com.example.util.DisplayRefreshOptimizer
import kotlinx.coroutines.delay

class ChargingAodDreamService :
    DreamService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val viewModelStore: ViewModelStore
        get() = store

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true
        // Keep isScreenBright = true so Samsung One UI doesn't blank the dream window;
        // dimming is controlled precisely via window screenBrightness and Compose alpha.
        isScreenBright = true

        window?.decorView?.let { decorView ->
            decorView.setViewTreeLifecycleOwner(this)
            decorView.setViewTreeViewModelStoreOwner(this)
            decorView.setViewTreeSavedStateRegistryOwner(this)
        }

        val repository = AodPreferencesRepository(applicationContext)

        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(this@ChargingAodDreamService)
            setViewTreeViewModelStoreOwner(this@ChargingAodDreamService)
            setViewTreeSavedStateRegistryOwner(this@ChargingAodDreamService)
            setContent {
                val clockFlow = remember { observeClock(applicationContext) }
                val batteryFlow = remember { observeBatteryState(applicationContext) }
                val prefsFlow = remember { repository.preferencesFlow }
                val orientationFlow = remember { observePhysicalOrientationDegrees(applicationContext) }
                val ambientLightFlow = remember { observeAmbientLight(applicationContext) }

                val clock by clockFlow.collectAsStateWithLifecycle(initialValue = ClockSnapshot.now())
                val battery by batteryFlow.collectAsStateWithLifecycle(initialValue = BatteryState())
                val prefs by prefsFlow.collectAsStateWithLifecycle(initialValue = AodPreferences())
                val physicalTargetDeg by orientationFlow.collectAsStateWithLifecycle(initialValue = 0)
                val ambientLight by ambientLightFlow.collectAsStateWithLifecycle(
                    initialValue = AmbientLightState()
                )
                val weather by WeatherMonitor.weatherState.collectAsStateWithLifecycle()
                val isNightRedActive = prefs.autoNightRedMode && ambientLight.isDarkRoom

                val displayRotation = window?.decorView?.display?.rotation ?: Surface.ROTATION_0
                val rotationDegrees = if (prefs.autoRotate) {
                    computeCompensationRotationDegrees(
                        physicalTargetDeg = physicalTargetDeg,
                        displayRotation = displayRotation
                    )
                } else {
                    0f
                }

                LaunchedEffect(prefs.lowPowerDisplay) {
                    val currentWindow = window ?: return@LaunchedEffect
                    if (prefs.lowPowerDisplay) {
                        DisplayRefreshOptimizer.applyLowRefreshRate(currentWindow)
                    }
                }

                LaunchedEffect(prefs.luminance, isNightRedActive) {
                    val params = window?.attributes ?: return@LaunchedEffect
                    val targetBrightness = if (isNightRedActive) {
                        (prefs.luminance * 0.14f).coerceIn(0.06f, 0.18f)
                    } else {
                        (prefs.luminance * 0.60f).coerceIn(0.10f, 0.75f)
                    }
                    params.screenBrightness = targetBrightness
                    window?.attributes = params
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
                    MinimalistAodClock(
                        clock = clock,
                        battery = battery,
                        preferences = prefs,
                        weather = weather,
                        isPreview = false,
                        rotationDegrees = rotationDegrees,
                        isNightRedActive = isNightRedActive
                    )
                }
            }
        }

        setContentView(composeView)
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun onDreamingStopped() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        super.onDreamingStopped()
    }

    override fun onDetachedFromWindow() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        super.onDetachedFromWindow()
    }
}
