package com.phishguard.ui.components.logs

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/** "TODAY ──────────" divider between groups of log entries. */
@Composable
fun DayHeader(label: String, modifier: Modifier = Modifier) {
    Row(modifier.padding(top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = PgType.Section)
        Spacer(Modifier.width(12.dp))
        HorizontalDivider(Modifier.weight(1f), color = PgColors.Divider)
    }
}
