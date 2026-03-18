package com.betona.jebudo.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.betona.jebudo.alarm.DailyAlarmScheduler
import com.betona.jebudo.data.local.SettingsRepository
import com.betona.jebudo.domain.SoundCatalog
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val defaultSoundId: String = SoundCatalog.DEFAULT_SOUND_ID,
    val defaultSoundName: String = "기본 알람",
    val vibrationEnabled: Boolean = true,
    val quietHoursEnabled: Boolean = false,
    val quietHoursStart: String = "23:00",
    val quietHoursEnd: String = "07:00",
    val dailyRepeatEnabled: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: SettingsRepository,
    private val dailyAlarmScheduler: DailyAlarmScheduler
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init { loadSettings() }

    private fun loadSettings() {
        val soundName = SoundCatalog.getById(context, settings.defaultSoundId).name
        _uiState.value = SettingsUiState(
            defaultSoundId = settings.defaultSoundId,
            defaultSoundName = soundName,
            vibrationEnabled = settings.vibrationEnabled,
            quietHoursEnabled = settings.quietHoursEnabled,
            quietHoursStart = settings.formatMinutes(settings.quietHoursStart),
            quietHoursEnd = settings.formatMinutes(settings.quietHoursEnd),
            dailyRepeatEnabled = settings.dailyRepeatEnabled
        )
    }

    fun setDefaultSound(soundId: String) {
        settings.defaultSoundId = soundId
        val name = SoundCatalog.getById(context, soundId).name
        _uiState.value = _uiState.value.copy(defaultSoundId = soundId, defaultSoundName = name)
    }

    fun setVibrationEnabled(enabled: Boolean) {
        settings.vibrationEnabled = enabled
        _uiState.value = _uiState.value.copy(vibrationEnabled = enabled)
    }

    fun toggleQuietHours(enabled: Boolean) {
        settings.quietHoursEnabled = enabled
        _uiState.value = _uiState.value.copy(quietHoursEnabled = enabled)
    }

    fun toggleDailyRepeat(enabled: Boolean) {
        settings.dailyRepeatEnabled = enabled
        _uiState.value = _uiState.value.copy(dailyRepeatEnabled = enabled)
        if (enabled) reschedule()
    }

    private fun reschedule() {
        viewModelScope.launch { dailyAlarmScheduler.scheduleToday() }
    }
}
