package com.phishguard.ui.components.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.phishguard.ui.components.common.DotLine
import com.phishguard.ui.components.common.GlassCard
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/** "YOUR PHONE IS SECURED / AI Shield: ACTIVE" banner with the radar behind it. */
@Composable
fun HeroStatusCard(
    secured: Boolean,
    threatsBlocked: Int,
    coveragePercent: Int,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    preview: Boolean = false,
) {
    val color = if (secured && !preview) PgColors.Green else PgColors.Warn
    val title = when { preview -> Strings.HeroPreview; secured -> Strings.HeroSecured; else -> Strings.HeroAtRisk }
    val sub = when { preview -> Strings.HeroShieldSimulated; secured -> Strings.HeroShieldOn; else -> Strings.HeroShieldPartial }
    GlassCard(modifier, contentPadding = PaddingValues(0.dp)) {
        Box(Modifier.fillMaxWidth().height(150.dp)) {
            RadarSweep(color, Modifier.matchParentSize(), animate)
            Column(
                Modifier.align(Alignment.Center).padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(title, style = PgType.HeroTitle, textAlign = TextAlign.Center)
                Text(
                    sub,
                    style = PgType.Subtitle.copy(color = color),
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        HorizontalDivider(color = PgColors.Divider, modifier = Modifier.padding(horizontal = 20.dp))
        DotLine(
            listOf(Strings.ThreatsBlocked to "$threatsBlocked", Strings.LiveCoverage to if (preview) Strings.Simulated else "$coveragePercent%"),
            center = true,
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 12.dp),
        )
    }
}
