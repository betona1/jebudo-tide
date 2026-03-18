package com.betona.jebudo.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.betona.jebudo.data.local.TideDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = androidx.room.Room.databaseBuilder(
                    context.applicationContext,
                    TideDatabase::class.java,
                    "tide_db"
                ).build()

                val scheduler = AlarmScheduler(context)
                val alarms = db.alarmDao().getActiveAlarms()
                alarms.forEach { alarm ->
                    scheduler.schedule(alarm)
                }
            } catch (_: Exception) {}
        }
    }
}
