package com.phishguard.ui.components.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GppGood
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.PgColors
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay

/**
 * TV-style brand intro (about 1.8 s): the shield glows in, then a band of light sweeps
 * across "PHISHGUARD AI", the tagline fades up, and everything fades into the app.
 * Tap anywhere to skip. Uses only the app's own logo and name.
 */
@Composable
fun IntroSplash(onFinished: () -> Unit) {
    val logo = remember { Animatable(0f) }      // shield scale + glow
    val sweep = remember { Animatable(0f) }     // light band across "PHISHGUARD" (0 = before, 1 = past the end)
    val sweepAi = remember { Animatable(0f) }   // then across "AI"
    val tagline = remember { Animatable(0f) }
    val fadeOut = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        coroutineScope {
            listOf(
                async { logo.animateTo(1f, tween(650, easing = FastOutSlowInEasing)) },
                async {
                    delay(300)
                    sweep.animateTo(1f, tween(700, easing = LinearEasing))
                    sweepAi.animateTo(1f, tween(250, easing = LinearEasing))
                },
                async { delay(800); tagline.animateTo(1f, tween(450)) },
            ).awaitAll()
        }
        delay(150)
        fadeOut.animateTo(0f, tween(300))
        onFinished()
    }

    Box(
        Modifier.fillMaxSize()
            .background(PgColors.ScreenBrush)
            .alpha(fadeOut.value)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onFinished() }
            .semantics { contentDescription = "${Strings.AppName} ${Strings.AppNameAccent}. Tap to skip." },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(contentAlignment = Alignment.Center) {
                // soft glow behind the shield
                Canvas(Modifier.size(170.dp).alpha(logo.value)) {
                    drawCircle(
                        Brush.radialGradient(listOf(PgColors.Teal.copy(alpha = 0.45f), Color.Transparent)),
                        radius = size.minDimension / 2,
                    )
                }
                Icon(
                    Icons.Outlined.GppGood,
                    contentDescription = null,
                    tint = PgColors.Teal,
                    modifier = Modifier.size(84.dp).scale(0.6f + 0.4f * logo.value).alpha(logo.value),
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SweepText(Strings.AppName.uppercase(), sweep.value, Silver)
                Text("  ", fontSize = 34.sp)
                SweepText(Strings.AppNameAccent, sweepAi.value, PgColors.Green)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Scam protection on your phone",
                style = TextStyle(fontSize = 15.sp, color = PgColors.TextSecondary, letterSpacing = 1.sp),
                modifier = Modifier.alpha(tagline.value),
            )
        }
    }
}

/** Brushed-silver letters, so the white light band clearly stands out as it passes. */
private val Silver = Color(0xFF9FB3C4)

/**
 * Big letters with a white band of light passing over them. [position] goes 0 → 1:
 * the band starts just left of the word and ends just right of it, whatever the
 * screen density (the band width is in dp, the word width is measured).
 *
 * The letters are drawn in a plain colour and the band is a separate layer painted
 * only onto the letter pixels (SrcAtop in an offscreen layer). A gradient text brush
 * is not used, because Android's "High contrast text" setting drops text brushes and
 * fills the letters black; a layer drawn after the text survives that setting.
 */
@Composable
private fun SweepText(text: String, position: Float, base: Color) {
    val band = with(LocalDensity.current) { 48.dp.toPx() }
    Text(
        text,
        modifier = Modifier
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                val x = -band + position * (size.width + 2 * band)
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, Color.White, Color.Transparent),
                        start = Offset(x - band, 0f),
                        end = Offset(x + band, band * 0.6f),
                    ),
                    blendMode = BlendMode.SrcAtop,
                )
            },
        style = TextStyle(
            color = base,
            fontSize = 34.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 4.sp,
        ),
    )
}
