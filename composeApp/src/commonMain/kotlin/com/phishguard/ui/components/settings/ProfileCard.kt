package com.phishguard.ui.components.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.phishguard.ui.components.common.GlassCard
import com.phishguard.ui.components.common.NeonPill
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/** Top card on Settings. PhishGuard needs no account, so it describes this phone. */
@Composable
fun ProfileCard(deviceName: String, protected: Boolean, modifier: Modifier = Modifier) {
    GlassCard(modifier, tint = PgColors.Green) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(contentAlignment = Alignment.BottomCenter) {
                Box(
                    Modifier.size(64.dp).clip(CircleShape).background(PgColors.SurfaceHigh)
                        .border(2.dp, PgColors.Green, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Outlined.PhoneAndroid, null, tint = PgColors.Green, modifier = Modifier.size(32.dp)) }
                NeonPill(if (protected) Strings.Protected else Strings.Off, PgColors.Green, filled = true, modifier = Modifier.offset(y = 8.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(Strings.ProfileName, style = PgType.Title)
                Text(deviceName, style = PgType.Body)
                Text(Strings.ProfilePlan, style = PgType.Caption)
            }
        }
    }
}
