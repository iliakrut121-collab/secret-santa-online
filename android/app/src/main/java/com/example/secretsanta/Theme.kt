package com.example.secretsanta

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val SantaRed = Color(0xFF7A0C1B)
val SantaRedDark = Color(0xFF4A0712)
val SantaGreen = Color(0xFF0B3D2E)
val SantaGold = Color(0xFFFFD166)
val SantaCream = Color(0xFFFFF6E5)
val SantaCard = Color(0x1FFFFFFF)
val SantaError = Color(0xFFFF8A80)

private val SantaColors = darkColorScheme(
    primary = SantaGold,
    onPrimary = SantaRedDark,
    secondary = SantaGreen,
    onSecondary = SantaCream,
    tertiary = Color(0xFFFF7AB6),
    background = SantaRedDark,
    onBackground = SantaCream,
    surface = SantaRed,
    onSurface = SantaCream,
    surfaceVariant = SantaGreen,
    onSurfaceVariant = SantaCream,
    error = SantaError
)

@Composable
fun SantaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SantaColors,
        typography = Typography(),
        content = content
    )
}
