package com.phishguard.ui.components.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.phishguard.ui.components.common.GlassCard
import com.phishguard.ui.components.common.SectionHeader
import com.phishguard.ui.theme.PgColors

/** A titled block of settings rows, separated by thin lines. */
@Composable
fun SettingsGroup(title: String, modifier: Modifier = Modifier, rows: List<@Composable () -> Unit>) {
    Column(modifier) {
        SectionHeader(title, Modifier.padding(bottom = 6.dp))
        GlassCard(contentPadding = PaddingValues(0.dp)) {
            rows.forEachIndexed { i, row ->
                if (i > 0) HorizontalDivider(color = PgColors.Divider, modifier = Modifier.padding(start = 56.dp))
                row()
            }
        }
    }
}
