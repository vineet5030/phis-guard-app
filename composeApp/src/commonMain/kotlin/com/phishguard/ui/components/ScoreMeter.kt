package com.phishguard.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.phishguard.core.RiskTier
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType
import com.phishguard.ui.theme.tierColor
import kotlin.math.roundToInt

/** Horizontal bar that fills with the risk score (0–100%). */
@Composable
fun ScoreMeter(score: Double, tier: RiskTier, modifier: Modifier = Modifier) {
    val c = tierColor(tier)
    val pct = (score * 100).roundToInt().coerceIn(0, 100)
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth()) {
            Text(Strings.RiskScore, style = PgType.Label, modifier = Modifier.weight(1f))
            Text("$pct%", style = PgType.Label.copy(color = c))
        }
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(PgColors.SurfaceHigh)
        ) {
            Box(
                Modifier.fillMaxHeight().fillMaxWidth(maxOf(pct, 2) / 100f).clip(RoundedCornerShape(50)).background(c)
            )
        }
    }
}
