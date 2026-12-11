package com.phishguard.ui.components.verdict

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.phishguard.core.Verdict
import com.phishguard.ui.components.common.GlowIcon
import com.phishguard.ui.components.common.NeonPill
import com.phishguard.ui.components.logs.logStyle
import com.phishguard.ui.model.NextStep
import com.phishguard.ui.model.RiskWording
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.PgType
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.verdictColor

/** The full result of a check: verdict, score bar, time taken and the reasons. */
@Composable
fun VerdictPanel(verdict: Verdict, modifier: Modifier = Modifier) {
    val c = verdictColor(verdict)
    val style = logStyle(verdict.channel, verdict)
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlowIcon(style.icon, c, size = 46.dp, circle = true)
            Spacer(Modifier.width(12.dp))
            // Title and badge stacked, so the verdict word never breaks mid-word on large fonts.
            Column(Modifier.weight(1f)) {
                Text(RiskWording.title(verdict), style = PgType.Title.copy(color = c))
                NeonPill(style.badge, c, Modifier.padding(vertical = 3.dp))
                Text("${Strings.DecidedIn} ${formatMicros(verdict.elapsedMicros)}", style = PgType.Caption)
            }
        }
        Spacer(Modifier.height(14.dp))
        ScoreMeter(verdict.score, verdict.tier, color = c)
        // Next step first: it's what the user needs most, before the details.
        Spacer(Modifier.height(14.dp))
        Text("What to do", style = PgType.Subtitle.copy(color = c))
        Text(NextStep.of(verdict), style = PgType.Body.copy(color = PgColors.TextPrimary), modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(14.dp))
        Text(RiskWording.reasonsHeader(verdict), style = PgType.Subtitle)
        Spacer(Modifier.height(6.dp))
        ReasonList(verdict.reasons, c)
        Text(RiskWording.legend(), style = PgType.Caption, modifier = Modifier.padding(top = 10.dp))
    }
}

/** 420 → "0.42 ms", 2_300 → "2.3 ms". */
fun formatMicros(micros: Long): String {
    val ms = micros / 1000.0
    val rounded = if (ms < 1) (ms * 100).toLong() / 100.0 else (ms * 10).toLong() / 10.0
    return "$rounded ms"
}
