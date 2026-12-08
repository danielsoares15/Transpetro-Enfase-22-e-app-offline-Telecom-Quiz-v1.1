package com.transpetro.telecomquiz.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val TranspetroGreen = Color(0xFF008542)
val TranspetroGreenBright = Color(0xFF19B866)
val TranspetroGold = Color(0xFFF5B700)
val HitGreen = Color(0xFF16A34A)
val HitGreenContainerDark = Color(0xFF0E3A22)
val HitGreenContainerLight = Color(0xFFDCFCE7)
val MissRed = Color(0xFFDC2626)
val MissRedContainerDark = Color(0xFF421418)
val MissRedContainerLight = Color(0xFFFEE2E2)

private val DarkColors = darkColorScheme(
    primary = TranspetroGreenBright,
    onPrimary = Color(0xFF00210E),
    primaryContainer = Color(0xFF004D26),
    onPrimaryContainer = Color(0xFFC2F5D4),
    secondary = TranspetroGold,
    onSecondary = Color(0xFF261A00),
    background = Color(0xFF0D1318),
    onBackground = Color(0xFFE9EFF5),
    surface = Color(0xFF151E26),
    onSurface = Color(0xFFE9EFF5),
    surfaceVariant = Color(0xFF1E2933),
    onSurfaceVariant = Color(0xFFAAB8C5),
    outline = Color(0xFF334352),
    error = Color(0xFFF87171)
)

private val LightColors = lightColorScheme(
    primary = TranspetroGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD2F5DF),
    onPrimaryContainer = Color(0xFF00210E),
    secondary = Color(0xFFC98F00),
    onSecondary = Color.White,
    background = Color(0xFFF5F7FA),
    onBackground = Color(0xFF121A21),
    surface = Color.White,
    onSurface = Color(0xFF121A21),
    surfaceVariant = Color(0xFFEBF0F5),
    onSurfaceVariant = Color(0xFF4C5B69),
    outline = Color(0xFFCFD9E2),
    error = MissRed
)

@Composable
fun TranspetroQuizTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
