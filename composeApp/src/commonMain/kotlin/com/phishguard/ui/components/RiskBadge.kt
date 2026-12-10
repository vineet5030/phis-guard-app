package com.phishguard.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.phishguard.core.RiskTier
import com.phishguard.ui.theme.Dimens
import com.phishguard.ui.theme.PgType
import com.phishguard.ui.theme.tierColor

/** Small coloured pill: Safe / Suspicious / Blocked. */
@Composable
fun RiskBadge(tier: RiskTier, modifier: Modifier = Modifier) {
    val c = tierColor(tier)
    Text(
        text = tier.label,
        style = PgType.Label.copy(color = c),
        modifier = modifier
            .clip(RoundedCornerShape(Dimens.PillRadius))
            .background(c.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}
