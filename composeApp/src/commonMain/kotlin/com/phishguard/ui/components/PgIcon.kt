package com.phishguard.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import com.phishguard.core.Channel
import com.phishguard.ui.theme.Dimens

/** The app's line icons. Drawn in code so they look the same on Android and Windows. */
enum class PgIcon { CALL, SMS, EMAIL, LINK, HOME, ACTIVITY, CHECK, SETTINGS }

fun Channel.icon(): PgIcon = when (this) {
    Channel.CALL -> PgIcon.CALL
    Channel.SMS -> PgIcon.SMS
    Channel.EMAIL -> PgIcon.EMAIL
    Channel.LINK -> PgIcon.LINK
}

@Composable
fun PgIconView(icon: PgIcon, tint: Color, modifier: Modifier = Modifier, size: Dp = Dimens.IconSize) {
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension
        val stroke = Stroke(width = s * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun p(x: Float, y: Float) = Offset(x * s, y * s)
        fun line(a: Offset, b: Offset) = drawLine(tint, a, b, strokeWidth = stroke.width, cap = StrokeCap.Round)
        when (icon) {
            PgIcon.CALL -> {
                drawRoundRect(tint, p(0.28f, 0.08f), Size(0.44f * s, 0.84f * s), CornerRadius(0.1f * s), style = stroke)
                line(p(0.43f, 0.78f), p(0.57f, 0.78f))
            }
            PgIcon.SMS -> {
                drawRoundRect(tint, p(0.1f, 0.16f), Size(0.8f * s, 0.54f * s), CornerRadius(0.14f * s), style = stroke)
                drawPath(path(p(0.3f, 0.7f), p(0.24f, 0.88f), p(0.46f, 0.7f)), tint, style = stroke)
                for (x in listOf(0.33f, 0.5f, 0.67f)) drawCircle(tint, s * 0.045f, p(x, 0.43f))
            }
            PgIcon.EMAIL -> {
                drawRoundRect(tint, p(0.1f, 0.22f), Size(0.8f * s, 0.56f * s), CornerRadius(0.08f * s), style = stroke)
                drawPath(path(p(0.12f, 0.26f), p(0.5f, 0.55f), p(0.88f, 0.26f)), tint, style = stroke)
            }
            PgIcon.LINK -> rotate(-45f) {
                drawRoundRect(tint, p(0.06f, 0.36f), Size(0.5f * s, 0.28f * s), CornerRadius(0.14f * s), style = stroke)
                drawRoundRect(tint, p(0.44f, 0.36f), Size(0.5f * s, 0.28f * s), CornerRadius(0.14f * s), style = stroke)
            }
            PgIcon.HOME -> {
                drawPath(path(p(0.12f, 0.5f), p(0.5f, 0.16f), p(0.88f, 0.5f)), tint, style = stroke)
                drawRoundRect(tint, p(0.24f, 0.44f), Size(0.52f * s, 0.42f * s), CornerRadius(0.06f * s), style = stroke)
            }
            PgIcon.ACTIVITY -> {
                for (y in listOf(0.28f, 0.5f, 0.72f)) {
                    drawCircle(tint, s * 0.05f, p(0.16f, y))
                    line(p(0.32f, y), p(0.86f, y))
                }
            }
            PgIcon.CHECK -> {
                drawCircle(tint, 0.26f * s, p(0.43f, 0.43f), style = stroke)
                line(p(0.63f, 0.63f), p(0.86f, 0.86f))
            }
            PgIcon.SETTINGS -> {
                for ((y, knob) in listOf(0.26f to 0.35f, 0.5f to 0.66f, 0.74f to 0.45f)) {
                    line(p(0.12f, y), p(0.88f, y))
                    drawCircle(tint, 0.085f * s, p(knob, y))
                }
            }
        }
    }
}

private fun DrawScope.path(vararg points: Offset): Path = Path().apply {
    moveTo(points[0].x, points[0].y)
    for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
}
