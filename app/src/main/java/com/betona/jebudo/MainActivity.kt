package com.betona.jebudo

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.betona.jebudo.alarm.DailyAlarmScheduler
import com.betona.jebudo.ui.navigation.JebudoNavHost
import com.betona.jebudo.ui.theme.JebudoTheme
import com.betona.jebudo.update.UpdateChecker
import com.betona.jebudo.update.UpdateDialog
import com.betona.jebudo.update.UpdateDownloader
import com.betona.jebudo.update.UpdateInfo
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var dailyAlarmScheduler: DailyAlarmScheduler

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        requestNotificationPermission()
        requestExactAlarmPermission()

        CoroutineScope(Dispatchers.IO).launch {
            dailyAlarmScheduler.scheduleToday()
        }

        setContent {
            JebudoTheme {
                var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }

                // Check for update on launch
                LaunchedEffect(Unit) {
                    val info = UpdateChecker.checkForUpdate(this@MainActivity)
                    if (info != null && info.hasUpdate) {
                        updateInfo = info
                    }
                }

                Surface(modifier = Modifier.fillMaxSize()) {
                    JebudoNavHost()
                }

                // Update dialog
                updateInfo?.let { info ->
                    UpdateDialog(
                        updateInfo = info,
                        onUpdate = {
                            UpdateDownloader.downloadAndInstall(
                                this@MainActivity,
                                info.downloadUrl,
                                info.latestVersion
                            )
                            updateInfo = null
                        },
                        onDismiss = { updateInfo = null }
                    )
                }
            }
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this, Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun requestExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            if (!alarmManager.canScheduleExactAlarms()) {
                try {
                    startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                } catch (_: Exception) {}
            }
        }
    }
}
