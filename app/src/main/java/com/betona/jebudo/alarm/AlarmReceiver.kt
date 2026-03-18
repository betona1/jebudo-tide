package com.betona.jebudo.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.betona.jebudo.MainActivity
import com.betona.jebudo.R
import com.betona.jebudo.data.local.TideDatabase
import com.betona.jebudo.domain.SoundCatalog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {

    companion object {
        const val CHANNEL_ALARM = "jebudo_alarm"
        const val CHANNEL_NOTIFY = "jebudo_notification"
        const val ACTION_DISMISS = "com.betona.jebudo.DISMISS_ALARM"

        // Static MediaPlayer reference so dismiss can stop it
        var activePlayer: MediaPlayer? = null

        fun stopActivePlayer() {
            try { activePlayer?.stop() } catch (_: Exception) {}
            try { activePlayer?.release() } catch (_: Exception) {}
            activePlayer = null
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        // Handle dismiss action
        if (intent.action == ACTION_DISMISS) {
            stopActivePlayer()
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancelAll()
            return
        }

        val alarmId = intent.getStringExtra("alarm_id") ?: return
        val soundId = intent.getStringExtra("sound_id") ?: SoundCatalog.DEFAULT_SOUND_ID
        val session = intent.getIntExtra("session", 1)
        val type = intent.getStringExtra("type") ?: "open"
        val targetTime = intent.getStringExtra("target_time") ?: ""
        val offsetMin = intent.getIntExtra("offset_minutes", 0)

        val isSilent = soundId == "__silent__"

        // Wake screen
        val wakeLock = (context.getSystemService(Context.POWER_SERVICE) as PowerManager)
            .newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "jebudo:alarm"
            )
        wakeLock.acquire(30_000L)

        createNotificationChannels(context)

        // Build message
        val sessionLabel = "${session}차"
        val title: String
        val body: String

        if (type == "open") {
            title = "제부로 - ${sessionLabel} 바닷길 열림 알림"
            body = if (offsetMin > 0) {
                "${sessionLabel} 열리는 시간이 ${offsetMin}분 남았습니다.\n서둘러 준비해주세요!"
            } else {
                "${sessionLabel} 바닷길이 ${targetTime}에 열립니다.\n서둘러 준비해주세요!"
            }
        } else {
            title = "제부로 - ${sessionLabel} 바닷길 닫힘 알림"
            body = if (offsetMin > 0) {
                "${sessionLabel} 닫히는 시간 ${offsetMin}분 전입니다.\n서둘러 주세요!"
            } else {
                "${sessionLabel} 바닷길이 ${targetTime}에 닫힙니다.\n서둘러 주세요!"
            }
        }

        // Tap action → open app
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val tapPending = PendingIntent.getActivity(
            context, alarmId.hashCode(), tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (isSilent) {
            // ═══ 알림만 모드: 간단한 노티피케이션 ═══
            val notification = NotificationCompat.Builder(context, CHANNEL_NOTIFY)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(tapPending)
                .setSound(null)
                .build()

            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(alarmId.hashCode(), notification)
        } else {
            // ═══ 알람 모드: 소리 + 진동 + 해제 버튼 ═══
            playSoundSafely(context, soundId)
            vibrate(context)

            // Dismiss action button
            val dismissIntent = Intent(context, AlarmReceiver::class.java).apply {
                action = ACTION_DISMISS
            }
            val dismissPending = PendingIntent.getBroadcast(
                context, (alarmId.hashCode() + 1), dismissIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ALARM)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOngoing(true) // 스와이프로 지울 수 없음
                .setAutoCancel(false)
                .setContentIntent(tapPending)
                .addAction(R.drawable.ic_launcher_foreground, "알람 해제", dismissPending)
                .setFullScreenIntent(tapPending, true) // 전체화면 알림 (잠금화면)
                .build()

            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(alarmId.hashCode(), notification)
        }

        // Mark as fired
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = androidx.room.Room.databaseBuilder(
                    context.applicationContext,
                    TideDatabase::class.java,
                    "tide_db"
                ).build()
                db.alarmDao().markFired(alarmId)
            } catch (_: Exception) {
            } finally {
                wakeLock.release()
                pendingResult.finish()
            }
        }
    }

    private fun playSoundSafely(context: Context, soundId: String) {
        stopActivePlayer() // 이전 재생 정리

        try {
            val soundUri = SoundCatalog.getUriById(context, soundId)
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(context, soundUri)
                isLooping = true // 해제 버튼 누를 때까지 반복
                setVolume(1.0f, 1.0f)
                prepare()
                setOnErrorListener { mp, _, _ -> try { mp.release() } catch (_: Exception) {}; true }
                start()
            }
            activePlayer = player

            // 안전장치: 60초 후 자동 정지
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                stopActivePlayer()
            }, 60_000)
        } catch (e: Exception) {
            try {
                val defaultUri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_ALARM)
                val ringtone = android.media.RingtoneManager.getRingtone(context, defaultUri)
                ringtone?.play()
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    try { ringtone?.stop() } catch (_: Exception) {}
                }, 60_000)
            } catch (_: Exception) {}
        }
    }

    private fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val alarmChannel = NotificationChannel(
                CHANNEL_ALARM, "물때 알람",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "바닷길 물때 알람 (소리+진동+해제버튼)"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500, 200, 500)
                setBypassDnd(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(alarmChannel)

            val notifyChannel = NotificationChannel(
                CHANNEL_NOTIFY, "물때 알림",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "바닷길 물때 알림 (조용히)"
                setSound(null, null)
                enableVibration(false)
            }
            manager.createNotificationChannel(notifyChannel)
        }
    }

    private fun vibrate(context: Context) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 500, 200, 500, 200, 500), 0))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(longArrayOf(0, 500, 200, 500, 200, 500), 0)
        }
    }
}
