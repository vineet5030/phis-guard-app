package com.phishguard.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The big glowing shield on the Home screen. A tick when protected, "!" when not. */
@Composable
fun ShieldBadge(color: Color, ok: Boolean, modifier: Modifier = Modifier, size: Dp = 96.dp) {
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension
        fun p(x: Float, y: Float) = Offset(x * s, y * s)

        // soft glow
        drawCircle(
            Brush.radialGradient(listOf(color.copy(alpha = 0.35f), Color.Transparent), center = p(0.5f, 0.5f), radius = s * 0.55f),
            radius = s * 0.55f,
            center = p(0.5f, 0.5f),
        )

        val shield = Path().apply {
            moveTo(0.5f * s, 0.08f * s)
            lineTo(0.84f * s, 0.21f * s)
            lineTo(0.82f * s, 0.52f * s)
            quadraticTo(0.77f * s, 0.8f * s, 0.5f * s, 0.93f * s)
            quadraticTo(0.23f * s, 0.8f * s, 0.18f * s, 0.52f * s)
            lineTo(0.16f * s, 0.21f * s)
            close()
        }
        drawPath(shield, Brush.verticalGradient(listOf(color, color.copy(alpha = 0.55f)), startY = 0f, endY = s))

        val mark = Stroke(width = s * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val ink = Color(0xFF06101F)
        if (ok) {
            val tick = Path().apply {
                moveTo(0.34f * s, 0.5f * s)
                lineTo(0.46f * s, 0.62f * s)
                lineTo(0.67f * s, 0.39f * s)
            }
            drawPath(tick, ink, style = mark)
        } else {
            drawLine(ink, p(0.5f, 0.32f), p(0.5f, 0.56f), strokeWidth = mark.width, cap = StrokeCap.Round)
            drawCircle(ink, mark.width * 0.6f, p(0.5f, 0.7f))
        }
    }
}
