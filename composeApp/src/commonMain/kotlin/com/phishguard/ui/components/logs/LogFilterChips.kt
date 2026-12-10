package com.phishguard.ui.components.logs

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.phishguard.ui.model.LogFilter
import com.phishguard.ui.theme.PgColors

/** "All (248) · Calls (184) · SMS (64) …" Material 3 filter chips. They wrap to a second line on narrow phones. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LogFilterChips(
    selected: LogFilter,
    counts: Map<LogFilter, Int>,
    onSelect: (LogFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
        LogFilter.entries.forEach { f ->
            val isSel = f == selected
            FilterChip(
                selected = isSel,
                onClick = { onSelect(f) },
                label = { Text("${f.label} (${counts[f] ?: 0})", fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal) },
                shape = RoundedCornerShape(50),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = PgColors.Surface.copy(alpha = 0.6f),
                    labelColor = PgColors.TextPrimary,
                    selectedContainerColor = PgColors.Green.copy(alpha = 0.85f),
                    selectedLabelColor = PgColors.OnAccent,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSel,
                    borderColor = PgColors.Outline,
                    selectedBorderColor = PgColors.Green,
                ),
            )
        }
    }
}
