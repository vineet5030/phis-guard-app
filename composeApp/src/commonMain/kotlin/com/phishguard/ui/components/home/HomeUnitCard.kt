package com.phishguard.ui.components.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.phishguard.ui.components.common.DotLine
import com.phishguard.ui.components.common.GlassCard
import com.phishguard.ui.components.common.GlowIcon
import com.phishguard.ui.components.common.NeonPill
import com.phishguard.ui.components.common.NeonSwitch
import com.phishguard.ui.model.ProtectionUnit
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/**
 * A big protection unit on Home: badge, icon, title, on/off switch,
 * a stats line and a "View … history" link.
 */
@Composable
fun HomeUnitCard(
    unit: ProtectionUnit,
    onToggle: (Boolean) -> Unit,
    onViewHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = unit.color
    GlassCard(modifier, tint = c, contentPadding = PaddingValues(0.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlowIcon(unit.icon, c, size = 52.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    NeonPill("${Strings.Unit} ${unit.number.toString().padStart(2, '0')}", c)
                    Text(unit.title, style = PgType.UnitTitle, modifier = Modifier.padding(top = 6.dp))
                    Text(unit.subtitle, style = PgType.Body)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(unit.toggleLabel, style = PgType.Subtitle, modifier = Modifier.weight(1f))
                // The switch is the setting; the word next to it says whether it really runs.
                val (word, ok) = when {
                    !unit.enabled -> Strings.Off to false
                    unit.status == "Simulated" -> "ON · SIMULATED" to false
                    unit.status == "Needs access" -> "ON · NEEDS ACCESS" to false
                    else -> Strings.ActiveOn to true
                }
                Text(word, style = PgType.Label.copy(color = if (ok) PgColors.TextSecondary else PgColors.Warn))
                Spacer(Modifier.width(10.dp))
                NeonSwitch(unit.enabled, onToggle, c)
            }
            HorizontalDivider(color = PgColors.Divider)
            DotLine(unit.stats, valueColor = c)
        }
        HorizontalDivider(color = PgColors.Divider)
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onViewHistory).padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(unit.historyLabel, style = PgType.Subtitle.copy(color = c, fontWeight = FontWeight.SemiBold))
            Spacer(Modifier.width(6.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = c, modifier = Modifier.size(18.dp))
        }
    }
}
