package com.betona.jebudo.ui.alarmdesk

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.betona.jebudo.domain.TideCalculator
import com.betona.jebudo.ui.alarm.SoundPickerDialog
import com.betona.jebudo.ui.theme.*
import java.util.Calendar
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmDeskScreen(viewModel: AlarmDeskViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    var showSoundPicker by remember { mutableStateOf(false) }
    var expandedSection by remember { mutableStateOf("today") } // "today", "date", "daily", "quiet"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        // ═══ Header ═══
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Sea900, Sea700.copy(alpha = 0.3f), Color.Transparent)))
                    .padding(20.dp)
            ) {
                Column {
                    Text("알람 관리", style = MaterialTheme.typography.displayLarge.copy(fontSize = 28.sp))
                    Spacer(Modifier.height(4.dp))
                    Text("활성 알람 ${state.activeAlarms.size}개", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // ═══ 알람 소리 설정 ═══
        item {
            OutlinedCard(
                onClick = { showSoundPicker = true },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.MusicNote, null, tint = Sunset700)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("알람 소리", style = MaterialTheme.typography.labelLarge)
                        Text(state.soundName, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
                    }
                    Icon(Icons.Filled.ChevronRight, null, tint = MaterialTheme.colorScheme.outline)
                }
            }
        }

        // ═══ 1. 오늘 알람 ═══
        item {
            SectionCard(
                title = "오늘 알람",
                subtitle = state.todayDate,
                icon = Icons.Filled.Today,
                iconColor = StatusOpen,
                expanded = expandedSection == "today",
                onToggle = { expandedSection = if (expandedSection == "today") "" else "today" }
            ) {
                if (state.todayEntry == null || state.todayEntry!!.isAllday) {
                    Text("오늘은 종일통행이거나 데이터가 없습니다", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(16.dp))
                } else {
                    state.todaySlots.forEach { slot ->
                        AlarmSlotRow(
                            slot = slot,
                            onSetAlarm = { updatedSlot -> viewModel.setAlarm(state.todayDate, updatedSlot) }
                        )
                    }
                }
            }
        }

        // ═══ 2. 날짜 알람 ═══
        item {
            SectionCard(
                title = "날짜 알람",
                subtitle = state.pickedDate.ifEmpty { "날짜를 선택하세요" },
                icon = Icons.Filled.CalendarMonth,
                iconColor = Sea500,
                expanded = expandedSection == "date",
                onToggle = {
                    expandedSection = if (expandedSection == "date") "" else "date"
                    if (state.pickedDate.isEmpty()) viewModel.pickDate(state.todayDate)
                }
            ) {
                // Date navigator
                val parts = state.pickedDate.ifEmpty { state.todayDate }.split("-")
                val dow = run {
                    val cal = Calendar.getInstance()
                    cal.set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt())
                    listOf("일", "월", "화", "수", "목", "금", "토")[cal.get(Calendar.DAY_OF_WEEK) - 1]
                }
                Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { viewModel.navigatePickedDate(-1) }) { Icon(Icons.Filled.ChevronLeft, "이전") }
                        Text("${parts[1].toInt()}월 ${parts[2].toInt()}일 (${dow})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { viewModel.navigatePickedDate(1) }) { Icon(Icons.Filled.ChevronRight, "다음") }
                    }
                }
                Spacer(Modifier.height(8.dp))

                if (state.pickedEntry == null || state.pickedEntry!!.isAllday) {
                    Text("해당일은 종일통행이거나 데이터가 없습니다", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(16.dp))
                } else {
                    state.pickedSlots.forEach { slot ->
                        AlarmSlotRow(
                            slot = slot,
                            onSetAlarm = { updatedSlot -> viewModel.setAlarm(state.pickedDate, updatedSlot) }
                        )
                    }
                }
            }
        }

        // ═══ 3. 매일 반복 알람 ═══
        item {
            SectionCard(
                title = "매일 반복 알람",
                subtitle = if (state.dailyRepeatEnabled) "켜짐" else "꺼짐",
                icon = Icons.Filled.Repeat,
                iconColor = Sunset700,
                expanded = expandedSection == "daily",
                onToggle = { expandedSection = if (expandedSection == "daily") "" else "daily" }
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("매일 자동 알람", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Switch(checked = state.dailyRepeatEnabled, onCheckedChange = { viewModel.toggleDailyRepeat(it) })
                }
                if (state.dailyRepeatEnabled) {
                    Spacer(Modifier.height(4.dp))
                    Text("매일 오늘의 물때 시간에 자동으로 알람이 설정됩니다.\n설정 화면에서 상세 조정 가능합니다.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(horizontal = 12.dp))
                }
            }
        }

        // ═══ 4. 취침시간 알람 금지 ═══
        item {
            SectionCard(
                title = "취침시간 알람 금지",
                subtitle = if (state.quietHoursEnabled) "${state.quietHoursStart} ~ ${state.quietHoursEnd}" else "꺼짐",
                icon = Icons.Outlined.Bedtime,
                iconColor = Color(0xFF7E57C2),
                expanded = expandedSection == "quiet",
                onToggle = { expandedSection = if (expandedSection == "quiet") "" else "quiet" }
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("취침시간 알람 끄기", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Switch(checked = state.quietHoursEnabled, onCheckedChange = { viewModel.toggleQuietHours(it) })
                }
                if (state.quietHoursEnabled) {
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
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
                    Text("이 시간대에는 알람이 울리지 않습니다", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(horizontal = 12.dp))
                }
            }
        }

        // ═══ 5. 활성 알람 대시보드 ═══
        if (state.activeAlarms.isNotEmpty()) {
            item {
                Text("설정된 알람", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 8.dp))
            }
            items(state.activeAlarms) { alarm ->
                ActiveAlarmRow(alarm, onCancel = { viewModel.cancelAlarm(alarm.id) })
            }
        }
    }

    if (showSoundPicker) {
        SoundPickerDialog(
            currentSoundId = state.soundName,
            onSelect = { showSoundPicker = false },
            onDismiss = { showSoundPicker = false }
        )
    }
}

// ──────────────────────────────────────
// Section Card (collapsible)
// ──────────────────────────────────────
@Composable
private fun SectionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        onClick = onToggle
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(iconColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) { Icon(icon, null, tint = iconColor, modifier = Modifier.size(22.dp)) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
                }
                Icon(if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null)
            }
            AnimatedVisibility(visible = expanded, enter = expandVertically(), exit = shrinkVertically()) {
                Column(modifier = Modifier.padding(top = 12.dp)) { content() }
            }
        }
    }
}

// ──────────────────────────────────────
// Alarm Slot Row with offset slider
// ──────────────────────────────────────
@Composable
private fun AlarmSlotRow(
    slot: AlarmSlot,
    onSetAlarm: (AlarmSlot) -> Unit
) {
    if (slot.time == null) return

    var offset by remember(slot.key) { mutableIntStateOf(slot.offsetMinutes) }
    var mode by remember(slot.key) { mutableStateOf(slot.mode) }
    var expanded by remember { mutableStateOf(false) }

    val dotColor = when {
        slot.isPast -> MaterialTheme.colorScheme.outline
        slot.key.endsWith("s") -> StatusOpen
        else -> StatusClosed
    }

    val alarmTimeStr = run {
        val p = slot.time.split(":")
        val totalMins = p[0].toInt() * 60 + p[1].toInt() + offset
        val normalized = ((totalMins % 1440) + 1440) % 1440
        "${(normalized / 60).toString().padStart(2, '0')}:${(normalized % 60).toString().padStart(2, '0')}"
    }

    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 3.dp),
        shape = RoundedCornerShape(12.dp),
        tonalElevation = if (expanded) 3.dp else 0.dp,
        color = if (slot.isPast) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                else if (expanded) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
                else MaterialTheme.colorScheme.surface
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(dotColor))
                Spacer(Modifier.width(10.dp))
                Text(slot.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(70.dp))
                Text(slot.time, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.weight(1f))

                if (!slot.isPast) {
                    // 알림/알람 토글
                    IconButton(onClick = { mode = if (mode == "alarm") "notification" else "alarm" }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            if (mode == "alarm") Icons.Filled.Alarm else Icons.Outlined.Notifications,
                            if (mode == "alarm") "알람" else "알림",
                            tint = if (mode == "alarm") Sunset700 else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    // 확장 토글
                    IconButton(onClick = { expanded = !expanded }, modifier = Modifier.size(32.dp)) {
                        Icon(if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, modifier = Modifier.size(20.dp))
                    }
                } else {
                    Text("지남", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
                }
            }

            // Expanded: offset slider + set button
            AnimatedVisibility(visible = expanded && !slot.isPast) {
                Column(modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
                    // Offset display
                    Text(
                        text = when {
                            offset < 0 -> "${abs(offset)}분 전  →  $alarmTimeStr"
                            offset == 0 -> "정시  →  $alarmTimeStr"
                            else -> "${offset}분 후  →  $alarmTimeStr"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(4.dp))

                    // Slider -180 ~ +180
                    Slider(
                        value = offset.toFloat(),
                        onValueChange = { offset = it.toInt() },
                        valueRange = -180f..180f,
                        steps = 71 // every 5 min
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("-3시간", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                        Text("정시", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                        Text("+3시간", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    }

                    Spacer(Modifier.height(10.dp))

                    // Set button
                    Button(
                        onClick = { onSetAlarm(slot.copy(offsetMinutes = offset, mode = mode, enabled = true)) },
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(if (mode == "alarm") Icons.Filled.Alarm else Icons.Outlined.Notifications, null, Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "$alarmTimeStr 에 ${if (mode == "alarm") "알람" else "알림"} 설정",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

// ──────────────────────────────────────
// Active Alarm Row (dashboard)
// ──────────────────────────────────────
@Composable
private fun ActiveAlarmRow(
    alarm: com.betona.jebudo.data.model.TideAlarm,
    onCancel: () -> Unit
) {
    val isNotification = alarm.soundId == "__silent__"
    val cal = Calendar.getInstance().apply { timeInMillis = alarm.triggerTimeMillis }
    val timeStr = "${cal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')}:${cal.get(Calendar.MINUTE).toString().padStart(2, '0')}"
    val typeLabel = if (alarm.type == "open") "열림" else "닫힘"

    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp),
        shape = RoundedCornerShape(12.dp),
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (isNotification) Icons.Outlined.Notifications else Icons.Filled.Alarm,
                null,
                tint = if (isNotification) MaterialTheme.colorScheme.outline else Sunset700,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "${alarm.date} ${alarm.session}차 $typeLabel",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    "$timeStr 에 ${if (isNotification) "알림" else "알람"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onCancel, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.Close, "취소", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
            }
        }
    }
}
