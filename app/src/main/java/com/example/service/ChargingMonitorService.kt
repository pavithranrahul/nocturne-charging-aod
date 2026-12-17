package com.example.service

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.AodLockScreenActivity
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ChargingMonitorService : Service() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var chargingReceiver: BroadcastReceiver? = null
    private var pendingLaunchRunnable: Runnable? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
        registerChargingReceiver()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        _isRunning.value = true
        return START_STICKY
    }

    override fun onDestroy() {
        _isRunning.value = false
        waitingToReturnOnScreenOff = false
        pendingLaunchRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingLaunchRunnable = null
        chargingReceiver?.let { receiver ->
            runCatching { unregisterReceiver(receiver) }
        }
        chargingReceiver = null
        super.onDestroy()
    }

    private fun registerChargingReceiver() {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_POWER_CONNECTED -> {
                        waitingToReturnOnScreenOff = false
                        if (isDeviceLockedOrAsleep()) {
                            scheduleLockScreenAodLaunch(delayMs = 150L)
                        }
                    }

                    Intent.ACTION_SCREEN_OFF -> {
                        if (!isCurrentlyPluggedIn()) {
                            waitingToReturnOnScreenOff = false
                            return
                        }

                        if (waitingToReturnOnScreenOff) {
                            // User exited Nocturne to glance at lock-screen notifications and
                            // now locked the screen (or let it time out) — return to Nocturne!
                            waitingToReturnOnScreenOff = false
                            scheduleLockScreenAodLaunch(delayMs = 300L)
                        } else if (AodLockScreenActivity.wasStoppedByPowerButtonRecently()) {
                            // User pressed Power directly while Nocturne was open to turn screen off
                            AodLockScreenActivity.finishIfActive()
                        } else {
                            // Normal lock while charging
                            scheduleLockScreenAodLaunch(delayMs = 350L)
                        }
                    }

                    Intent.ACTION_POWER_DISCONNECTED -> {
                        waitingToReturnOnScreenOff = false
                        pendingLaunchRunnable?.let { mainHandler.removeCallbacks(it) }
                        pendingLaunchRunnable = null
                    }

                    Intent.ACTION_USER_PRESENT -> {
                        waitingToReturnOnScreenOff = false
                    }
                }
            }
        }
        chargingReceiver = receiver

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(
            this,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    private fun scheduleLockScreenAodLaunch(delayMs: Long) {
        pendingLaunchRunnable?.let { mainHandler.removeCallbacks(it) }
        val runnable = Runnable {
            pendingLaunchRunnable = null
            if (!isCurrentlyPluggedIn()) return@Runnable
            if (AodLockScreenActivity.isActive) return@Runnable
            if (!Settings.canDrawOverlays(this)) return@Runnable
            wakeAndLaunchLockScreenAod()
        }
        pendingLaunchRunnable = runnable
        mainHandler.postDelayed(runnable, delayMs)
    }

    private fun wakeAndLaunchLockScreenAod() {
        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        if (powerManager != null && !powerManager.isInteractive) {
            @Suppress("DEPRECATION")
            val wakeLock = powerManager.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "Nocturne:ChargingWakeLock"
            )
            runCatching { wakeLock.acquire(3_000L) }
        }

        val launchIntent = Intent(this, AodLockScreenActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION
            )
        }
        runCatching { startActivity(launchIntent) }
    }

    private fun isDeviceLockedOrAsleep(): Boolean {
        val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        val locked = keyguardManager?.isKeyguardLocked == true
        val screenOff = powerManager?.isInteractive == false
        return locked || screenOff
    }

    private fun isCurrentlyPluggedIn(): Boolean {
        val batteryIntent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val plugged = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        return plugged != 0 || status == BatteryManager.BATTERY_STATUS_CHARGING
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                description = getString(R.string.notification_channel_description)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_SECRET
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.notification_monitor_title))
            .setContentText(getString(R.string.notification_monitor_text))
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(contentPendingIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "nocturne_charging_monitor"
        private const val NOTIFICATION_ID = 4201

        private val _isRunning = MutableStateFlow(false)
        val isRunningFlow: StateFlow<Boolean> = _isRunning.asStateFlow()

        @Volatile
        private var waitingToReturnOnScreenOff: Boolean = false

        fun markExitedToPeekNotifications() {
            waitingToReturnOnScreenOff = true
        }

        fun start(context: Context) {
            val intent = Intent(context.applicationContext, ChargingMonitorService::class.java)
            ContextCompat.startForegroundService(context.applicationContext, intent)
        }

        fun stop(context: Context) {
            waitingToReturnOnScreenOff = false
            val intent = Intent(context.applicationContext, ChargingMonitorService::class.java)
            context.applicationContext.stopService(intent)
            _isRunning.value = false
        }
    }
}
