package com.phishguard.ui.components.logs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.phishguard.ui.components.common.DotLine
import com.phishguard.ui.model.ThreatCounts
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.PgColors

/** "7 Threats Caught • 4 Blocked • 3 Warned • 16 Checked" — same numbers as Home and Shield. */
@Composable
fun LogSummaryStrip(counts: ThreatCounts, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(12.dp)
    DotLine(
        listOf(
            Strings.ThreatsCaught to "${counts.caught}",
            Strings.Blocked to "${counts.blocked}",
            Strings.Warned to "${counts.warned}",
            Strings.Checked to "${counts.checked}",
        ),
        center = true,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(PgColors.Surface.copy(alpha = 0.6f))
            .border(1.dp, PgColors.Outline, shape)
            .padding(vertical = 10.dp, horizontal = 8.dp),
    )
}
