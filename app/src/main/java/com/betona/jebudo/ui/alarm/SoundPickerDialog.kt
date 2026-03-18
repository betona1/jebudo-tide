package com.betona.jebudo.ui.alarm

import android.media.RingtoneManager
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.betona.jebudo.domain.SoundCatalog
import com.betona.jebudo.domain.SoundCategory
import com.betona.jebudo.ui.theme.Sunset700

@Composable
fun SoundPickerDialog(
    currentSoundId: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0=기본알람, 1=내MP3
    var playingId by remember { mutableStateOf<String?>(null) }
    val ringtoneRef = remember { mutableStateOf<android.media.Ringtone?>(null) }

    // System sounds
    val systemSounds = remember { SoundCatalog.getSystemSounds(context) }
    // Custom MP3 sounds (mutable - can add/remove)
    var customSounds by remember { mutableStateOf(SoundCatalog.getCustomSounds(context)) }

    // MP3 file picker
    val mp3Picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            // Get filename
            val fileName = try {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    cursor.moveToFirst()
                    cursor.getString(nameIndex)?.removeSuffix(".mp3")?.removeSuffix(".MP3")
                        ?.removeSuffix(".wav")?.removeSuffix(".WAV")
                        ?.removeSuffix(".m4a")?.removeSuffix(".ogg")
                        ?: "내 음악"
                } ?: "내 음악"
            } catch (_: Exception) { "내 음악" }

            val id = SoundCatalog.addCustomSound(context, fileName, uri)
            customSounds = SoundCatalog.getCustomSounds(context)
            onSelect(id)
        }
    }

    fun stopPlaying() {
        try { ringtoneRef.value?.stop() } catch (_: Exception) {}
        ringtoneRef.value = null
        playingId = null
    }

    fun playSound(soundId: String) {
        stopPlaying()
        try {
            val uri = SoundCatalog.getUriById(context, soundId)
            val ringtone = RingtoneManager.getRingtone(context, uri)
            ringtone?.play()
            ringtoneRef.value = ringtone
            playingId = soundId
        } catch (_: Exception) {}
    }

    DisposableEffect(Unit) {
        onDispose { stopPlaying() }
    }

    AlertDialog(
        onDismissRequest = { stopPlaying(); onDismiss() },
        title = { Text("알람 소리 선택") },
        text = {
            Column {
                // Two tabs: 기본 알람 / 내 MP3
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { stopPlaying(); selectedTab = 0 },
                        text = { Text("기본 알람 (${systemSounds.size})") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { stopPlaying(); selectedTab = 1 },
                        text = { Text("내 MP3 (${customSounds.size})") }
                    )
                }

                Spacer(Modifier.height(8.dp))

                when (selectedTab) {
                    // ─── 기본 알람 탭 ───
                    0 -> {
                        LazyColumn(modifier = Modifier.height(350.dp)) {
                            items(systemSounds) { sound ->
                                SoundRow(
                                    sound = sound,
                                    isSelected = sound.id == currentSoundId,
                                    isPlaying = playingId == sound.id,
                                    onSelect = { stopPlaying(); onSelect(sound.id) },
                                    onTogglePlay = {
                                        if (playingId == sound.id) stopPlaying()
                                        else playSound(sound.id)
                                    }
                                )
                            }
                        }
                    }

                    // ─── 내 MP3 탭 ───
                    1 -> {
                        // Add MP3 button
                        OutlinedCard(
                            onClick = {
                                mp3Picker.launch(arrayOf("audio/*"))
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Filled.Add, null, tint = Sunset700)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "내 핸드폰에서 MP3 추가",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Sunset700
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        if (customSounds.isEmpty()) {
                            Box(
                                modifier = Modifier.height(200.dp).fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        Icons.Filled.MusicOff, null,
                                        modifier = Modifier.size(48.dp),
                                        tint = MaterialTheme.colorScheme.outline
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        "등록된 MP3가 없습니다",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                    Text(
                                        "위 버튼을 눌러 추가하세요",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                        } else {
                            LazyColumn(modifier = Modifier.height(300.dp)) {
                                items(customSounds) { sound ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { stopPlaying(); onSelect(sound.id) }
                                            .padding(vertical = 8.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (sound.id == currentSoundId) {
                                            Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                        } else {
                                            Icon(Icons.Filled.MusicNote, null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(20.dp))
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            sound.name,
                                            modifier = Modifier.weight(1f),
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = if (sound.id == currentSoundId) FontWeight.Bold else FontWeight.Normal
                                        )
                                        // Play button
                                        IconButton(
                                            onClick = {
                                                if (playingId == sound.id) stopPlaying()
                                                else playSound(sound.id)
                                            },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                if (playingId == sound.id) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                                "미리듣기", modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        // Delete button
                                        IconButton(
                                            onClick = {
                                                stopPlaying()
                                                SoundCatalog.removeCustomSound(context, sound.id)
                                                customSounds = SoundCatalog.getCustomSounds(context)
                                                if (currentSoundId == sound.id) {
                                                    onSelect(SoundCatalog.DEFAULT_SOUND_ID)
                                                }
                                            },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.Delete, "삭제",
                                                modifier = Modifier.size(18.dp),
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { stopPlaying(); onDismiss() }) {
                Text("닫기")
            }
        }
    )
}

@Composable
private fun SoundRow(
    sound: com.betona.jebudo.domain.AlarmSound,
    isSelected: Boolean,
    isPlaying: Boolean,
    onSelect: () -> Unit,
    onTogglePlay: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isSelected) {
            Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        } else {
            Spacer(Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(
            sound.name,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
        IconButton(
            onClick = onTogglePlay,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                "미리듣기", modifier = Modifier.size(20.dp)
            )
        }
    }
}
