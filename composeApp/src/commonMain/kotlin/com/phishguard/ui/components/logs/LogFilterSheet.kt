package com.phishguard.ui.components.logs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.phishguard.ui.components.common.InfoSheet
import com.phishguard.ui.model.LogFilter
import com.phishguard.ui.model.RiskFilter
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/** Opened by the filter icon on Logs: pick a channel and a risk level. */
@Composable
fun LogFilterSheet(
    channel: LogFilter,
    risk: RiskFilter,
    counts: Map<LogFilter, Int>,
    onChannel: (LogFilter) -> Unit,
    onRisk: (RiskFilter) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    InfoSheet("Filter logs", onDismiss) {
        Text("TYPE", style = PgType.Section)
        LogFilter.entries.forEach { f ->
            RadioRow("${f.label} (${counts[f] ?: 0})", f == channel) { onChannel(f) }
        }
        Spacer(Modifier.height(10.dp))
        Text("RISK LEVEL", style = PgType.Section)
        RiskFilter.entries.forEach { r -> RadioRow(r.label, r == risk) { onRisk(r) } }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onReset, modifier = Modifier.weight(1f)) { Text("Reset", color = PgColors.TextPrimary) }
            Button(
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = PgColors.Green, contentColor = PgColors.OnAccent),
            ) { Text("Show results") }
        }
    }
}

@Composable
private fun RadioRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected, onClick, colors = RadioButtonDefaults.colors(selectedColor = PgColors.Green))
        Text(label, style = PgType.Subtitle)
    }
}
