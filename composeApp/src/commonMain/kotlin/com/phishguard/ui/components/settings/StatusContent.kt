package com.phishguard.ui.components.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.phishguard.core.PermissionStatus
import com.phishguard.features.settings.Settings
import com.phishguard.ui.components.common.InfoParagraph
import com.phishguard.ui.components.common.LearnMore
import com.phishguard.ui.components.common.NeonPill
import com.phishguard.ui.model.ProtState
import com.phishguard.ui.model.ProtectionStatus
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/** Protection Status sheet: each protection is Live, Off, Needs permission or Simulated. */
@Composable
fun StatusContent(settings: Settings, perms: PermissionStatus, preview: Boolean) {
    Text(
        if (preview) "Windows preview: phone protections are simulated. Only Quick Scan really runs." else "Each protection needs one Android permission. Missing ones are marked in red.",
        style = PgType.Body.copy(color = if (preview) PgColors.Warn else PgColors.TextPrimary),
        modifier = Modifier.padding(bottom = 4.dp),
    )
    ProtectionStatus.lines(settings, perms, preview).forEachIndexed { i, line ->
        if (i > 0) HorizontalDivider(color = PgColors.Divider)
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(line.name, style = PgType.Subtitle)
                Text("Needs: ${line.needs}", style = PgType.Caption)
            }
            val c = when (line.state) {
                ProtState.LIVE -> PgColors.Green
                ProtState.OFF -> PgColors.TextMuted
                ProtState.NEEDS_PERMISSION -> PgColors.Danger
                ProtState.SIMULATED -> PgColors.Warn
            }
            NeonPill(line.state.label, c)
        }
    }
    InfoParagraph("Detection", ProtectionStatus.DETECTION_SHORT)
    InfoParagraph("Rules", "${ProtectionStatus.RULES_VERSION}, updated ${ProtectionStatus.RULES_UPDATED}. Works offline.")
    LearnMore("Learn more: rules vs AI", ProtectionStatus.DETECTION_NOTE)
    LearnMore("Learn more: how rules are updated", ProtectionStatus.RULES_NOTE)
    LearnMore("Learn more: Android & Google Play rules", ProtectionStatus.PLAY_NOTE)
}
