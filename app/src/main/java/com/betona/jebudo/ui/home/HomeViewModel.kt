package com.betona.jebudo.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.betona.jebudo.alarm.AlarmScheduler
import com.betona.jebudo.data.model.DayWeather
import com.betona.jebudo.data.model.TideAlarm
import com.betona.jebudo.data.model.TideEntry
import com.betona.jebudo.data.model.TideStatus
import com.betona.jebudo.data.repository.AlarmRepository
import com.betona.jebudo.data.repository.TideRepository
import com.betona.jebudo.data.repository.WeatherRepository
import com.betona.jebudo.domain.SoundCatalog
import com.betona.jebudo.domain.TideCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

data class HomeUiState(
    val todayEntry: TideEntry? = null,
    val yesterdayEntry: TideEntry? = null,
    val tideStatus: TideStatus = TideStatus(false, "unknown", "로딩 중..."),
    val forecastEntries: List<TideEntry> = emptyList(),
    val weekForecast: List<DayWeather> = emptyList(),
    val todayWeather: DayWeather? = null,
    val videoAssetPath: String = "video/hero-closed.mp4"
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    val tideRepository: TideRepository,
    private val weatherRepository: WeatherRepository,
    private val alarmRepository: AlarmRepository,
    private val alarmScheduler: AlarmScheduler
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadData()
        startTicker()
        viewModelScope.launch {
            // 새 연도 물때가 GitHub에 올라왔으면 받아서 화면 갱신
            if (tideRepository.refreshFromRemote()) loadTide()
        }
    }

    private fun loadData() {
        loadTide()
        loadWeather()
    }

    private fun loadTide() {
        viewModelScope.launch {
            val now = Calendar.getInstance()
            val todayStr = TideCalculator.toDateStr(now)

            val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, -1) }
            val yesterdayStr = TideCalculator.toDateStr(yesterday)

            val todayEntry = tideRepository.findEntry(todayStr)
            val yesterdayEntry = tideRepository.findEntry(yesterdayStr)

            val forecastEntries = mutableListOf<TideEntry>()
            for (i in 0 until 16) {
                val d = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, i) }
                tideRepository.findEntry(TideCalculator.toDateStr(d))?.let { forecastEntries.add(it) }
            }

            val status = TideCalculator.getTideStatus(todayEntry, now, yesterdayEntry)

            _uiState.value = _uiState.value.copy(
                todayEntry = todayEntry,
                yesterdayEntry = yesterdayEntry,
                tideStatus = status,
                forecastEntries = forecastEntries,
                videoAssetPath = if (status.isOpen) "video/hero-open.mp4" else "video/hero-closed.mp4"
            )
        }
    }

    private fun loadWeather() {
        viewModelScope.launch {
            val forecast = weatherRepository.getWeekForecast()
            val todayStr = TideCalculator.toDateStr()
            _uiState.value = _uiState.value.copy(
                weekForecast = forecast,
                todayWeather = forecast.find { it.date == todayStr }
            )
        }
    }

    private fun startTicker() {
        viewModelScope.launch {
            while (true) {
                delay(60_000)
                val now = Calendar.getInstance()
                val entry = _uiState.value.todayEntry
                val yesterday = _uiState.value.yesterdayEntry
                val status = TideCalculator.getTideStatus(entry, now, yesterday)
                _uiState.value = _uiState.value.copy(
                    tideStatus = status,
                    videoAssetPath = if (status.isOpen) "video/hero-open.mp4" else "video/hero-closed.mp4"
                )
            }
        }
    }

    fun setAlarmForDate(date: String, session: Int, type: String, offsetMinutes: Int, soundId: String) {
        viewModelScope.launch {
            val entry = tideRepository.findEntry(date) ?: return@launch
            val targetTime = when {
                session == 1 && type == "open" -> entry.s1Open
                session == 1 && type == "close" -> entry.s1Close
                session == 2 && type == "open" -> entry.s2Open
                session == 2 && type == "close" -> entry.s2Close
                else -> null
            } ?: return@launch

            val alarm = TideAlarm(
                id = TideCalculator.makeAlarmId(date, session, type, offsetMinutes),
                date = date,
                session = session,
                type = type,
                targetTime = targetTime,
                offsetMinutes = offsetMinutes,
                triggerTimeMillis = TideCalculator.calcTriggerTimeMillis(date, targetTime, offsetMinutes),
                soundId = soundId
            )
            alarmRepository.upsertAlarm(alarm)
            alarmScheduler.schedule(alarm)
        }
    }
}
