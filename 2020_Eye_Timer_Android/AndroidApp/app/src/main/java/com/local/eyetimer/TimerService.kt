package com.local.eyetimer

import android.app.*
import android.app.admin.DevicePolicyManager
import android.content.*
import android.media.AudioManager
import android.os.*
import android.view.KeyEvent

class TimerService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var cycleStart = 0L
    private var inBreak = false
    private var breakStart = 0L
    private var cpuWakeLock: PowerManager.WakeLock? = null
    private var screenWakeLock: PowerManager.WakeLock? = null
    private val channelId = "eye_timer_status"
    private val notificationId = 2020

    private val tick = object : Runnable {
        override fun run() {
            val now = SystemClock.elapsedRealtime()
            if (inBreak) {
                val left = (20 - (now - breakStart) / 1000).toInt()
                if (left <= 0) finishBreak()
                else {
                    updateNotification("Eye break: screen locked", "00:${left.toString().padStart(2, '0')}")
                    handler.postDelayed(this, 1000)
                }
            } else {
                val left = (20 * 60 - (now - cycleStart) / 1000).toInt()
                if (left <= 0) beginBreak()
                else {
                    updateNotification("Focus session running", format(left))
                    handler.postDelayed(this, 1000)
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(notificationId, buildNotification("Timer running", "20:00"))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP") {
            getSharedPreferences("eye_timer", MODE_PRIVATE).edit().putBoolean("enabled", false).apply()
            handler.removeCallbacksAndMessages(null)
            releaseWakeLocks()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        if (!getSharedPreferences("eye_timer", MODE_PRIVATE).getBoolean("enabled", false)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (cycleStart == 0L) cycleStart = SystemClock.elapsedRealtime()
        handler.removeCallbacks(tick)
        handler.post(tick)
        return START_STICKY
    }

    private fun beginBreak() {
        inBreak = true
        breakStart = SystemClock.elapsedRealtime()
        pauseMediaBestEffort()
        acquireCpuWakeLock()
        updateNotification("Eye break: screen locked; waking in 20 seconds", "00:20")
        if (getSharedPreferences("eye_timer", MODE_PRIVATE).getBoolean("lock", false)) {
            try {
                val dpm = getSystemService(DEVICE_POLICY_SERVICE) as DevicePolicyManager
                val admin = ComponentName(this, ScreenAdminReceiver::class.java)
                if (dpm.isAdminActive(admin)) dpm.lockNow()
            } catch (_: Exception) { }
        }
        handler.postDelayed(tick, 1000)
    }

    private fun finishBreak() {
        inBreak = false
        wakeDisplayBriefly()
        releaseCpuWakeLock()
        cycleStart = SystemClock.elapsedRealtime()
        updateNotification("Break ended — next focus cycle started", "20:00")
        handler.postDelayed(tick, 1000)
    }

    private fun pauseMediaBestEffort() {
        if (!getSharedPreferences("eye_timer", MODE_PRIVATE).getBoolean("media", true)) return
        try {
            val audio = getSystemService(AUDIO_SERVICE) as AudioManager
            @Suppress("DEPRECATION")
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE))
            @Suppress("DEPRECATION")
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE))
        } catch (_: Exception) { }
    }

    private fun acquireCpuWakeLock() {
        try {
            val pm = getSystemService(POWER_SERVICE) as PowerManager
            cpuWakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "EyeTimer:BreakCpu").apply {
                setReferenceCounted(false)
                acquire(30_000L)
            }
        } catch (_: Exception) { }
    }

    private fun wakeDisplayBriefly() {
        try {
            val pm = getSystemService(POWER_SERVICE) as PowerManager
            @Suppress("DEPRECATION")
            screenWakeLock = pm.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP or PowerManager.ON_AFTER_RELEASE,
                "EyeTimer:BreakWake"
            ).apply {
                setReferenceCounted(false)
                acquire(4_000L)
            }
            handler.postDelayed({ releaseScreenWakeLock() }, 4_500L)
        } catch (_: Exception) { }
    }

    private fun releaseCpuWakeLock() {
        try { if (cpuWakeLock?.isHeld == true) cpuWakeLock?.release() } catch (_: Exception) { }
        cpuWakeLock = null
    }

    private fun releaseScreenWakeLock() {
        try { if (screenWakeLock?.isHeld == true) screenWakeLock?.release() } catch (_: Exception) { }
        screenWakeLock = null
    }

    private fun releaseWakeLocks() {
        releaseCpuWakeLock()
        releaseScreenWakeLock()
    }

    private fun format(seconds: Int): String = String.format("%02d:%02d", seconds / 60, seconds % 60)

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(channelId, "Eye timer", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(title: String, text: String): Notification {
        val launch = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(this, channelId)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentIntent(launch)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(title: String, text: String) {
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
            .notify(notificationId, buildNotification(title, text))
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        releaseWakeLocks()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
