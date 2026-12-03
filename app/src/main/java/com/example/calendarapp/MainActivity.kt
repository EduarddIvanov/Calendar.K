package com.example.calendarapp

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.example.calendarapp.ui.theme.CalendarAppTheme
import com.example.calendarapp.ui.CalendarApp

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* result ignored */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        requestNotificationPermissionIfNeeded()
        ensureExactAlarmPermission()

        setContent {
            CalendarAppTheme {
                CalendarApp()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // Синхронізація з сервером при кожному поверненні в застосунок (помилки мережі не фатальні)
        val syncManager = (application as CalendarApplication).syncManager
        lifecycleScope.launch { syncManager.sync() }
    }

    /**
     * On Android 13+ (API 33) notifications require the POST_NOTIFICATIONS runtime permission.
     * Without it, reminder notifications are silently dropped.
     */
    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    /**
     * On Android 12+ (API 31) exact alarms require the SCHEDULE_EXACT_ALARM permission, which
     * the user must grant via system settings. If it is not granted, the scheduler silently
     * skips scheduling, so we send the user to the settings screen to enable it.
     */
    private fun ensureExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            if (!alarmManager.canScheduleExactAlarms()) {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:$packageName")
                }
                runCatching { startActivity(intent) }
            }
        }
    }
}
