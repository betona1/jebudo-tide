package com.betona.jebudo.ui.restaurant

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.betona.jebudo.data.model.MenuItem
import com.betona.jebudo.ui.theme.Sunset300
import com.betona.jebudo.ui.theme.Sunset500
import com.betona.jebudo.ui.theme.Sunset700
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.util.Locale

private val HeroImages = listOf(
    "images/restaurant/sunset-hero.jpg",
    "images/restaurant/hero-1.jpg",
    "images/restaurant/hero-2.jpg"
)

private val ReviewImages = listOf(
    "images/restaurant/review-1.jpg",
    "images/restaurant/review-2.jpg",
    "images/restaurant/review-3.jpg",
    "images/restaurant/review-4.jpg",
    "images/restaurant/review-5.jpg",
    "images/restaurant/review-6.jpg"
)

private val DarkGradient = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF1A1A2E),
        Color(0xFF16213E),
        Color(0xFF0F3460)
    )
)

private val CardDark = Color(0xFF1A1A2E)
private val CardDarkSurface = Color(0xFF16213E)

@Composable
fun RestaurantScreen(viewModel: RestaurantViewModel = hiltViewModel()) {
    val restaurant by viewModel.restaurant.collectAsState()
    val context = LocalContext.current
    val priceFormat = NumberFormat.getNumberInstance(Locale.KOREA)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F0F23)),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        // ── A) Hero Image Carousel ──────────────────────────────────────
        item {
            HeroCarousel(
                name = restaurant.name,
                tagline = restaurant.tagline
            )
        }

        // ── B) Stats Row ────────────────────────────────────────────────
        item {
            StatsRow(
                rating = restaurant.rating,
                years = restaurant.years,
                phone = restaurant.phone
            )
        }

        // ── C) Menu Section ─────────────────────────────────────────────
        item {
            Spacer(Modifier.height(20.dp))
            Text(
                "메뉴",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                ),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(4.dp))
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = 2.dp,
                color = Sunset700
            )
        }

        items(restaurant.menu) { item ->
            MenuItemRow(item, priceFormat)
        }

        item {
            Text(
                restaurant.menuNotice,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.5f),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        // ── Info Card ───────────────────────────────────────────────────
        item {
            Spacer(Modifier.height(12.dp))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardDarkSurface)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InfoRow(label = "영업시간", value = restaurant.hours)
                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                    InfoRow(label = "주차", value = restaurant.parking)
                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                    InfoRow(label = "주소", value = restaurant.address)
                }
            }
        }

        // ── D) Review Photo Grid ────────────────────────────────────────
        item {
            Spacer(Modifier.height(24.dp))
            Text(
                "방문자 리뷰 사진",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                ),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(4.dp))
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = 2.dp,
                color = Sunset700
            )
            Spacer(Modifier.height(12.dp))
            ReviewPhotoGrid()
        }

        // ── E) Action Buttons ───────────────────────────────────────────
        item {
            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${restaurant.phone}"))
                        context.startActivity(intent)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Sunset700,
                        contentColor = Color.White
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
                ) {
                    Icon(Icons.Filled.Call, null, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("전화하기", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("nmap://place?id=${restaurant.naverPlaceId}&appname=com.betona.jebudo")
                        )
                        try {
                            context.startActivity(intent)
                        } catch (_: Exception) {
                            context.startActivity(
                                Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://map.naver.com/v5/entry/place/${restaurant.naverPlaceId}")
                                )
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Brush.horizontalGradient(listOf(Sunset500, Sunset300))),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Sunset300)
                ) {
                    Icon(Icons.Filled.Place, null, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("길찾기", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════
// A) Hero Image Carousel
// ═══════════════════════════════════════════════════════════════════════════

@Composable
private fun HeroCarousel(name: String, tagline: String) {
    val context = LocalContext.current
    var currentIndex by remember { mutableIntStateOf(0) }

    // Auto-rotate every 4 seconds
    LaunchedEffect(Unit) {
        while (true) {
            delay(4000L)
            currentIndex = (currentIndex + 1) % HeroImages.size
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp)
    ) {
        // Crossfade between hero images
        Crossfade(
            targetState = currentIndex,
            animationSpec = tween(durationMillis = 800),
            label = "hero-crossfade"
        ) { index ->
            val imagePath = HeroImages[index]
            val bitmap = remember(imagePath) {
                context.assets.open(imagePath).use { BitmapFactory.decodeStream(it) }
            }
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Hero image ${index + 1}",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }

        // Dark gradient overlay from bottom
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.4f),
                            Color.Black.copy(alpha = 0.85f)
                        )
                    )
                )
        )

        // Restaurant name + tagline
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 20.dp, bottom = 20.dp, end = 20.dp)
        ) {
            Text(
                name,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    fontSize = 32.sp
                )
            )
            Spacer(Modifier.height(4.dp))
            Text(
                tagline,
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = Color.White.copy(alpha = 0.85f)
                )
            )
        }

        // Page indicators
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HeroImages.forEachIndexed { index, _ ->
                Box(
                    modifier = Modifier
                        .size(if (index == currentIndex) 10.dp else 7.dp)
                        .clip(CircleShape)
                        .background(
                            if (index == currentIndex) Sunset500
                            else Color.White.copy(alpha = 0.4f)
                        )
                )
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════
// B) Stats Row
// ═══════════════════════════════════════════════════════════════════════════

@Composable
private fun StatsRow(rating: Double, years: Int, phone: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.85f), CardDark)
                )
            )
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StatCard(
            modifier = Modifier.weight(1f),
            icon = { Icon(Icons.Filled.Star, null, tint = Sunset500, modifier = Modifier.size(28.dp)) },
            value = "$rating",
            label = "평점"
        )
        StatCard(
            modifier = Modifier.weight(1f),
            icon = {
                Text(
                    "🏛",
                    fontSize = 24.sp
                )
            },
            value = "${years}년",
            label = "전통"
        )
        StatCard(
            modifier = Modifier.weight(1f),
            icon = { Icon(Icons.Filled.Call, null, tint = Sunset500, modifier = Modifier.size(26.dp)) },
            value = phone.takeLast(4),
            label = "전화"
        )
    }
}

@Composable
private fun StatCard(
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
    value: String,
    label: String
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardDarkSurface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            icon()
            Spacer(Modifier.height(6.dp))
            Text(
                value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            )
            Text(
                label,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = Color.White.copy(alpha = 0.55f)
                )
            )
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════
// C) Menu Item Row (prettier)
// ═══════════════════════════════════════════════════════════════════════════

@Composable
private fun MenuItemRow(item: MenuItem, priceFormat: NumberFormat) {
    val isFeatured = item.featured

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 3.dp),
        color = if (isFeatured) Sunset700.copy(alpha = 0.12f) else Color.Transparent,
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        item.name,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = if (isFeatured) FontWeight.Bold else FontWeight.Medium,
                            color = if (isFeatured) Sunset300 else Color.White
                        )
                    )
                    if (isFeatured) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Sunset700
                        ) {
                            Text(
                                "인기",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                if (item.desc.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        item.desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.45f)
                    )
                }
            }
            Text(
                "${priceFormat.format(item.price)}원",
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.9f)
                )
            )
        }
    }
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 28.dp),
        thickness = 0.5.dp,
        color = Color.White.copy(alpha = 0.08f)
    )
}

// ═══════════════════════════════════════════════════════════════════════════
// D) Review Photo Grid
// ═══════════════════════════════════════════════════════════════════════════

@Composable
private fun ReviewPhotoGrid() {
    val context = LocalContext.current

    // Fixed-height grid (not nested scrollable)
    // 3 columns x 2 rows, each cell ~120dp → ~240dp total + spacing
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for (row in 0..1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (col in 0..2) {
                    val index = row * 3 + col
                    val imagePath = ReviewImages[index]
                    val bitmap = remember(imagePath) {
                        context.assets.open(imagePath).use { BitmapFactory.decodeStream(it) }
                    }
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Review photo ${index + 1}",
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════
// Info Row helper
// ═══════════════════════════════════════════════════════════════════════════

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = Color.White.copy(alpha = 0.5f),
                fontWeight = FontWeight.Medium
            )
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = Color.White.copy(alpha = 0.9f)
            ),
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f).padding(start = 16.dp)
        )
    }
}
