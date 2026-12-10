package com.phishguard.ui.components.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.phishguard.ui.theme.Dimens
import com.phishguard.ui.theme.PgColors

/**
 * The frosted, softly-tinted panel used everywhere.
 * Pass [tint] to give it a coloured glow (e.g. green for the Call unit).
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    tint: Color? = null,
    radius: Dp = Dimens.CardRadius,
    contentPadding: PaddingValues = PaddingValues(Dimens.CardPadding),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    val fill = if (tint != null) {
        Brush.linearGradient(listOf(tint.copy(alpha = 0.20f), PgColors.Surface.copy(alpha = 0.85f), PgColors.Surface.copy(alpha = 0.9f)))
    } else {
        Brush.verticalGradient(listOf(PgColors.SurfaceHigh.copy(alpha = 0.85f), PgColors.Surface.copy(alpha = 0.85f)))
    }
    val edge = (tint ?: Color.White).copy(alpha = if (tint != null) 0.35f else 0.10f)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(fill)
            .border(Dimens.BorderWidth, edge, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content,
    )
}
