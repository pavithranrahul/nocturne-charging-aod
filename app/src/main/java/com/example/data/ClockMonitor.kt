package com.example.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import java.util.Calendar
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

data class ClockSnapshot(
    val hours24: Int,
    val hours12: Int,
    val minutes: Int,
    val amPm: String,
    val epochMinute: Long
) {
    fun formattedHours(use24Hour: Boolean): String {
        return if (use24Hour) {
            hours24.toString().padStart(2, '0')
        } else {
            hours12.toString()
        }
    }

    fun formattedMinutes(): String = minutes.toString().padStart(2, '0')

    fun formattedTime(use24Hour: Boolean): String {
        return "${formattedHours(use24Hour)}:${formattedMinutes()}"
    }

    companion object {
        fun now(): ClockSnapshot {
            val cal = Calendar.getInstance()
            val h24 = cal.get(Calendar.HOUR_OF_DAY)
            val raw12 = cal.get(Calendar.HOUR)
            val h12 = if (raw12 == 0) 12 else raw12
            val min = cal.get(Calendar.MINUTE)
            val amPm = if (cal.get(Calendar.AM_PM) == Calendar.AM) "AM" else "PM"
            val epochMinute = cal.timeInMillis / 60_000L
            return ClockSnapshot(
                hours24 = h24,
                hours12 = h12,
                minutes = min,
                amPm = amPm,
                epochMinute = epochMinute
            )
        }
    }
}

fun observeClock(context: Context): Flow<ClockSnapshot> = callbackFlow {
    val appContext = context.applicationContext

    val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            trySend(ClockSnapshot.now())
        }
    }

    trySend(ClockSnapshot.now())

    val filter = IntentFilter().apply {
        addAction(Intent.ACTION_TIME_TICK)
        addAction(Intent.ACTION_TIME_CHANGED)
        addAction(Intent.ACTION_TIMEZONE_CHANGED)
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
