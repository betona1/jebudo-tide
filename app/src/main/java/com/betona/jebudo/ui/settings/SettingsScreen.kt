package com.betona.jebudo.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.launch
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.betona.jebudo.ui.alarm.SoundPickerDialog
import com.betona.jebudo.ui.theme.*

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    var showSoundPicker by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        // Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Sea900, Sea700.copy(alpha = 0.3f), Color.Transparent)))
                    .padding(horizontal = 20.dp, vertical = 24.dp)
            ) {
                Column {
                    Text("설정", style = MaterialTheme.typography.displayLarge.copy(fontSize = 28.sp))
                    Spacer(Modifier.height(4.dp))
                    Text("알람 소리, 진동, 취침시간 등을 설정합니다", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // ═══ 알람 소리 ═══
        item {
            SettingSection(icon = Icons.Filled.MusicNote, title = "알람 소리", iconColor = Sunset700)
        }
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(20.dp)) {
                    OutlinedCard(onClick = { showSoundPicker = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.GraphicEq, null, tint = Sunset700, modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("기본 알람 소리", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                    Text(state.defaultSoundName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Icon(Icons.Filled.ChevronRight, null, tint = MaterialTheme.colorScheme.outline)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Vibration, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(12.dp))
                            Text("진동", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        }
                        Switch(checked = state.vibrationEnabled, onCheckedChange = viewModel::setVibrationEnabled)
                    }
                }
            }
        }

        // ═══ 취침시간 ═══
        item { Spacer(Modifier.height(8.dp)) }
        item {
            SettingSection(icon = Icons.Outlined.Bedtime, title = "취침시간 알람 금지", iconColor = Color(0xFF7E57C2))
        }
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("취침시간 알람 끄기", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Switch(checked = state.quietHoursEnabled, onCheckedChange = viewModel::toggleQuietHours)
                    }
                    if (state.quietHoursEnabled) {
                        Spacer(Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("시작", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.outline)
                                Text(state.quietHoursStart, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                            }
                            Text("~", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.outline)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("종료", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.outline)
                                Text(state.quietHoursEnd, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("이 시간대에는 알람이 울리지 않습니다", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
                    }
                }
            }
        }

        // ═══ 매일 반복 ═══
        item { Spacer(Modifier.height(8.dp)) }
        item {
            SettingSection(icon = Icons.Filled.Repeat, title = "매일 반복 알람", iconColor = StatusOpen)
        }
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("매일 자동 알람", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Switch(checked = state.dailyRepeatEnabled, onCheckedChange = viewModel::toggleDailyRepeat)
                    }
                    Text("매일 오늘의 물때에 맞춰 자동 알람 예약", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
                }
            }
        }

        // ═══ 앱 정보 + 업데이트 ═══
        item { Spacer(Modifier.height(8.dp)) }
        item {
            SettingSection(icon = Icons.Filled.SystemUpdate, title = "앱 업데이트", iconColor = StatusOpen)
        }
        item {
            val context = androidx.compose.ui.platform.LocalContext.current
            var checking by remember { mutableStateOf(false) }
            var updateResult by remember { mutableStateOf<com.betona.jebudo.update.UpdateInfo?>(null) }
            var noUpdate by remember { mutableStateOf(false) }
            val scope = rememberCoroutineScope()

            val currentVersion = remember {
                try {
                    context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0"
                } catch (_: Exception) { "1.0" }
            }

            ElevatedCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("현재 버전", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            Text("v$currentVersion", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                checking = true
                                noUpdate = false
                                scope.launch {
                                    val info = com.betona.jebudo.update.UpdateChecker.checkForUpdate(context)
                                    checking = false
                                    if (info != null && info.hasUpdate) {
                                        updateResult = info
                                    } else {
                                        noUpdate = true
                                    }
                                }
                            },
                            enabled = !checking,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (checking) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(if (checking) "확인 중..." else "업데이트 확인")
                        }
                    }
                    if (noUpdate) {
                        Spacer(Modifier.height(8.dp))
                        Text("최신 버전입니다!", style = MaterialTheme.typography.bodyMedium, color = StatusOpen)
                    }
                }
            }

            // Update dialog
            updateResult?.let { info ->
                com.betona.jebudo.update.UpdateDialog(
                    updateInfo = info,
                    onUpdate = {
                        com.betona.jebudo.update.UpdateDownloader.downloadAndInstall(context, info.downloadUrl, info.latestVersion)
                        updateResult = null
                    },
                    onDismiss = { updateResult = null }
                )
            }
        }

        // Info
        item {
            Spacer(Modifier.height(16.dp))
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Outlined.Info, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Text("알람 설정은 알람 탭에서 관리합니다.\n앱이 꺼져 있어도 알람이 울립니다.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 22.sp)
                }
            }
        }
    }

    if (showSoundPicker) {
        SoundPickerDialog(
            currentSoundId = state.defaultSoundId,
            onSelect = { viewModel.setDefaultSound(it); showSoundPicker = false },
            onDismiss = { showSoundPicker = false }
        )
    }
}

@Composable
private fun SettingSection(icon: ImageVector, title: String, iconColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(iconColor.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) { Icon(icon, null, tint = iconColor, modifier = Modifier.size(22.dp)) }
        Spacer(Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}
