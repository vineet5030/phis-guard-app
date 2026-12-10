package com.phishguard.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Every colour in the app. Change a value here and the whole UI follows.
 * Deep teal-navy base with neon accents, like the reference design.
 */
object PgColors {
    // Backgrounds (top of screen is a little greener, bottom a little bluer)
    val BackgroundTop = Color(0xFF0E2A2E)
    val Background = Color(0xFF0B1A24)
    val BackgroundBottom = Color(0xFF0A1220)
    val Surface = Color(0xFF14232F)
    val SurfaceHigh = Color(0xFF1B2D3B)
    val Outline = Color(0xFF2A3D4C)
    val Divider = Color(0x1FFFFFFF)

    // Text
    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFFA9B6C3)
    val TextMuted = Color(0xFF8C9DAD)   // ≈ 6:1 on the dark background (was 3.9:1)

    // Accents (one per protection unit)
    val Green = Color(0xFF34D399)
    val Cyan = Color(0xFF22D3EE)
    val Orange = Color(0xFFFB923C)
    val Purple = Color(0xFFA78BFA)
    val Blue = Color(0xFF60A5FA)
    val Magenta = Color(0xFFD679F2)
    val Teal = Color(0xFF2DD4BF)
    val Gold = Color(0xFFFBBF24)
    val Red = Color(0xFFF87171)

    // Meaning
    val Safe = Green
    val Warn = Gold
    val Danger = Red
    val Accent = Green
    val OnAccent = Color(0xFF04140E)

    /** The screen background gradient. */
    val ScreenBrush = Brush.verticalGradient(listOf(BackgroundTop, Background, BackgroundBottom))
}
