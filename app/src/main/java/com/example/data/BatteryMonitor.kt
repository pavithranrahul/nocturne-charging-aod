package com.example.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

enum class ChargingSource {
    NONE,
    AC,
    USB,
    WIRELESS,
    OTHER
}

data class BatteryState(
    val percentage: Int = 0,
    val isCharging: Boolean = false,
    val isFull: Boolean = false,
    val source: ChargingSource = ChargingSource.NONE
)

fun observeBatteryState(context: Context): Flow<BatteryState> = callbackFlow {
    val appContext = context.applicationContext

    fun parseBatteryIntent(intent: Intent?): BatteryState {
        if (intent == null) return BatteryState()
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val percentage = if (level >= 0 && scale > 0) {
            ((level * 100f) / scale.toFloat()).toInt().coerceIn(0, 100)
        } else {
            0
        }
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val isFull = status == BatteryManager.BATTERY_STATUS_FULL
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            (isFull && plugged != 0) ||
            plugged != 0
        val source = when {
            (plugged and BatteryManager.BATTERY_PLUGGED_AC) != 0 -> ChargingSource.AC
            (plugged and BatteryManager.BATTERY_PLUGGED_USB) != 0 -> ChargingSource.USB
            (plugged and BatteryManager.BATTERY_PLUGGED_WIRELESS) != 0 -> ChargingSource.WIRELESS
            plugged != 0 -> ChargingSource.OTHER
            else -> ChargingSource.NONE
        }
        return BatteryState(
            percentage = percentage,
            isCharging = isCharging,
            isFull = isFull,
            source = source
        )
    }

    fun emitCurrentSnapshot() {
        val stickyIntent = appContext.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        trySend(parseBatteryIntent(stickyIntent))
    }

    val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> trySend(parseBatteryIntent(intent))
                Intent.ACTION_POWER_CONNECTED,
                Intent.ACTION_POWER_DISCONNECTED -> emitCurrentSnapshot()
            }
        }
    }

    emitCurrentSnapshot()

    val filter = IntentFilter().apply {
        addAction(Intent.ACTION_BATTERY_CHANGED)
        addAction(Intent.ACTION_POWER_CONNECTED)
        addAction(Intent.ACTION_POWER_DISCONNECTED)
    }
    ContextCompat.registerReceiver(
        appContext,
        receiver,
        filter,
        ContextCompat.RECEIVER_NOT_EXPORTED
    )

    awaitClose {
        runCatching { appContext.unregisterReceiver(receiver) }
    }
}.distinctUntilChanged()
