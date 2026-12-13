package com.signalspot.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val BgDeep = Color(0xFF0B1020)
val BgElevated = Color(0xFF10172C)
val BgSurface = Color(0xFF131B33)
val CardGlass = Color(0xFF151E38)
val AccentCyan = Color(0xFF22D3EE)
val AccentViolet = Color(0xFF8B5CF6)
val StatusGreen = Color(0xFF22C55E)
val StatusAmber = Color(0xFFF59E0B)
val StatusRed = Color(0xFFEF4444)
val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF94A3B8)
val GlassBorder = Color(0x1FFFFFFF)

val AccentGradient = Brush.horizontalGradient(
    colors = listOf(AccentCyan, AccentViolet)
)

val AccentDiagonalGradient = Brush.linearGradient(
    colors = listOf(AccentCyan, AccentViolet)
)

val AccentGradientBrush = AccentGradient

fun scoreColor(score: Int, isConnected: Boolean): Color {
    if (!isConnected) return TextSecondary
    return when {
        score >= 70 -> StatusGreen
        score >= 40 -> StatusAmber
        else -> StatusRed
    }
}

fun scoreStatusColor(score: Int, isConnected: Boolean): Color = scoreColor(score, isConnected)

private val SignalSpotColorScheme = darkColorScheme(
    primary = AccentCyan,
    onPrimary = BgDeep,
    secondary = AccentViolet,
    onSecondary = TextPrimary,
    background = BgDeep,
    onBackground = TextPrimary,
    surface = CardGlass,
    onSurface = TextPrimary,
    surfaceVariant = BgElevated,
    onSurfaceVariant = TextSecondary,
    error = StatusRed,
    onError = TextPrimary
)

private val SignalSpotTypography = Typography(
    headlineLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        color = TextPrimary
    ),
    headlineSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        color = TextPrimary
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = TextPrimary
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = TextSecondary
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = TextSecondary
    )
)

@Composable
fun SignalSpotTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SignalSpotColorScheme,
        typography = SignalSpotTypography,
        content = content
    )
}
