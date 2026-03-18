package com.betona.jebudo.ui.alarm

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.betona.jebudo.data.model.TideEntry
import com.betona.jebudo.domain.SoundCatalog
import com.betona.jebudo.domain.TideCalculator
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmSettingSheet(
    date: String,
    tideEntry: TideEntry,
    onDismiss: () -> Unit,
    onSetAlarm: (session: Int, type: String, offsetMinutes: Int, soundId: String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var selectedSession by remember { mutableIntStateOf(1) }
    var selectedType by remember { mutableStateOf("open") }
    var offsetMinutes by remember { mutableFloatStateOf(30f) }
    var soundId by remember { mutableStateOf(SoundCatalog.DEFAULT_SOUND_ID) }
    var showSoundPicker by remember { mutableStateOf(false) }

    val sessions = buildList {
        if (tideEntry.s1Open != null) add(Triple(1, "open", "1차 열림 ${tideEntry.s1Open}"))
        if (tideEntry.s1Close != null) add(Triple(1, "close", "1차 마감 ${tideEntry.s1Close}"))
        if (tideEntry.s2Open != null) add(Triple(2, "open", "2차 열림 ${tideEntry.s2Open}"))
        if (tideEntry.s2Close != null) add(Triple(2, "close", "2차 마감 ${tideEntry.s2Close}"))
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Text(
                "$date 알람 설정",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(16.dp))

            // Session selection
            Text("알람 대상", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            sessions.forEach { (session, type, label) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selectedSession == session && selectedType == type,
                        onClick = { selectedSession = session; selectedType = type }
                    )
                    Text(label, style = MaterialTheme.typography.bodyLarge)
                }
            }

            Spacer(Modifier.height(16.dp))

            // Offset slider
            Text(
                "알림 시간: ${offsetMinutes.roundToInt()}분 전",
                style = MaterialTheme.typography.labelLarge
            )
            Slider(
                value = offsetMinutes,
                onValueChange = { offsetMinutes = it },
                valueRange = 5f..60f,
                steps = 10
            )

            Spacer(Modifier.height(12.dp))

            // Sound selection
            val sound = SoundCatalog.getById(context, soundId)
            OutlinedButton(
                onClick = { showSoundPicker = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("알람 소리: ${sound.name}")
            }

            Spacer(Modifier.height(20.dp))

            // Confirm button
            Button(
                onClick = {
                    onSetAlarm(selectedSession, selectedType, offsetMinutes.roundToInt(), soundId)
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("알람 설정", style = MaterialTheme.typography.titleMedium)
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showSoundPicker) {
        SoundPickerDialog(
            currentSoundId = soundId,
            onSelect = { soundId = it; showSoundPicker = false },
            onDismiss = { showSoundPicker = false }
        )
    }
}
