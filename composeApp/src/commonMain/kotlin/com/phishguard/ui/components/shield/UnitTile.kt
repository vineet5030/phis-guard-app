package com.phishguard.ui.components.shield

import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.phishguard.ui.components.common.GlassCard
import com.phishguard.ui.components.common.GlowIcon
import com.phishguard.ui.components.common.NeonPill
import com.phishguard.ui.model.ProtectionUnit
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.Dimens
import com.phishguard.ui.theme.PgType

/** One small square in the 3×3 grid of protection units on the Shield screen. */
@Composable
fun UnitTile(unit: ProtectionUnit, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    GlassCard(
        // Screen readers hear one sentence per tile instead of loose fragments.
        modifier.clearAndSetSemantics {
            contentDescription = "Module ${unit.number}, ${unit.title.lowercase()}: ${unit.subtitle}. Status: ${unit.status}."
            if (onClick != null) onClick(label = "Show details") { onClick(); true }
        },
        tint = unit.color,
        radius = Dimens.TileRadius,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
        onClick = onClick,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(Strings.Unit, style = PgType.Caption, modifier = Modifier.weight(1f))
            NeonPill(unit.number.toString().padStart(2, '0'), unit.color, filled = true)
        }
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            GlowIcon(unit.icon, unit.color, size = 40.dp, modifier = Modifier.padding(vertical = 6.dp))
            // Two lines for the title and three for the description, so nothing is cut off; tap for full details.
            Text(unit.title, style = PgType.TileTitle, textAlign = TextAlign.Center, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                unit.subtitle,
                style = PgType.Caption,
                textAlign = TextAlign.Center,
                maxLines = 3,
                minLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
            Spacer(Modifier.height(8.dp))
            NeonPill(unit.status, unit.color, compact = true)
        }
    }
}
