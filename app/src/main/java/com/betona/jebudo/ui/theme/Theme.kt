package com.betona.jebudo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = Sea700,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    primaryContainer = Sea100,
    onPrimaryContainer = Sea900,
    secondary = Sea500,
    onSecondary = androidx.compose.ui.graphics.Color.White,
    tertiary = Sunset700,
    onTertiary = androidx.compose.ui.graphics.Color.White,
    tertiaryContainer = Sunset300,
    background = SurfaceLight,
    onBackground = androidx.compose.ui.graphics.Color(0xFF1C1B1F),
    surface = androidx.compose.ui.graphics.Color.White,
    onSurface = androidx.compose.ui.graphics.Color(0xFF1C1B1F),
    surfaceVariant = Sea50,
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFF49454F),
    error = StatusClosed,
)

private val DarkColorScheme = darkColorScheme(
    primary = Sea300,
    onPrimary = Sea900,
    primaryContainer = Sea700,
    onPrimaryContainer = Sea100,
    secondary = Sea500,
    onSecondary = androidx.compose.ui.graphics.Color.White,
    tertiary = Sunset300,
    onTertiary = Sunset700,
    tertiaryContainer = Sunset700,
    background = SurfaceDark,
    onBackground = androidx.compose.ui.graphics.Color(0xFFE6E1E5),
    surface = CardDark,
    onSurface = androidx.compose.ui.graphics.Color(0xFFE6E1E5),
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFF2D2D2D),
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFFCAC4D0),
    error = androidx.compose.ui.graphics.Color(0xFFEF5350),
)

@Composable
fun JebudoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = JebudoTypography,
        content = content
    )
}
