package com.phishguard.ui.components.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.phishguard.ui.theme.PgColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The animated radar behind the hero text: rings, cross-hair and a rotating sweep. */
@Composable
fun RadarSweep(color: Color, modifier: Modifier = Modifier, animate: Boolean = true) {
    val angle by rememberInfiniteTransition(label = "radar").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing)),
        label = "sweep",
    )
    Canvas(modifier) {
        val c = Offset(size.width / 2, size.height / 2)
        val r = size.minDimension * 0.62f
        for (i in 1..4) {
            drawCircle(color.copy(alpha = 0.10f + 0.04f * i), radius = r * i / 4f, center = c, style = Stroke(1.2f))
        }
        drawLine(color.copy(alpha = 0.10f), Offset(c.x - r, c.y), Offset(c.x + r, c.y), 1f)
        drawLine(color.copy(alpha = 0.10f), Offset(c.x, c.y - r), Offset(c.x, c.y + r), 1f)
        val a = if (animate) angle else 210f
        if (animate) rotate(a, c) {
            drawCircle(
                Brush.sweepGradient(
                    0f to Color.Transparent, 0.80f to Color.Transparent, 1f to color.copy(alpha = 0.16f),
                    center = c,
                ),
                radius = r, center = c,
            )
        }
        // dark centre so the title on top stays readable while the sweep passes
        drawCircle(
            Brush.radialGradient(listOf(PgColors.Surface.copy(alpha = 0.92f), Color.Transparent), center = c, radius = r * 0.75f),
            radius = r * 0.75f, center = c,
        )
        val rad = a * PI / 180.0
        if (animate) drawLine(color.copy(alpha = 0.35f), c, Offset(c.x + r * cos(rad).toFloat(), c.y + r * sin(rad).toFloat()), 2.5f)
    }
}
