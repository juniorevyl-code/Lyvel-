package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Lyvel Signature Gradient Colors
val LyvelViolet = Color(0xFF8A2387)
val LyvelSunsetCoral = Color(0xFFE94057)
val LyvelSunriseAmber = Color(0xFFF27121)
val LyvelPink = Color(0xFFFF3366)
val LyvelElectricPurple = Color(0xFF9D4EDD)
val LyvelCyan = Color(0xFF00F2FE)
val LyvelGreen = Color(0xFF10B981)

// Dark Theme Colors
val DarkBackground = Color(0xFF0A0B10)
val DarkSurface = Color(0xFF13141F)
val DarkSurfaceVariant = Color(0xFF1B1D2C)
val DarkElevated = Color(0xFF24273A)
val DarkOutline = Color(0xFF2C2F45)
val DarkTextPrimary = Color(0xFFF9FAFB)
val DarkTextSecondary = Color(0xFF9CA3AF)
val DarkTextMuted = Color(0xFF6B7280)

// Light Theme Colors
val LightBackground = Color(0xFFFFFFFF)
val LightSurface = Color(0xFFF9FAFB)
val LightSurfaceVariant = Color(0xFFF3F4F6)
val LightOutline = Color(0xFFE5E7EB)
val LightTextPrimary = Color(0xFF111827)
val LightTextSecondary = Color(0xFF4B5563)
val LightTextMuted = Color(0xFF9CA3AF)

// Gradients
val LyvelStoryGradient = Brush.linearGradient(
    colors = listOf(LyvelViolet, LyvelSunsetCoral, LyvelSunriseAmber)
)

val LyvelLiveGradient = Brush.linearGradient(
    colors = listOf(Color(0xFFFF0844), Color(0xFFFFB199))
)

val LyvelSeenStoryGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF4B5563), Color(0xFF374151))
)

val LyvelCardGlassGradient = Brush.verticalGradient(
    colors = listOf(Color(0x33FFFFFF), Color(0x05FFFFFF))
)
