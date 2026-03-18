package com.betona.jebudo.data.local

import android.content.Context
import android.content.SharedPreferences
import com.betona.jebudo.domain.SoundCatalog
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs: SharedPreferences = context.getSharedPreferences("jebudo_settings", Context.MODE_PRIVATE)

    // ── 기본 알람 소리 ──
    var defaultSoundId: String
        get() = prefs.getString("default_sound_id", SoundCatalog.DEFAULT_SOUND_ID) ?: SoundCatalog.DEFAULT_SOUND_ID
        set(value) = prefs.edit().putString("default_sound_id", value).apply()

    var vibrationEnabled: Boolean
        get() = prefs.getBoolean("vibration_enabled", true)
        set(value) = prefs.edit().putBoolean("vibration_enabled", value).apply()

    // ── 취침시간 알람 금지 ──
    var quietHoursEnabled: Boolean
        get() = prefs.getBoolean("quiet_hours_enabled", false)
        set(value) = prefs.edit().putBoolean("quiet_hours_enabled", value).apply()

    var quietHoursStart: Int // 분 단위 (예: 23*60=1380 = 23:00)
        get() = prefs.getInt("quiet_hours_start", 23 * 60)
        set(value) = prefs.edit().putInt("quiet_hours_start", value).apply()

    var quietHoursEnd: Int // 분 단위 (예: 7*60=420 = 07:00)
        get() = prefs.getInt("quiet_hours_end", 7 * 60)
        set(value) = prefs.edit().putInt("quiet_hours_end", value).apply()

    // ── 매일 반복 알람 ──
    var dailyRepeatEnabled: Boolean
        get() = prefs.getBoolean("daily_repeat_enabled", false)
        set(value) = prefs.edit().putBoolean("daily_repeat_enabled", value).apply()

    // 반복알람 각 슬롯 ON/OFF + 오프셋(분)
    fun isDailySlotEnabled(slot: String): Boolean = prefs.getBoolean("daily_${slot}_enabled", false)
    fun setDailySlotEnabled(slot: String, enabled: Boolean) = prefs.edit().putBoolean("daily_${slot}_enabled", enabled).apply()

    fun getDailySlotOffset(slot: String): Int = prefs.getInt("daily_${slot}_offset", -30) // 기본 30분 전
    fun setDailySlotOffset(slot: String, offset: Int) = prefs.edit().putInt("daily_${slot}_offset", offset).apply()

    fun getDailySlotMode(slot: String): String = prefs.getString("daily_${slot}_mode", "alarm") ?: "alarm"
    fun setDailySlotMode(slot: String, mode: String) = prefs.edit().putString("daily_${slot}_mode", mode).apply()

    // ── 유틸 ──
    fun formatMinutes(totalMinutes: Int): String {
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        return "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}"
    }

    fun isInQuietHours(minuteOfDay: Int): Boolean {
        if (!quietHoursEnabled) return false
        val start = quietHoursStart
        val end = quietHoursEnd
        return if (start < end) {
            minuteOfDay in start until end
        } else {
            // 자정 넘김 (예: 23:00 ~ 07:00)
            minuteOfDay >= start || minuteOfDay < end
        }
    }
}
