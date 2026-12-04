package com.betona.jebudo.ui.calendar

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.betona.jebudo.data.model.DayWeather
import com.betona.jebudo.data.model.TideEntry
import com.betona.jebudo.domain.TideCalculator
import com.betona.jebudo.ui.alarm.AlarmSettingSheet
import com.betona.jebudo.ui.theme.*
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(viewModel: CalendarViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    var showAlarmSheet by remember { mutableStateOf(false) }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.noDataEvent.collect {
            Toast.makeText(context, NO_DATA_MESSAGE, Toast.LENGTH_LONG).show()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {

        // ═══ Top Bar: 월 네비게이션 + 뷰 모드 토글 ═══
        Surface(tonalElevation = 2.dp) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { viewModel.navigateMonth(-1) }) {
                        Icon(Icons.Filled.ChevronLeft, "이전 달")
                    }
                    Text(
                        "${uiState.year}년 ${uiState.month}월",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { viewModel.navigateMonth(1) }) {
                        Icon(Icons.Filled.ChevronRight, "다음 달")
                    }
                }

                // View mode toggle icons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)
                ) {
                    ViewModeButton(
                        icon = Icons.Filled.CalendarViewMonth,
                        label = "캘린더",
                        selected = uiState.viewMode == CalendarViewMode.CALENDAR,
                        onClick = { viewModel.setViewMode(CalendarViewMode.CALENDAR) }
                    )
                    ViewModeButton(
                        icon = Icons.Filled.ViewList,
                        label = "목록",
                        selected = uiState.viewMode == CalendarViewMode.LIST,
                        onClick = { viewModel.setViewMode(CalendarViewMode.LIST) }
                    )
                    ViewModeButton(
                        icon = Icons.Filled.OpenInFull,
                        label = "확장",
                        selected = uiState.viewMode == CalendarViewMode.EXPANDED,
                        onClick = { viewModel.setViewMode(CalendarViewMode.EXPANDED) }
                    )
                    ViewModeButton(
                        icon = Icons.Filled.ZoomIn,
                        label = "크게",
                        selected = uiState.viewMode == CalendarViewMode.SENIOR,
                        onClick = { viewModel.setViewMode(CalendarViewMode.SENIOR) }
                    )
                }

                Spacer(Modifier.height(4.dp))
            }
        }

        // ═══ 데이터 미공개 안내 (예: 다음 연도) ═══
        if (uiState.monthEntries.isEmpty()) {
            NoDataNotice()
        }

        // ═══ Content by View Mode ═══
        when (uiState.viewMode) {
            CalendarViewMode.CALENDAR -> CalendarGridView(uiState, viewModel, onAlarmClick = { showAlarmSheet = true })
            CalendarViewMode.LIST -> ListViewContent(uiState, viewModel, onAlarmClick = { showAlarmSheet = true })
            CalendarViewMode.EXPANDED -> ExpandedCalendarView(uiState, viewModel, onAlarmClick = { showAlarmSheet = true })
            CalendarViewMode.SENIOR -> SeniorCalendarView(uiState, viewModel, onAlarmClick = { showAlarmSheet = true })
        }
    }

    // Alarm Sheet
    if (showAlarmSheet && uiState.selectedEntry != null) {
        AlarmSettingSheet(
            date = uiState.selectedEntry!!.date,
            tideEntry = uiState.selectedEntry!!,
            onDismiss = { showAlarmSheet = false },
            onSetAlarm = { session, type, offset, soundId ->
                viewModel.setAlarm(session, type, offset, soundId)
                showAlarmSheet = false
            }
        )
    }
}

// ──────────────────────────────────────
// View Mode Toggle Button
// ──────────────────────────────────────
@Composable
private fun ViewModeButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = bg,
        modifier = Modifier.height(36.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, label, tint = fg, modifier = Modifier.size(18.dp))
            if (selected) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = fg, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ──────────────────────────────────────
// Helpers
// ──────────────────────────────────────
private fun buildCalendarCells(year: Int, month: Int, entries: List<TideEntry>): List<Pair<TideEntry?, String>?> {
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month - 1)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    return buildList {
        repeat(firstDayOfWeek) { add(null) }
        for (d in 1..daysInMonth) {
            val dateStr = "$year-${month.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
            val entry = entries.find { it.date == dateStr }
            add(entry to dateStr)
        }
    }
}

private fun dayOfWeekName(dateStr: String): String {
    val parts = dateStr.split("-")
    val cal = Calendar.getInstance().apply {
        set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt())
    }
    return listOf("일", "월", "화", "수", "목", "금", "토")[cal.get(Calendar.DAY_OF_WEEK) - 1]
}

// ──────────────────────────────────────
// 1. CALENDAR VIEW (기본)
// ──────────────────────────────────────
@Composable
private fun CalendarGridView(
    uiState: CalendarUiState,
    viewModel: CalendarViewModel,
    onAlarmClick: () -> Unit
) {
    val todayStr = TideCalculator.toDateStr()
    val cells = buildCalendarCells(uiState.year, uiState.month, uiState.monthEntries)

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Spacer(Modifier.height(8.dp))
        DayOfWeekHeader()
        Spacer(Modifier.height(4.dp))

        // 한 화면에 한 달: 주(week) 행들이 남은 높이를 균등 분배
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            cells.chunked(7).forEach { week ->
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    week.forEach { cell ->
                        Box(Modifier.weight(1f).fillMaxHeight()) {
                            if (cell != null) {
                                val prev = cell.first?.let { e ->
                                    val idx = uiState.monthEntries.indexOf(e)
                                    uiState.monthEntries.getOrNull(idx - 1) ?: uiState.prevMonthLastEntry
                                }
                                CalendarDayCell(cell, prev, todayStr, uiState.selectedEntry?.date) {
                                    cell.first?.let { viewModel.selectDate(it) } ?: viewModel.notifyNoData()
                                }
                            }
                        }
                    }
                    repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        // 범례
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            Text("빨간 시간 = 바닷길 통제", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.width(12.dp))
            Text("종일 = 하루 종일 통행", style = MaterialTheme.typography.labelSmall, color = StatusAllday)
        }

        // Selected date detail
        DateDetailCard(uiState.selectedEntry, uiState.weatherMap, onAlarmClick)
    }
}

@Composable
private fun DayOfWeekHeader() {
    Row(modifier = Modifier.fillMaxWidth()) {
        listOf("일", "월", "화", "수", "목", "금", "토").forEach { day ->
            Text(
                day,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = when (day) {
                    "일" -> StatusClosed
                    "토" -> Sea500
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}

@Composable
private fun CalendarDayCell(
    cell: Pair<TideEntry?, String>,
    prev: TideEntry?,
    todayStr: String,
    selectedDate: String?,
    onClick: () -> Unit
) {
    val (entry, dateStr) = cell
    val day = dateStr.split("-")[2].toInt()
    val isToday = dateStr == todayStr
    val isSelected = dateStr == selectedDate
    val small = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(8.dp))
            .background(
                when {
                    isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                    isToday -> MaterialTheme.colorScheme.primaryContainer
                    else -> Color.Transparent
                }
            )
            .then(
                if (isToday && !isSelected) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(2.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "$day",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            if (entry != null) {
                val closed = if (entry.isAllday) emptyList() else TideCalculator.closedWindows(entry, prev)
                if (closed.isEmpty()) {
                    Text("종일", style = small, color = StatusAllday, fontWeight = FontWeight.SemiBold)
                } else {
                    closed.forEach { (from, to) ->
                        Text(from, style = small, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text("~$to", style = small, color = MaterialTheme.colorScheme.error, maxLines = 1)
                    }
                }
            }
        }
    }
}

// ──────────────────────────────────────
// 2. LIST VIEW (목록)
// ──────────────────────────────────────
@Composable
private fun ListViewContent(
    uiState: CalendarUiState,
    viewModel: CalendarViewModel,
    onAlarmClick: () -> Unit
) {
    val todayStr = TideCalculator.toDateStr()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(uiState.monthEntries) { entry ->
            val isToday = entry.date == todayStr
            val isSelected = uiState.selectedEntry?.date == entry.date
            val weather = uiState.weatherMap[entry.date]
            val day = entry.date.split("-")[2].toInt()
            val dow = dayOfWeekName(entry.date)

            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isToday) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                        else Modifier
                    ),
                shape = RoundedCornerShape(12.dp),
                onClick = { viewModel.selectDate(entry) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                            else Color.Transparent
                        )
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Date badge
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(48.dp)
                    ) {
                        Text(
                            "$day",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = when (dow) {
                                "일" -> StatusClosed
                                "토" -> Sea500
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                        Text(
                            dow,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }

                    Spacer(Modifier.width(14.dp))

                    // Tide info
                    Column(modifier = Modifier.weight(1f)) {
                        if (entry.isAllday) {
                            Text("종일통행", style = MaterialTheme.typography.titleMedium, color = StatusAllday, fontWeight = FontWeight.Bold)
                        } else {
                            if (entry.s1Open != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(StatusOpen))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "1차 ${TideCalculator.formatSession(entry, 1)}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                            if (entry.s2Open != null) {
                                Spacer(Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(Sea500))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "2차 ${TideCalculator.formatSession(entry, 2)}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    // Weather
                    if (weather != null) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(weather.weatherEmoji, fontSize = 20.sp)
                            Text("${weather.tempMax.toInt()}°", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    // Alarm icon
                    IconButton(onClick = { viewModel.selectDate(entry); onAlarmClick() }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Outlined.NotificationAdd, "알람", modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }
}

// ──────────────────────────────────────
// 3. EXPANDED VIEW (확장 - 한 화면에 모든 정보)
// ──────────────────────────────────────
@Composable
private fun ExpandedCalendarView(
    uiState: CalendarUiState,
    viewModel: CalendarViewModel,
    onAlarmClick: () -> Unit
) {
    val todayStr = TideCalculator.toDateStr()
    val cells = buildCalendarCells(uiState.year, uiState.month, uiState.monthEntries)

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        // Expanded grid with tide times inside each cell
        item {
            Column(modifier = Modifier.padding(horizontal = 6.dp)) {
                Spacer(Modifier.height(8.dp))
                DayOfWeekHeader()
                Spacer(Modifier.height(4.dp))

                // Manual grid rows (7 per row)
                cells.chunked(7).forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        week.forEach { cell ->
                            Box(modifier = Modifier.weight(1f)) {
                                if (cell == null) {
                                    Spacer(Modifier.height(80.dp))
                                } else {
                                    ExpandedDayCell(cell, todayStr, uiState.selectedEntry?.date) {
                                        cell.first?.let { viewModel.selectDate(it) } ?: viewModel.notifyNoData()
                                    }
                                }
                            }
                        }
                        // Fill remaining if less than 7
                        repeat(7 - week.size) {
                            Spacer(Modifier.weight(1f).height(80.dp))
                        }
                    }
                }
            }
        }

        // Detail panel below calendar
        uiState.selectedEntry?.let { entry ->
            item {
                ExpandedDateDetail(entry, uiState.weatherMap[entry.date], onAlarmClick)
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
private fun ExpandedDayCell(
    cell: Pair<TideEntry?, String>,
    todayStr: String,
    selectedDate: String?,
    onClick: () -> Unit
) {
    val (entry, dateStr) = cell
    val day = dateStr.split("-")[2].toInt()
    val isToday = dateStr == todayStr
    val isSelected = dateStr == selectedDate

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick),
        color = when {
            isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
            isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            else -> MaterialTheme.colorScheme.surface
        },
        border = if (isToday) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
        shape = RoundedCornerShape(6.dp),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(3.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "$day",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            if (entry != null) {
                if (entry.isAllday) {
                    Text("종일", style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp), color = StatusAllday)
                } else {
                    if (entry.s1Open != null) {
                        Text(
                            "${entry.s1Open}",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp),
                            color = StatusOpen,
                            maxLines = 1
                        )
                        Text(
                            "~${entry.s1Close}",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 8.sp),
                            color = MaterialTheme.colorScheme.outline,
                            maxLines = 1
                        )
                    }
                    if (entry.s2Open != null) {
                        Text(
                            "${entry.s2Open}~",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 8.sp),
                            color = Sea500,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

// ──────────────────────────────────────
// 4. SENIOR VIEW (돋보기 - 어르신용 큰 글씨)
// ──────────────────────────────────────
@Composable
private fun SeniorCalendarView(
    uiState: CalendarUiState,
    viewModel: CalendarViewModel,
    onAlarmClick: () -> Unit
) {
    val todayStr = TideCalculator.toDateStr()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(uiState.monthEntries) { entry ->
            val isToday = entry.date == todayStr
            val isSelected = uiState.selectedEntry?.date == entry.date
            val weather = uiState.weatherMap[entry.date]
            val day = entry.date.split("-")[2].toInt()
            val dow = dayOfWeekName(entry.date)

            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isToday) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                        else Modifier
                    ),
                shape = RoundedCornerShape(16.dp),
                onClick = { viewModel.selectDate(entry) }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                            else Color.Transparent
                        )
                        .padding(20.dp)
                ) {
                    // Date - VERY LARGE
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "${uiState.month}월 ${day}일",
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 30.sp),
                            fontWeight = FontWeight.Bold,
                            color = when (dow) {
                                "일" -> StatusClosed
                                "토" -> Sea500
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "(${dow}요일)",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.outline
                        )
                        Spacer(Modifier.weight(1f))
                        if (weather != null) {
                            Text(weather.weatherEmoji, fontSize = 30.sp)
                        }
                    }

                    if (isToday) {
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                "  오늘  ",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(12.dp))

                    // Tide times - LARGE
                    if (entry.isAllday) {
                        Text(
                            "종일통행 가능",
                            style = MaterialTheme.typography.headlineMedium,
                            color = StatusAllday,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        if (entry.s1Open != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(color = StatusOpen, shape = RoundedCornerShape(6.dp)) {
                                    Text(
                                        " 1차 ",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    TideCalculator.formatSession(entry, 1),
                                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (entry.s2Open != null) {
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(color = Sea500, shape = RoundedCornerShape(6.dp)) {
                                    Text(
                                        " 2차 ",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    TideCalculator.formatSession(entry, 2),
                                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Weather detail for senior
                    if (weather != null) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text("${weather.weatherLabel}", style = MaterialTheme.typography.titleMedium)
                            Text("최고 ${weather.tempMax.toInt()}°", style = MaterialTheme.typography.titleMedium, color = StatusClosed)
                            Text("최저 ${weather.tempMin.toInt()}°", style = MaterialTheme.typography.titleMedium, color = Sea500)
                        }
                    }

                    // Visit button
                    AnimatedVisibility(visible = isSelected) {
                        Column {
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = onAlarmClick,
                                modifier = Modifier.fillMaxWidth().height(56.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Filled.NotificationAdd, null, modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(10.dp))
                                Text("방문일 지정하기", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }
}

// ──────────────────────────────────────
// Shared: Date Detail Card
// ──────────────────────────────────────
@Composable
private fun DateDetailCard(
    entry: TideEntry?,
    weatherMap: Map<String, DayWeather>,
    onAlarmClick: () -> Unit
) {
    entry ?: return
    val weather = weatherMap[entry.date]
    val dow = dayOfWeekName(entry.date)
    val parts = entry.date.split("-")

    Spacer(Modifier.height(8.dp))
    ElevatedCard(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Date header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${parts[1].toInt()}월 ${parts[2].toInt()}일 (${dow})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (weather != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(weather.weatherEmoji, fontSize = 22.sp)
                        Spacer(Modifier.width(4.dp))
                        Text("${weather.tempMax.toInt()}°/${weather.tempMin.toInt()}°", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Tide times
            if (entry.isAllday) {
                Text("종일통행 가능", style = MaterialTheme.typography.titleLarge, color = StatusAllday)
            } else {
                if (entry.s1Open != null) {
                    Text("1차 통행  ${TideCalculator.formatSession(entry, 1)}", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                }
                if (entry.s2Open != null) {
                    Text("2차 통행  ${TideCalculator.formatSession(entry, 2)}", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                }
            }

            // Weather detail
            if (weather != null) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("${weather.weatherLabel}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
                    val sunsetTime = weather.sunset.substringAfter("T").substring(0, 5)
                    Text("일몰 $sunsetTime", style = MaterialTheme.typography.bodyMedium, color = Sunset700)
                    Text("바람 ${weather.windSpeedMax.toInt()}m/s", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
                }
            }

            Spacer(Modifier.height(12.dp))

            // Visit button
            Button(
                onClick = onAlarmClick,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.NotificationAdd, null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("방문일 지정하기", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ──────────────────────────────────────
// Shared: Expanded Date Detail (for expanded view)
// ──────────────────────────────────────
@Composable
private fun ExpandedDateDetail(
    entry: TideEntry,
    weather: DayWeather?,
    onAlarmClick: () -> Unit
) {
    val dow = dayOfWeekName(entry.date)
    val parts = entry.date.split("-")

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                "${parts[1].toInt()}월 ${parts[2].toInt()}일 (${dow})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(12.dp))

            // Tide info
            if (entry.isAllday) {
                Surface(color = StatusAllday.copy(alpha = 0.1f), shape = RoundedCornerShape(10.dp)) {
                    Text(
                        "종일통행 가능",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        style = MaterialTheme.typography.titleMedium,
                        color = StatusAllday,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (entry.s1Open != null) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            color = StatusOpen.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("1차 통행", style = MaterialTheme.typography.labelLarge, color = StatusOpen, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(4.dp))
                                Text(TideCalculator.formatSession(entry, 1), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (entry.s2Open != null) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            color = Sea500.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("2차 통행", style = MaterialTheme.typography.labelLarge, color = Sea500, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(4.dp))
                                Text(TideCalculator.formatSession(entry, 2), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Weather
            if (weather != null) {
                Spacer(Modifier.height(14.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(weather.weatherEmoji, fontSize = 28.sp)
                            Text(weather.weatherLabel, style = MaterialTheme.typography.bodyMedium)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${weather.tempMax.toInt()}° / ${weather.tempMin.toInt()}°", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("기온", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val sunset = weather.sunset.substringAfter("T").substring(0, 5)
                            Text(sunset, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Sunset700)
                            Text("낙조", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${weather.windSpeedMax.toInt()}m/s", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("바람", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Visit button
            Button(
                onClick = onAlarmClick,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.CalendarMonth, null)
                Spacer(Modifier.width(8.dp))
                Text("방문일 지정하기", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ──────────────────────────────────────
// 데이터 미공개 안내
// ──────────────────────────────────────
private const val OFFICE_PHONE = "031-355-3924"
private const val NO_DATA_MESSAGE =
    "아직 데이터가 공개되지 않았습니다.\n공개되는 대로 조치하겠습니다."

@Composable
private fun NoDataNotice() {
    val context = LocalContext.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "아직 데이터가 공개되지 않았습니다.",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "공개되는 대로 조치하겠습니다.\n문의: 화성시 제부도관리사무소 $OFFICE_PHONE",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            FilledTonalButton(onClick = {
                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$OFFICE_PHONE")))
            }) {
                Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("전화")
            }
        }
    }
}
