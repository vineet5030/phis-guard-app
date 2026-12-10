package com.phishguard.ui.components.shield

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.model.Format
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/** The glowing cyan→green ring with "ACTIVE / 99.4% / Block Rate" inside. */
@Composable
fun DefenseRing(percent: Double?, modifier: Modifier = Modifier, diameter: Dp = 180.dp, preview: Boolean = false, live: Boolean = true) {
    val progress by animateFloatAsState(((percent ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f), tween(1200), label = "ring")
    val spoken = if (percent == null) "No threats caught yet" else "Auto-blocked ${Format.percent(percent)} of threats caught"
    Box(modifier.size(diameter).clearAndSetSemantics { contentDescription = spoken }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = diameter.toPx() * 0.07f
            val inset = stroke / 2 + diameter.toPx() * 0.06f
            val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            // soft halo rings
            for (i in 1..3) {
                drawCircle(PgColors.Cyan.copy(alpha = 0.06f), radius = this.size.minDimension / 2 - i * 2f, style = Stroke(1.5f))
            }
            drawArc(PgColors.SurfaceHigh, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
            drawArc(
                Brush.sweepGradient(listOf(PgColors.Blue, PgColors.Cyan, PgColors.Green, PgColors.Blue)),
                -90f, 360f * progress, false, topLeft, arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                when { preview -> Strings.Simulation; live -> Strings.Active; else -> "NOT FULLY LIVE" },
                style = PgType.Label.copy(color = if (preview || !live) PgColors.Warn else PgColors.Green),
            )
            Text(if (percent == null) "—" else Format.percent(percent), style = PgType.Display)
            Text(if (percent == null) Strings.NoThreatsYet else Strings.BlockRate, style = PgType.Body)
        }
    }
}
