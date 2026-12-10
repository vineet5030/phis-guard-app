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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.phishguard.features.threatlog.ThreatEvent
import com.phishguard.ui.theme.PgType
import com.phishguard.ui.theme.tierColor

/** One line in the Activity list: icon, who sent it, a preview, the verdict and the time. */
@Composable
fun ThreatRow(event: ThreatEvent, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = tierColor(event.verdict.tier)
    PgCard(modifier, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ChannelBubble(event.channel, c)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(event.source, style = PgType.Subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(event.preview, style = PgType.Body, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                RiskBadge(event.verdict.tier)
                Spacer(Modifier.height(6.dp))
                Text(event.timeLabel, style = PgType.Caption)
            }
        }
    }
}
