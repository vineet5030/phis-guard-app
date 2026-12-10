package com.phishguard.ui.components.verdict

import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.phishguard.core.RiskTier
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType
import com.phishguard.ui.theme.tierColor
import kotlin.math.roundToInt
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription

/** Bar that fills with the risk score (0–100%). */
@Composable
fun ScoreMeter(score: Double, tier: RiskTier, modifier: Modifier = Modifier, color: androidx.compose.ui.graphics.Color = tierColor(tier)) {
    val c = color
    val pct = (score * 100).roundToInt().coerceIn(0, 100)
    Column(modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = "${Strings.RiskScore}: $pct percent" }) {
        Row(Modifier.fillMaxWidth()) {
            Text(Strings.RiskScore, style = PgType.Label, modifier = Modifier.weight(1f))
            Text("$pct%", style = PgType.Label.copy(color = c))
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { maxOf(pct, 2) / 100f },
            modifier = Modifier.fillMaxWidth().height(8.dp),
            color = c,
            trackColor = PgColors.SurfaceHigh,
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
    }
}
