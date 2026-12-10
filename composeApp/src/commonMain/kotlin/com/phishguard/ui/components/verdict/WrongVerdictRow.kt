package com.phishguard.ui.components.verdict

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.phishguard.core.RiskTier
import com.phishguard.features.feedback.UserVerdict
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/**
 * "Wrong verdict?" — lets the user say a flagged item is actually safe, or a
 * safe-looking one is actually a scam. Reversible; stored on this phone only.
 */
@Composable
fun WrongVerdictRow(
    tier: RiskTier,
    answer: UserVerdict?,
    onAnswer: (UserVerdict) -> Unit,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Text("Wrong verdict?", style = PgType.Subtitle)
        if (answer == null) {
            val (label, value) = if (tier == RiskTier.ALLOW) "It's a scam" to UserVerdict.ACTUALLY_SCAM
            else "It's actually safe" to UserVerdict.ACTUALLY_SAFE
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 6.dp)) {
                OutlinedButton(onClick = { onAnswer(value) }) { Text(label, color = PgColors.TextPrimary) }
            }
            Text("Your answer stays on this phone and helps tune detection later.", style = PgType.Caption, modifier = Modifier.padding(top = 4.dp))
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (answer == UserVerdict.ACTUALLY_SCAM) "You marked this as a scam. Saved on this phone only."
                    else "You marked this as safe. Saved on this phone only.",
                    style = PgType.Body.copy(color = PgColors.Teal),
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onUndo) { Text("Undo", color = PgColors.Green) }
            }
        }
    }
}
