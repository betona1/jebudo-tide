package com.betona.jebudo.ui.home

import android.content.Context
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.betona.jebudo.data.model.DayWeather
import com.betona.jebudo.data.model.TideEntry
import com.betona.jebudo.data.model.TideStatus
import com.betona.jebudo.domain.TideCalculator
import com.betona.jebudo.ui.theme.*

@Composable
fun HomeScreen(viewModel: HomeViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // A) Video Hero Section - full width, no horizontal padding
        item {
            VideoHeroSection(
                tideStatus = uiState.tideStatus,
                todayEntry = uiState.todayEntry,
                videoAssetPath = uiState.videoAssetPath
            )
        }

        // C) Today Weather Card
        if (uiState.todayWeather != null) {
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    TodayWeatherCard(uiState.todayWeather!!)
                }
            }
        }

        // D) 16-Day Forecast Row
        if (uiState.forecastEntries.isNotEmpty()) {
            item {
                Text(
                    "16일간 물때 예보",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp)
                )
            }
            item {
                ForecastRow(uiState.forecastEntries, uiState.weekForecast)
            }
        }

        // E) Safety Notice
        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                SafetyNotice()
            }
        }
    }

    } // end Box
}

// ---------------------------------------------------------------------------
// A) Video Hero Section
// ---------------------------------------------------------------------------

@Composable
private fun AssetVideo(assetPath: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val mediaPlayerRef = remember { mutableStateOf<MediaPlayer?>(null) }
    val textureViewRef = remember { mutableStateOf<TextureView?>(null) }
    val currentAssetPath by rememberUpdatedState(assetPath)

    // Lifecycle-aware: pause on background, resume on foreground
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> {
                    try { mediaPlayerRef.value?.pause() } catch (_: Exception) {}
                }
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> {
                    try { mediaPlayerRef.value?.start() } catch (_: Exception) {}
                }
                androidx.lifecycle.Lifecycle.Event.ON_DESTROY -> {
                    try {
                        mediaPlayerRef.value?.release()
                        mediaPlayerRef.value = null
                    } catch (_: Exception) {}
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            try {
                mediaPlayerRef.value?.release()
                mediaPlayerRef.value = null
            } catch (_: Exception) {}
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextureView(ctx).also { textureView ->
                textureViewRef.value = textureView
                textureView.surfaceTextureListener = object : TextureView.SurfaceTextureListener {

                    override fun onSurfaceTextureAvailable(
                        surface: SurfaceTexture,
                        width: Int,
                        height: Int
                    ) {
                        startPlayer(ctx, surface, currentAssetPath, mediaPlayerRef)
                    }

                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        try {
                            mediaPlayerRef.value?.release()
                            mediaPlayerRef.value = null
                        } catch (_: Exception) {}
                        return true
                    }

                    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, w: Int, h: Int) {}
                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}
                }
            }
        },
        update = { textureView ->
            // When video path changes (open <-> closed), restart player
            val st = textureView.surfaceTexture
            if (st != null) {
                val current = mediaPlayerRef.value
                if (current == null || !current.isPlaying) {
                    startPlayer(context, st, currentAssetPath, mediaPlayerRef)
                }
            }
        }
    )
}

private fun startPlayer(
    context: Context,
    surface: SurfaceTexture,
    assetPath: String,
    ref: MutableState<MediaPlayer?>
) {
    try {
        ref.value?.release()
    } catch (_: Exception) {}

    try {
        val player = MediaPlayer().apply {
            val afd = context.assets.openFd(assetPath)
            setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            setSurface(Surface(surface))
            isLooping = true
            setVolume(0f, 0f)
            setOnErrorListener { mp, _, _ -> mp.release(); ref.value = null; true }
            prepareAsync()
            setOnPreparedListener { it.start() }
        }
        ref.value = player
    } catch (_: Exception) {
        ref.value = null
    }
}

@Composable
private fun VideoHeroSection(
    tideStatus: TideStatus,
    todayEntry: TideEntry?,
    videoAssetPath: String
) {
    val statusColor = when (tideStatus.status) {
        "open" -> StatusOpen
        "closing_soon" -> StatusClosingSoon
        "closed" -> StatusClosed
        "allday" -> StatusAllday
        else -> MaterialTheme.colorScheme.outline
    }

    val animatedColor by animateColorAsState(targetValue = statusColor, label = "heroStatusColor")

    val pulseAlpha = if (tideStatus.status == "closing_soon") {
        val transition = rememberInfiniteTransition(label = "heroPulse")
        val alpha by transition.animateFloat(
            initialValue = 1f, targetValue = 0.5f,
            animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
            label = "heroPulseAlpha"
        )
        alpha
    } else 1f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp)
    ) {
        // Video background
        AssetVideo(
            assetPath = videoAssetPath,
            modifier = Modifier.fillMaxSize()
        )

        // Dark gradient overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.3f),
                            Color.Black.copy(alpha = 0.5f),
                            Color.Black.copy(alpha = 0.7f)
                        )
                    )
                )
        )

        // Content overlaid on video
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Large status text with drop shadow
            Text(
                text = when (tideStatus.status) {
                    "open" -> "통행 가능"
                    "closing_soon" -> "마감 임박"
                    "closed" -> "통행 불가"
                    "allday" -> "종일 통행"
                    else -> "정보 없음"
                },
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier
                    .alpha(pulseAlpha)
                    .shadow(elevation = 8.dp, shape = RoundedCornerShape(0.dp))
            )

            Spacer(Modifier.height(8.dp))

            Text(
                tideStatus.message,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.9f)
            )

            // Session times with frosted glass effect
            if (todayEntry != null && !todayEntry.isAllday) {
                Spacer(Modifier.height(16.dp))
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp)),
                    color = Color.White.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (todayEntry.s1Open != null && todayEntry.s1Close != null) {
                            HeroSessionRow("1차", TideCalculator.formatSession(todayEntry, 1))
                        }
                        if (todayEntry.s2Open != null && todayEntry.s2Close != null) {
                            HeroSessionRow("2차", TideCalculator.formatSession(todayEntry, 2))
                        }
                    }
                }
            }

            // Countdown timer - large, color-coded
            if (tideStatus.remainingMinutes != null && tideStatus.isOpen) {
                Spacer(Modifier.height(14.dp))
                val remaining = tideStatus.remainingMinutes
                val hours = remaining / 60
                val mins = remaining % 60
                val countdownText = if (hours > 0) "${hours}시간 ${mins}분 남음" else "${mins}분 남음"
                val countdownColor = when {
                    remaining <= 30 -> StatusClosed
                    remaining <= 60 -> StatusClosingSoon
                    else -> StatusOpen
                }
                Text(
                    countdownText,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = countdownColor,
                    modifier = Modifier.alpha(pulseAlpha)
                )
            }

            // Next open time
            if (!tideStatus.isOpen && tideStatus.nextOpen != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    "다음 열림: ${tideStatus.nextOpen}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = StatusOpen
                )
            }
        }
    }
}

@Composable
private fun HeroSessionRow(label: String, time: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Surface(
            color = Color.White.copy(alpha = 0.25f),
            shape = RoundedCornerShape(6.dp)
        ) {
            Text(
                label,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            time,
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            fontWeight = FontWeight.Medium
        )
    }
}

// ---------------------------------------------------------------------------
// B) Quick Alarm Chips
// ---------------------------------------------------------------------------

// ---------------------------------------------------------------------------
// C) Today Weather Card
// ---------------------------------------------------------------------------

@Composable
private fun TodayWeatherCard(weather: DayWeather) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(weather.weatherEmoji, fontSize = 36.sp)
                Text(weather.weatherLabel, style = MaterialTheme.typography.bodyMedium)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "${weather.tempMax.toInt()}°",
                    style = MaterialTheme.typography.titleLarge,
                    color = StatusClosed
                )
                Text(
                    "${weather.tempMin.toInt()}°",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.outline
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${weather.windSpeedMax.toInt()}m/s", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "바람",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.outline
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val sunsetTime = weather.sunset.substringAfter("T").substring(0, 5)
                Text(sunsetTime, style = MaterialTheme.typography.bodyLarge)
                Text(
                    "일몰",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// D) 16-Day Forecast Row
// ---------------------------------------------------------------------------

@Composable
private fun ForecastRow(entries: List<TideEntry>, forecast: List<DayWeather>) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(entries) { entry ->
            val weather = forecast.find { it.date == entry.date }
            DayForecastCard(entry, weather)
        }
    }
}

@Composable
private fun DayForecastCard(entry: TideEntry, weather: DayWeather?) {
    val dateParts = entry.date.split("-")
    val dayLabel = "${dateParts[1].toInt()}/${dateParts[2].toInt()}"

    ElevatedCard(
        modifier = Modifier.width(100.dp),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                dayLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            if (weather != null) {
                Text(weather.weatherEmoji, fontSize = 24.sp)
                Text(
                    "${weather.tempMax.toInt()}°",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            if (!entry.isAllday) {
                val closed = closedWindows(entry)
                if (closed.isEmpty()) {
                    Text(
                        "종일",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = StatusAllday
                    )
                } else {
                    Text(
                        "통제",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    closed.forEach { (from, to) ->
                        Text(
                            "$from~$to",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error,
                            maxLines = 1
                        )
                    }
                }
            }
            if (entry.isAllday) {
                Text(
                    "종일",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = StatusAllday
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// E) Safety Notice
// ---------------------------------------------------------------------------

@Composable
private fun SafetyNotice() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text = "실제 통행시간은 기상에 따라 \u00B130분 차이날 수 있습니다.\n제부도관리사무소 031-355-3924",
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )
    }
}

/**
 * 하루 중 바닷길이 막히는(통제) 시간대 목록.
 * 열림 구간(1차/2차) 사이의 빈 시간을 계산. 예: 00:00~14:25, 15:45~23:59 열림 → [14:25~15:45]
 */
private fun closedWindows(entry: TideEntry): List<Pair<String, String>> {
    val open = listOfNotNull(
        if (entry.s1Open != null && entry.s1Close != null) entry.s1Open to entry.s1Close else null,
        if (entry.s2Open != null && entry.s2Close != null) entry.s2Open to entry.s2Close else null
    ).sortedBy { it.first }
    if (open.isEmpty()) return emptyList()

    val result = mutableListOf<Pair<String, String>>()
    var cursor = "00:00"
    for ((from, to) in open) {
        if (from > cursor) result.add(cursor to from)
        if (to > cursor) cursor = to
    }
    if (cursor < "23:59") result.add(cursor to "24:00")
    return result
}
