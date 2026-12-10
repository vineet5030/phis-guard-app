package com.phishguard.ui.components.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import com.phishguard.ui.theme.PgColors

/** Dark gradient behind every screen, with a faint green glow at the top. */
@Composable
fun ScreenBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier
            .fillMaxSize()
            .background(PgColors.ScreenBrush)
            .drawBehind {
                drawCircle(
                    Brush.radialGradient(
                        listOf(PgColors.Green.copy(alpha = 0.10f), PgColors.Green.copy(alpha = 0f)),
                        center = Offset(size.width * 0.5f, size.height * 0.12f),
                        radius = size.width * 0.9f,
                    ),
                    radius = size.width * 0.9f,
                    center = Offset(size.width * 0.5f, size.height * 0.12f),
                )
            },
        content = content,
    )
}
