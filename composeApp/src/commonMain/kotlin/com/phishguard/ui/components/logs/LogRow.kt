package com.phishguard.ui.components.logs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.phishguard.features.threatlog.ThreatEvent
import com.phishguard.ui.components.common.GlowIcon
import com.phishguard.ui.components.common.NeonPill
import com.phishguard.ui.theme.PgType

/** One entry in Activity Logs: round icon, sender, preview, time and a status badge. */
@Composable
fun LogRow(event: ThreatEvent, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val style = logStyle(event.channel, event.verdict)
    Row(
        modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        GlowIcon(style.icon, style.color, size = 46.dp, circle = true)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    event.source,
                    style = PgType.Subtitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                NeonPill(style.badge, style.color)
            }
            Text(
                "${event.verdict.channel.label} · ${event.preview}",
                style = PgType.Body,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
            Text(event.timeLabel, style = PgType.Caption, modifier = Modifier.padding(top = 2.dp))
        }
    }
}
