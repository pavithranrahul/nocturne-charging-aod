package com.example.util

import android.os.Build
import android.view.Display
import android.view.View
import android.view.Window
import kotlin.math.roundToInt

data class RefreshRateCapabilities(
    val minHz: Int,
    val maxHz: Int
) {
    val hasMultipleRates: Boolean
        get() = maxHz > minHz
}

data class RefreshRateSnapshot(
    val previousDisplayModeId: Int,
    val previousPreferredRefreshRate: Float
)

object DisplayRefreshOptimizer {

    fun inspectCapabilities(display: Display?): RefreshRateCapabilities {
        if (display == null) {
            return RefreshRateCapabilities(minHz = 60, maxHz = 60)
        }
        val activeMode = display.mode
        val sameResolutionModes = display.supportedModes.filter { mode ->
            mode.physicalWidth == activeMode.physicalWidth &&
                mode.physicalHeight == activeMode.physicalHeight
        }.ifEmpty { listOf(activeMode) }

        val minHz = sameResolutionModes.minOf { it.refreshRate }.roundToInt().coerceAtLeast(1)
        val maxHz = sameResolutionModes.maxOf { it.refreshRate }.roundToInt().coerceAtLeast(minHz)
        return RefreshRateCapabilities(minHz = minHz, maxHz = maxHz)
    }

    fun applyLowRefreshRate(window: Window): RefreshRateSnapshot {
        val params = window.attributes
        val snapshot = RefreshRateSnapshot(
            previousDisplayModeId = params.preferredDisplayModeId,
            previousPreferredRefreshRate = params.preferredRefreshRate
        )

        val display = window.decorView.display
        if (display != null) {
            val activeMode = display.mode
            val lowestMode = display.supportedModes
                .filter { mode ->
                    mode.physicalWidth == activeMode.physicalWidth &&
                        mode.physicalHeight == activeMode.physicalHeight
                }
                .minByOrNull { it.refreshRate }
                ?: activeMode

            params.preferredDisplayModeId = lowestMode.modeId
            params.preferredRefreshRate = lowestMode.refreshRate
            window.attributes = params
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            window.decorView.requestedFrameRate = View.REQUESTED_FRAME_RATE_CATEGORY_LOW
        }

        return snapshot
    }

    fun restoreRefreshRate(window: Window, snapshot: RefreshRateSnapshot) {
        val params = window.attributes
        params.preferredDisplayModeId = snapshot.previousDisplayModeId
        params.preferredRefreshRate = snapshot.previousPreferredRefreshRate
        window.attributes = params

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            window.decorView.requestedFrameRate = View.REQUESTED_FRAME_RATE_CATEGORY_DEFAULT
        }
    }
}
