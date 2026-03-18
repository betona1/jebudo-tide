package com.betona.jebudo.ui.alarmdesk

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.betona.jebudo.alarm.AlarmScheduler
import com.betona.jebudo.data.local.SettingsRepository
import com.betona.jebudo.data.model.TideAlarm
import com.betona.jebudo.data.model.TideEntry
import com.betona.jebudo.data.repository.AlarmRepository
import com.betona.jebudo.data.repository.TideRepository
import com.betona.jebudo.domain.SoundCatalog
import com.betona.jebudo.domain.TideCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

data class AlarmSlot(
    val key: String,          // "1s", "1e", "2s", "2e"
    val label: String,        // "1차 열림", "1차 닫힘" etc
    val time: String?,        // "05:33" or null
    val isPast: Boolean,      // 이미 지난 시간
    val offsetMinutes: Int,   // -180 ~ +180 (음수=전, 양수=후)
    val enabled: Boolean,
    val mode: String,         // "alarm" or "notification"
    val alarmId: String?      // 설정된 알람 ID
)

data class AlarmDeskUiState(
    // 오늘 알람
    val todayDate: String = "",
    val todayEntry: TideEntry? = null,
    val todaySlots: List<AlarmSlot> = emptyList(),
    // 날짜 알람
    val pickedDate: String = "",
    val pickedEntry: TideEntry? = null,
    val pickedSlots: List<AlarmSlot> = emptyList(),
    // 반복 알람
    val dailyRepeatEnabled: Boolean = false,
    val dailySlots: List<AlarmSlot> = emptyList(),
    // 취침시간
    val quietHoursEnabled: Boolean = false,
    val quietHoursStart: String = "23:00",
    val quietHoursEnd: String = "07:00",
    // 활성 알람 목록
    val activeAlarms: List<TideAlarm> = emptyList(),
    // 알람소리
    val soundName: String = "기본 알람"
)

@HiltViewModel
class AlarmDeskViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    val tideRepository: TideRepository,
    private val alarmRepository: AlarmRepository,
    private val alarmScheduler: AlarmScheduler,
    private val settings: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AlarmDeskUiState())
    val uiState: StateFlow<AlarmDeskUiState> = _uiState.asStateFlow()

    init {
        loadToday()
        loadSettings()
        loadActiveAlarms()
    }

    private fun loadToday() {
        val now = Calendar.getInstance()
        val todayStr = TideCalculator.toDateStr(now)
        val entry = tideRepository.findEntry(todayStr)
        val currentMins = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)

        _uiState.value = _uiState.value.copy(
            todayDate = todayStr,
            todayEntry = entry,
            todaySlots = buildSlots(entry, currentMins)
        )
    }

    fun pickDate(dateStr: String) {
        val entry = tideRepository.findEntry(dateStr)
        _uiState.value = _uiState.value.copy(
            pickedDate = dateStr,
            pickedEntry = entry,
            pickedSlots = buildSlots(entry, -1) // -1 = no past check
        )
    }

    fun navigatePickedDate(delta: Int) {
        val current = _uiState.value.pickedDate.ifEmpty { _uiState.value.todayDate }
        val parts = current.split("-")
        val cal = Calendar.getInstance().apply {
            set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt())
            add(Calendar.DAY_OF_MONTH, delta)
        }
        pickDate(TideCalculator.toDateStr(cal))
    }

    private fun buildSlots(entry: TideEntry?, currentMins: Int): List<AlarmSlot> {
        if (entry == null || entry.isAllday) return emptyList()
        return listOfNotNull(
            entry.s1Open?.let {
                AlarmSlot("1s", "1차 열림", it, currentMins >= 0 && currentMins > toMins(it), -30, false, "alarm", null)
            },
            entry.s1Close?.let {
                AlarmSlot("1e", "1차 닫힘", it, currentMins >= 0 && currentMins > toMins(it), -30, false, "alarm", null)
            },
            entry.s2Open?.let {
                AlarmSlot("2s", "2차 열림", it, currentMins >= 0 && currentMins > toMins(it), -30, false, "alarm", null)
            },
            entry.s2Close?.let {
                val mins = toMins(it)
                val s2Open = entry.s2Open?.let { o -> toMins(o) } ?: 0
                // 자정 넘김: s2Close < s2Open이면 다음날이므로 past 체크 불가
                val isPast = if (mins < s2Open) false else (currentMins >= 0 && currentMins > mins)
                AlarmSlot("2e", "2차 닫힘", it, isPast, -30, false, "alarm", null)
            }
        )
    }

    private fun toMins(t: String): Int {
        val p = t.split(":")
        return p[0].toInt() * 60 + p[1].toInt()
    }

    fun setAlarm(date: String, slot: AlarmSlot) {
        val entry = if (date == _uiState.value.todayDate) _uiState.value.todayEntry else _uiState.value.pickedEntry
        entry ?: return
        val targetTime = slot.time ?: return

        val session = if (slot.key.startsWith("1")) 1 else 2
        val type = if (slot.key.endsWith("s")) "open" else "close"

        viewModelScope.launch {
            val soundId = if (slot.mode == "alarm") settings.defaultSoundId else "__silent__"
            val alarm = TideAlarm(
                id = TideCalculator.makeAlarmId(date, session, type, slot.offsetMinutes),
                date = date,
                session = session,
                type = type,
                targetTime = targetTime,
                offsetMinutes = if (slot.offsetMinutes < 0) -slot.offsetMinutes else 0,
                triggerTimeMillis = TideCalculator.calcTriggerTimeMillis(date, targetTime, if (slot.offsetMinutes < 0) -slot.offsetMinutes else -slot.offsetMinutes),
                soundId = soundId
            )
            alarmRepository.upsertAlarm(alarm)
            alarmScheduler.schedule(alarm)
            loadActiveAlarms()
        }
    }

    fun cancelAlarm(alarmId: String) {
        viewModelScope.launch {
            val alarm = alarmRepository.getAlarmById(alarmId)
            if (alarm != null) {
                alarmScheduler.cancel(alarm)
                alarmRepository.deleteAlarm(alarmId)
            }
            loadActiveAlarms()
        }
    }

    private fun loadActiveAlarms() {
        viewModelScope.launch {
            val alarms = alarmRepository.getActiveAlarms()
            _uiState.value = _uiState.value.copy(activeAlarms = alarms)
        }
    }

    private fun loadSettings() {
        val soundName = SoundCatalog.getById(context, settings.defaultSoundId).name
        _uiState.value = _uiState.value.copy(
            dailyRepeatEnabled = settings.dailyRepeatEnabled,
            quietHoursEnabled = settings.quietHoursEnabled,
            quietHoursStart = settings.formatMinutes(settings.quietHoursStart),
            quietHoursEnd = settings.formatMinutes(settings.quietHoursEnd),
            soundName = soundName
        )
    }

    fun toggleQuietHours(enabled: Boolean) {
        settings.quietHoursEnabled = enabled
        _uiState.value = _uiState.value.copy(quietHoursEnabled = enabled)
    }

    fun setQuietHours(startHour: Int, startMin: Int, endHour: Int, endMin: Int) {
        settings.quietHoursStart = startHour * 60 + startMin
        settings.quietHoursEnd = endHour * 60 + endMin
        _uiState.value = _uiState.value.copy(
            quietHoursStart = settings.formatMinutes(settings.quietHoursStart),
            quietHoursEnd = settings.formatMinutes(settings.quietHoursEnd)
        )
    }

    fun toggleDailyRepeat(enabled: Boolean) {
        settings.dailyRepeatEnabled = enabled
        _uiState.value = _uiState.value.copy(dailyRepeatEnabled = enabled)
    }
}
