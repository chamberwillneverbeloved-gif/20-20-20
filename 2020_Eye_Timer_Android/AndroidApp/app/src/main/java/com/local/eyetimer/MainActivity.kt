package com.local.eyetimer

import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var prefs: android.content.SharedPreferences
    private lateinit var stateText: TextView
    private lateinit var timerText: TextView
    private lateinit var autoStartSwitch: Switch
    private lateinit var soundSwitch: Switch
    private lateinit var mediaSwitch: Switch
    private lateinit var lockSwitch: Switch

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("eye_timer", MODE_PRIVATE)
        buildUi()
        requestNotificationPermission()
    }

    private fun buildUi() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 36, 28, 24)
            setBackgroundColor(Color.rgb(16, 21, 29))
        }
        fun label(text: String, size: Float, color: Int, bold: Boolean = false): TextView =
            TextView(this).apply {
                this.text = text
                textSize = size
                setTextColor(color)
                if (bold) setTypeface(null, android.graphics.Typeface.BOLD)
                gravity = Gravity.CENTER
            }

        page.addView(label("20 · 20 · 20", 28f, Color.WHITE, true))
        page.addView(label("EYE BREAK TIMER", 11f, Color.LTGRAY, true))
        timerText = label("20:00", 56f, Color.rgb(168, 216, 200), true)
        val timerParams = LinearLayout.LayoutParams(-1, -2)
        timerParams.setMargins(0, 30, 0, 8)
        page.addView(timerText, timerParams)
        stateText = label("Ready to run in the background", 14f, Color.LTGRAY)
        page.addView(stateText)

        val start = Button(this).apply {
            text = "Start background timer"
            setOnClickListener {
                prefs.edit().putBoolean("enabled", true).apply()
                startTimerService()
                stateText.text = "Running in background"
                Toast.makeText(this@MainActivity, "Background timer started", Toast.LENGTH_SHORT).show()
            }
        }
        page.addView(start, LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 22, 0, 8) })

        val stop = Button(this).apply {
            text = "Stop timer"
            setOnClickListener {
                prefs.edit().putBoolean("enabled", false).apply()
                stopService(Intent(this@MainActivity, TimerService::class.java))
                stateText.text = "Stopped"
                timerText.text = "20:00"
            }
        }
        page.addView(stop)

        autoStartSwitch = makeSwitch("Start automatically after phone restart", "autoStart", true)
        mediaSwitch = makeSwitch("Pause media at break (best effort)", "media", true)
        soundSwitch = makeSwitch("Play quiet lo-fi ambience during break", "sound", true)
        lockSwitch = makeSwitch("Lock phone during the 20-second break", "lock", false)
        page.addView(autoStartSwitch)
        page.addView(mediaSwitch)
        page.addView(soundSwitch)
        page.addView(lockSwitch)

        val admin = Button(this).apply {
            text = "Enable screen-lock permission"
            setOnClickListener { requestAdminPermission() }
        }
        page.addView(admin)
        page.addView(label(
            "Each break locks the screen if enabled, wakes the display after 20 seconds, and starts the next 20-minute cycle. The secure lock screen still needs your normal unlock. The app keeps a foreground notification while running. Allow notifications and, if your phone offers it, set battery usage to Unrestricted for reliable background operation.",
            11f, Color.LTGRAY
        ).apply { gravity = Gravity.START; setPadding(0, 18, 0, 0) })

        setContentView(page)
        stateText.text = if (prefs.getBoolean("enabled", false)) "Timer is enabled" else "Not running"
    }

    private fun makeSwitch(title: String, key: String, default: Boolean): Switch =
        Switch(this).apply {
            text = title
            textSize = 13f
            setTextColor(Color.WHITE)
            isChecked = prefs.getBoolean(key, default)
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean(key, checked).apply() }
            setPadding(0, 10, 0, 10)
        }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 11)
        }
    }

    private fun requestAdminPermission() {
        val component = ComponentName(this, ScreenAdminReceiver::class.java)
        val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        if (dpm.isAdminActive(component)) {
            Toast.makeText(this, "Screen-lock permission is already enabled", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, component)
            putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Allows the timer to lock the screen after your optional break setting.")
        }
        startActivity(intent)
    }

    private fun startTimerService() {
        val intent = Intent(this, TimerService::class.java)
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
    }
}
