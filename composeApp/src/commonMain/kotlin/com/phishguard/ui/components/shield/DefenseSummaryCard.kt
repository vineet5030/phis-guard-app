package com.phishguard.ui.components.shield

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.phishguard.ui.components.common.DotLine
import com.phishguard.ui.components.common.GlassCard
import com.phishguard.ui.model.ThreatCounts
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.PgType

/** "TOTAL SPAM DEFENSE" card: auto-block ring plus the same counts Home and Logs show. */
@Composable
fun DefenseSummaryCard(counts: ThreatCounts, preview: Boolean, modifier: Modifier = Modifier, live: Boolean = true) {
    GlassCard(modifier) {
        Text(Strings.TotalDefense, style = PgType.Title, modifier = Modifier.align(Alignment.CenterHorizontally))
        DefenseRing(counts.autoBlockRate, Modifier.align(Alignment.CenterHorizontally).padding(vertical = 10.dp), preview = preview, live = live)
        Text(
            if (counts.caught == 0) "No threats caught yet" else "${counts.blocked} of ${counts.caught} threats caught were auto-blocked",
            style = PgType.Subtitle,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
        )
        Text(
            Strings.RateExplained,
            style = PgType.Caption,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        )
        DotLine(
            listOf(
                Strings.ThreatsCaught to "${counts.caught}",
                Strings.Blocked to "${counts.blocked}",
                Strings.Warned to "${counts.warned}",
                Strings.Checked to "${counts.checked}",
            ),
            center = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            if (preview) Strings.AiEnginePreview else Strings.AiEngine,
            style = PgType.Caption,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 6.dp),
        )
    }
}
