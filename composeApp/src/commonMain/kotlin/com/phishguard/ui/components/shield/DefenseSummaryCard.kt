package com.phishguard.ui.components.shield

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.phishguard.ui.components.common.DotLine
import com.phishguard.ui.components.common.GlassCard
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.PgType

/** "TOTAL SPAM DEFENSE" card: big ring plus a one-line summary. */
@Composable
fun DefenseSummaryCard(blockRate: Double, blockedToday: Int, totalChecked: Int, modifier: Modifier = Modifier) {
    GlassCard(modifier) {
        Text(Strings.TotalDefense, style = PgType.Title, modifier = Modifier.align(Alignment.CenterHorizontally))
        DefenseRing(blockRate, Modifier.align(Alignment.CenterHorizontally).padding(vertical = 10.dp))
        DotLine(
            listOf(Strings.BlockedToday to "$blockedToday", Strings.TotalShielded to "$totalChecked", Strings.AiEngine to ""),
            center = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
