package com.phishguard.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.phishguard.core.Verdict
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.PgType
import com.phishguard.ui.theme.tierColor

/** The full result of a check: verdict, score bar, time taken and the reasons. */
@Composable
fun VerdictPanel(verdict: Verdict, modifier: Modifier = Modifier) {
    val c = tierColor(verdict.tier)
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ChannelBubble(verdict.channel, c)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(verdict.tier.label, style = PgType.Title.copy(color = c))
                Text("${verdict.channel.label} · decided in ${formatMicros(verdict.elapsedMicros)}", style = PgType.Caption)
            }
        }
        Spacer(Modifier.height(14.dp))
        ScoreMeter(verdict.score, verdict.tier)
        Spacer(Modifier.height(14.dp))
        Text(Strings.WhyTitle, style = PgType.Subtitle)
        Spacer(Modifier.height(6.dp))
        ReasonList(verdict.reasons, c)
    }
}
