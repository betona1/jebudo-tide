package com.betona.jebudo.alarm

import com.betona.jebudo.data.local.SettingsRepository
import com.betona.jebudo.data.model.TideAlarm
import com.betona.jebudo.data.repository.AlarmRepository
import com.betona.jebudo.data.repository.TideRepository
import com.betona.jebudo.domain.TideCalculator
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DailyAlarmScheduler @Inject constructor(
    private val tideRepository: TideRepository,
    private val alarmRepository: AlarmRepository,
    private val alarmScheduler: AlarmScheduler,
    private val settings: SettingsRepository
) {
    suspend fun scheduleToday() {
        if (!settings.dailyRepeatEnabled) return

        val now = Calendar.getInstance()
        val todayStr = TideCalculator.toDateStr(now)
        val entry = tideRepository.findEntry(todayStr) ?: return

        if (entry.isAllday) return

        val soundId = settings.defaultSoundId
        val slots = listOf("1s" to entry.s1Open, "1e" to entry.s1Close, "2s" to entry.s2Open, "2e" to entry.s2Close)

        for ((slotKey, time) in slots) {
            if (time == null) continue
            if (!settings.isDailySlotEnabled(slotKey)) continue

            val offset = settings.getDailySlotOffset(slotKey) // negative = before
            val mode = settings.getDailySlotMode(slotKey)
            val minutesBefore = if (offset < 0) -offset else -offset

            val triggerMillis = TideCalculator.calcTriggerTimeMillis(todayStr, time, minutesBefore)
            if (triggerMillis <= now.timeInMillis) continue

            // Check quiet hours
            val triggerCal = Calendar.getInstance().apply { timeInMillis = triggerMillis }
            val triggerMinOfDay = triggerCal.get(Calendar.HOUR_OF_DAY) * 60 + triggerCal.get(Calendar.MINUTE)
            if (settings.isInQuietHours(triggerMinOfDay)) continue

            val session = if (slotKey.startsWith("1")) 1 else 2
            val type = if (slotKey.endsWith("s")) "open" else "close"
            val alarmId = "auto-$todayStr-s$session-$type-$minutesBefore"

            val alarm = TideAlarm(
                id = alarmId,
                date = todayStr,
                session = session,
                type = type,
                targetTime = time,
                offsetMinutes = minutesBefore,
                triggerTimeMillis = triggerMillis,
                soundId = if (mode == "alarm") soundId else "__silent__",
                enabled = true,
                fired = false
            )

            alarmRepository.upsertAlarm(alarm)
            alarmScheduler.schedule(alarm)
        }
    }
}
