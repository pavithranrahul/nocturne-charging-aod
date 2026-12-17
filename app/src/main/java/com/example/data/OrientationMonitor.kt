package com.example.data

import android.content.Context
import android.hardware.SensorManager
import android.view.OrientationEventListener
import android.view.Surface
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Observes the device's physical orientation via the accelerometer/gravity sensor
 * with hysteresis deadzones so the AOD rotates smoothly across portrait, landscape-left,
 * landscape-right, and upside-down orientations without jitter when lying flat.
 *
 * Emits the desired clockwise upright angle (0, 90, 180, or 270 degrees) relative to
 * the device's natural orientation.
 */
fun observePhysicalOrientationDegrees(context: Context): Flow<Int> = callbackFlow {
    var currentTargetDeg = 0
    trySend(currentTargetDeg)

    val listener = object : OrientationEventListener(context, SensorManager.SENSOR_DELAY_NORMAL) {
        override fun onOrientationChanged(orientation: Int) {
            if (orientation == ORIENTATION_UNKNOWN) return

            // Hysteresis window of +/- 30 degrees around each cardinal orientation
            val nextTarget = when {
                orientation >= 330 || orientation <= 30 -> 0
                orientation in 60..120 -> 270
                orientation in 150..210 -> 180
                orientation in 240..300 -> 90
                else -> currentTargetDeg
            }

            if (nextTarget != currentTargetDeg) {
                currentTargetDeg = nextTarget
                trySend(currentTargetDeg)
            }
        }
    }

    if (listener.canDetectOrientation()) {
        listener.enable()
    }

    awaitClose {
        listener.disable()
    }
}.distinctUntilChanged()

/**
 * Computes the shortest rotation delta (in degrees: -90, 0, 90, or 180) needed to align
 * content with [physicalTargetDeg] given the window's current [displayRotation] (Surface.ROTATION_*).
 * This ensures content stays upright in DreamService without double-rotating when the OS
 * already rotated the window.
 */
fun computeCompensationRotationDegrees(
    physicalTargetDeg: Int,
    displayRotation: Int
): Float {
    val windowDeg = when (displayRotation) {
        Surface.ROTATION_90 -> 90
        Surface.ROTATION_180 -> 180
        Surface.ROTATION_270 -> 270
        else -> 0
    }
    var delta = (physicalTargetDeg - windowDeg) % 360
    if (delta > 180) delta -= 360
    if (delta < -180) delta += 360
    return delta.toFloat()
}
