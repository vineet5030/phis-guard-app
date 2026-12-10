package com.phishguard.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/** Top card on Home: the shield and "You're protected" (or a warning if something is off). */
@Composable
fun StatusHero(fullyProtected: Boolean, modifier: Modifier = Modifier) {
    val color = if (fullyProtected) PgColors.Safe else PgColors.Warn
    PgCard(modifier, color = PgColors.SurfaceHigh) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ShieldBadge(color, ok = fullyProtected)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(if (fullyProtected) Strings.Protected else Strings.PartlyProtected, style = PgType.Display)
                Text(if (fullyProtected) Strings.ProtectedSub else Strings.PartlySub, style = PgType.Body)
            }
        }
    }
}
