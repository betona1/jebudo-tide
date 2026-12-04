package com.betona.jebudo.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.betona.jebudo.alarm.AlarmScheduler
import com.betona.jebudo.data.model.DayWeather
import com.betona.jebudo.data.model.TideAlarm
import com.betona.jebudo.data.model.TideEntry
import com.betona.jebudo.data.repository.AlarmRepository
import com.betona.jebudo.data.repository.TideRepository
import com.betona.jebudo.data.repository.WeatherRepository
import com.betona.jebudo.domain.TideCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

enum class CalendarViewMode { CALENDAR, LIST, EXPANDED, SENIOR }

data class CalendarUiState(
    val year: Int = Calendar.getInstance().get(Calendar.YEAR),
    val month: Int = Calendar.getInstance().get(Calendar.MONTH) + 1,
    val monthEntries: List<TideEntry> = emptyList(),
    /** 전달 마지막 날 (1일 칸의 자정 넘김 통제시간 계산용) */
    val prevMonthLastEntry: TideEntry? = null,
    val selectedEntry: TideEntry? = null,
    val viewMode: CalendarViewMode = CalendarViewMode.CALENDAR,
    val weatherMap: Map<String, DayWeather> = emptyMap()
)

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val tideRepository: TideRepository,
    private val alarmRepository: AlarmRepository,
    private val alarmScheduler: AlarmScheduler,
    private val weatherRepository: WeatherRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    /** 물때 데이터가 없는 달/날짜를 눌렀을 때 화면에 토스트 띄우는 이벤트 */
    private val _noDataEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val noDataEvent: SharedFlow<Unit> = _noDataEvent.asSharedFlow()

    init {
        loadMonth()
        loadWeather()
    }

    private fun loadMonth() {
        val state = _uiState.value
        val entries = tideRepository.getMonthEntries(state.year, state.month)
        val first = Calendar.getInstance().apply {
            set(state.year, state.month - 1, 1)
            add(Calendar.DAY_OF_MONTH, -1)
        }
        val prevLast = tideRepository.findEntry(TideCalculator.toDateStr(first))
        _uiState.value = state.copy(monthEntries = entries, prevMonthLastEntry = prevLast)
    }

    private fun loadWeather() {
        viewModelScope.launch {
            val forecast = weatherRepository.getWeekForecast()
            val map = forecast.associateBy { it.date }
            _uiState.value = _uiState.value.copy(weatherMap = map)
        }
    }

    fun navigateMonth(delta: Int) {
        val state = _uiState.value
        var newMonth = state.month + delta
        var newYear = state.year
        if (newMonth > 12) { newMonth = 1; newYear++ }
        if (newMonth < 1) { newMonth = 12; newYear-- }
        _uiState.value = state.copy(year = newYear, month = newMonth, selectedEntry = null)
        loadMonth()
        if (_uiState.value.monthEntries.isEmpty()) notifyNoData()
    }

    fun selectDate(entry: TideEntry) {
        _uiState.value = _uiState.value.copy(selectedEntry = entry)
    }

    /** 데이터 없는 날짜 클릭 */
    fun notifyNoData() {
        _noDataEvent.tryEmit(Unit)
    }

    fun clearSelection() {
        _uiState.value = _uiState.value.copy(selectedEntry = null)
    }

    fun setViewMode(mode: CalendarViewMode) {
        _uiState.value = _uiState.value.copy(viewMode = mode)
    }

    fun setAlarm(session: Int, type: String, offsetMinutes: Int, soundId: String) {
        val entry = _uiState.value.selectedEntry ?: return
        val targetTime = when {
            session == 1 && type == "open" -> entry.s1Open
            session == 1 && type == "close" -> entry.s1Close
            session == 2 && type == "open" -> entry.s2Open
            session == 2 && type == "close" -> entry.s2Close
            else -> null
        } ?: return

        viewModelScope.launch {
            val alarm = TideAlarm(
                id = TideCalculator.makeAlarmId(entry.date, session, type, offsetMinutes),
                date = entry.date,
                session = session,
                type = type,
                targetTime = targetTime,
                offsetMinutes = offsetMinutes,
                triggerTimeMillis = TideCalculator.calcTriggerTimeMillis(entry.date, targetTime, offsetMinutes),
                soundId = soundId
            )
            alarmRepository.upsertAlarm(alarm)
            alarmScheduler.schedule(alarm)
        }
    }
}
