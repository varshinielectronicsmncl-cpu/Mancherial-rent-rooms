package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Primary Brand Palette — Purple to Pink with Teal & Lavender
val VioletDeep = Color(0xFF5B21B6)
val VioletPrimary = Color(0xFF6D28D9)
val PurpleVibrant = Color(0xFF9333EA)
val PinkAccent = Color(0xFFEC4899)
val PinkDeep = Color(0xFFDB2777)

val TealAccent = Color(0xFF0D9488)
val TealContainer = Color(0xFFCCFBF1)
val TealDark = Color(0xFF0F766E)

val LavenderBackground = Color(0xFFF6F3FF)
val LavenderSurface = Color(0xFFFFFFFF)
val LavenderSurfaceVariant = Color(0xFFEDE9FE)
val LavenderBorder = Color(0xFFDDD6FE)

val TextPrimary = Color(0xFF1E1B4B)
val TextSecondary = Color(0xFF5B5578)
val TextMuted = Color(0xFF7C7699)

val EmeraldAvailable = Color(0xFF059669)
val EmeraldContainer = Color(0xFFD1FAE5)
val AmberPending = Color(0xFFD97706)
val AmberContainer = Color(0xFFFEF3C7)
val CoralBooked = Color(0xFFDC2626)
val CoralContainer = Color(0xFFFEE2E2)
val WhatsAppGreen = Color(0xFF16A34A)

// Dark Theme Tokens
val DarkBackground = Color(0xFF13111C)
val DarkSurface = Color(0xFF1D1A2B)
val DarkSurfaceVariant = Color(0xFF2B2640)
val DarkTextPrimary = Color(0xFFF5F3FF)
val DarkTextSecondary = Color(0xFFC4B5FD)

val HeaderGradientBrush = Brush.linearGradient(
    colors = listOf(VioletDeep, PurpleVibrant, PinkAccent)
)

val RentBadgeGradientBrush = Brush.horizontalGradient(
    colors = listOf(VioletPrimary, PinkDeep)
)

val TealGradientBrush = Brush.horizontalGradient(
    colors = listOf(TealAccent, Color(0xFF14B8A6))
)
