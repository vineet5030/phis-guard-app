package com.phishguard.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Text sizes and weights. */
object PgType {
    val AppTitle = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = PgColors.TextPrimary)
    val HeroTitle = TextStyle(fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = PgColors.TextPrimary, letterSpacing = 0.3.sp)
    val Display = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = PgColors.TextPrimary)
    val Title = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold, color = PgColors.TextPrimary)
    val UnitTitle = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = PgColors.TextPrimary, letterSpacing = 0.2.sp)
    val TileTitle = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = PgColors.TextPrimary)
    val Subtitle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = PgColors.TextPrimary)
    val Body = TextStyle(fontSize = 14.sp, color = PgColors.TextSecondary, lineHeight = 20.sp)
    val Section = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = PgColors.TextSecondary, letterSpacing = 1.sp)
    val Label = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, color = PgColors.TextSecondary)
    val Badge = TextStyle(fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
    val Caption = TextStyle(fontSize = 12.sp, color = PgColors.TextMuted, lineHeight = 16.sp)
}
