package com.betona.jebudo.ui.alarm

import android.media.MediaPlayer
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.betona.jebudo.data.model.TideEntry
import com.betona.jebudo.data.repository.TideRepository
import com.betona.jebudo.domain.SoundCatalog
import com.betona.jebudo.domain.SoundCategory
import com.betona.jebudo.domain.TideCalculator
import com.betona.jebudo.ui.theme.*
import java.util.Calendar
import kotlin.math.roundToInt

/**
 * Full-screen modal alarm dialog.
 * - Date navigation (< today >)
 * - Shows 4 alarm slots: 1차열림, 1차닫힘, 2차열림, 2차닫힘
 * - Each slot: click to expand → offset dial + sound selection + set
 */
@Composable
fun AlarmModal(
    tideRepository: TideRepository,
    onSetAlarm: (date: String, session: Int, type: String, offsetMinutes: Int, soundId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var currentDate by remember { mutableStateOf(TideCalculator.toDateStr()) }
    var currentEntry by remember { mutableStateOf(tideRepository.findEntry(currentDate)) }
    var expandedSlot by remember { mutableStateOf<String?>(null) }

    // Per-slot settings
    var offsetMinutes by remember { mutableIntStateOf(30) }
    var useExactTime by remember { mutableStateOf(false) }
    var selectedSoundId by remember { mutableStateOf(SoundCatalog.DEFAULT_SOUND_ID) }
    var showSoundPicker by remember { mutableStateOf(false) }

    fun navigateDate(delta: Int) {
        val cal = Calendar.getInstance()
        val parts = currentDate.split("-")
        cal.set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt())
        cal.add(Calendar.DAY_OF_MONTH, delta)
        currentDate = TideCalculator.toDateStr(cal)
        currentEntry = tideRepository.findEntry(currentDate)
        expandedSlot = null
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight(),
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.padding(20.dp)) {

                // ─── Header ───
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "알람 설정",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, "닫기")
                    }
                }

                Spacer(Modifier.height(12.dp))

                // ─── Date Navigator ───
                val dateParts = currentDate.split("-")
                val todayStr = TideCalculator.toDateStr()
                val isToday = currentDate == todayStr
                val dow = run {
                    val cal = Calendar.getInstance()
                    cal.set(dateParts[0].toInt(), dateParts[1].toInt() - 1, dateParts[2].toInt())
                    listOf("일", "월", "화", "수", "목", "금", "토")[cal.get(Calendar.DAY_OF_WEEK) - 1]
                }

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { navigateDate(-1) }) {
                            Icon(Icons.Filled.ChevronLeft, "이전날")
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "${dateParts[1].toInt()}월 ${dateParts[2].toInt()}일 (${dow})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (isToday) {
                                Text("오늘", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        IconButton(onClick = { navigateDate(1) }) {
                            Icon(Icons.Filled.ChevronRight, "다음날")
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // ─── 4 Alarm Slots ───
                val entry = currentEntry
                if (entry == null) {
                    Text(
                        "해당 날짜의 물때 데이터가 없습니다",
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(32.dp)
                    )
                } else if (entry.isAllday) {
                    Surface(
                        color = StatusAllday.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "종일통행 (알람 불필요)",
                            modifier = Modifier.padding(24.dp),
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                            color = StatusAllday
                        )
                    }
                } else {
                    val slots = buildList {
                        if (entry.s1Open != null) add(Triple(1, "open", entry.s1Open))
                        if (entry.s1Close != null) add(Triple(1, "close", entry.s1Close))
                        if (entry.s2Open != null) add(Triple(2, "open", entry.s2Open))
                        if (entry.s2Close != null) add(Triple(2, "close", entry.s2Close))
                    }

                    slots.forEach { (session, type, time) ->
                        val slotKey = "s${session}-${type}"
                        val label = "${session}차 ${if (type == "open") "열림" else "닫힘"}"
                        val isExpanded = expandedSlot == slotKey
                        val dotColor = if (type == "open") StatusOpen else StatusClosed

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            shape = RoundedCornerShape(14.dp),
                            tonalElevation = if (isExpanded) 4.dp else 1.dp,
                            color = if (isExpanded)
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                            else
                                MaterialTheme.colorScheme.surface
                        ) {
                            Column {
                                // Slot header
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            expandedSlot = if (isExpanded) null else slotKey
                                            offsetMinutes = 30
                                            useExactTime = false
                                        }
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        time!!,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Icon(
                                        if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        null,
                                        tint = MaterialTheme.colorScheme.outline
                                    )
                                }

                                // Expanded settings
                                AnimatedVisibility(
                                    visible = isExpanded,
                                    enter = expandVertically(),
                                    exit = shrinkVertically()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(
                                            start = 16.dp,
                                            end = 16.dp,
                                            bottom = 16.dp
                                        )
                                    ) {
                                        HorizontalDivider(modifier = Modifier.padding(bottom = 12.dp))

                                        // Mode toggle: N분 전 vs 정시
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            FilterChip(
                                                selected = !useExactTime,
                                                onClick = { useExactTime = false },
                                                label = { Text("N분 전 알림") },
                                                leadingIcon = if (!useExactTime) {
                                                    { Icon(Icons.Filled.Check, null, Modifier.size(18.dp)) }
                                                } else null,
                                                modifier = Modifier.weight(1f)
                                            )
                                            FilterChip(
                                                selected = useExactTime,
                                                onClick = { useExactTime = true; offsetMinutes = 0 },
                                                label = { Text("정시 알림") },
                                                leadingIcon = if (useExactTime) {
                                                    { Icon(Icons.Filled.Check, null, Modifier.size(18.dp)) }
                                                } else null,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }

                                        Spacer(Modifier.height(12.dp))

                                        // Offset dial (only if not exact time)
                                        if (!useExactTime) {
                                            Text(
                                                "${offsetMinutes}분 전",
                                                style = MaterialTheme.typography.headlineMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.fillMaxWidth(),
                                                textAlign = TextAlign.Center
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Slider(
                                                value = offsetMinutes.toFloat(),
                                                onValueChange = { offsetMinutes = it.roundToInt() },
                                                valueRange = 5f..60f,
                                                steps = 10
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("5분", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                                Text("30분", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                                Text("60분", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                            }
                                        } else {
                                            Surface(
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    "${time}에 정확히 알림",
                                                    modifier = Modifier.padding(16.dp),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    textAlign = TextAlign.Center,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }

                                        Spacer(Modifier.height(12.dp))

                                        // Sound selection
                                        val soundName = SoundCatalog.getById(context, selectedSoundId).name
                                        OutlinedCard(
                                            onClick = { showSoundPicker = true },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    Icons.Filled.MusicNote,
                                                    null,
                                                    tint = Sunset700,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(Modifier.width(10.dp))
                                                Text(
                                                    "알람 소리: $soundName",
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Icon(
                                                    Icons.Filled.ChevronRight,
                                                    null,
                                                    tint = MaterialTheme.colorScheme.outline
                                                )
                                            }
                                        }

                                        Spacer(Modifier.height(14.dp))

                                        // Set alarm button
                                        Button(
                                            onClick = {
                                                onSetAlarm(
                                                    currentDate,
                                                    session,
                                                    type,
                                                    if (useExactTime) 0 else offsetMinutes,
                                                    selectedSoundId
                                                )
                                                expandedSlot = null
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(50.dp),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(Icons.Filled.Alarm, null)
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                if (useExactTime) "${time}에 알람 설정"
                                                else "${offsetMinutes}분 전 알람 설정",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Sound picker dialog
    if (showSoundPicker) {
        SoundPickerDialog(
            currentSoundId = selectedSoundId,
            onSelect = { selectedSoundId = it; showSoundPicker = false },
            onDismiss = { showSoundPicker = false }
        )
    }
}
