package com.daleel.scanner.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.daleel.scanner.domain.Level
import com.daleel.scanner.domain.Risk

object DaleelColors {
    val Green = Color(0xFF0F6B4B)
    val Mint = Color(0xFF5EE0A1)
    val Ground = Color(0xFFF5F6F2)
    val Ink = Color(0xFF14201A)
    val Muted = Color(0xFF5B6B63)
    val Divider = Color(0xFFEEF0EC)
    val CameraDark = Color(0xFF0E1512)
    val Chip = Color(0xFFE6ECE8)
    val InfoBg = Color(0xFFE9F1EC)
    val FoodHeader = Color(0xFFF3EEE3)
    val CosmeticHeader = Color(0xFFEAF0F5)
}

/** Dot / ring colour and a darker text colour that passes contrast on white, per level. */
data class LevelColors(val dot: Color, val text: Color, val track: Color)

fun Level.colors(): LevelColors = when (this) {
    Level.EXCELLENT -> LevelColors(Color(0xFF1E8E4E), Color(0xFF136B3B), Color(0xFFDDEFE4))
    Level.GOOD -> LevelColors(Color(0xFF6DBE45), Color(0xFF3F6F22), Color(0xFFE6F3DD))
    Level.POOR -> LevelColors(Color(0xFFF08A24), Color(0xFFA8520A), Color(0xFFF1E4D6))
    Level.BAD -> LevelColors(Color(0xFFD63B2F), Color(0xFFB2392D), Color(0xFFF6DEDB))
}

data class RiskColors(val dot: Color, val tagBg: Color, val tagFg: Color)

fun Risk.colors(): RiskColors = when (this) {
    Risk.HIGH -> RiskColors(Color(0xFFD63B2F), Color(0xFFFBE3E0), Color(0xFF9E2B21))
    Risk.MODERATE -> RiskColors(Color(0xFFF08A24), Color(0xFFFDEBD9), Color(0xFF8F4507))
    Risk.LOW -> RiskColors(Color(0xFFE3C21B), Color(0xFFFAF2CC), Color(0xFF665800))
    Risk.SAFE -> RiskColors(Color(0xFF1E8E4E), Color(0xFFE3F3EA), Color(0xFF0F5A33))
}

private val scheme = lightColorScheme(
    primary = DaleelColors.Green,
    onPrimary = Color.White,
    secondary = DaleelColors.Mint,
    background = DaleelColors.Ground,
    surface = Color.White,
    onBackground = DaleelColors.Ink,
    onSurface = DaleelColors.Ink,
)

private val typography = Typography(
    headlineMedium = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 32.sp),
    titleLarge = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold),
    titleMedium = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.ExtraBold),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold),
    bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold),
)

@Composable
fun DaleelTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = typography, content = content)
}
