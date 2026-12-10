package com.phishguard.ui.components.verdict

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
    // Shown once after Undo, so the user sees the answer really was removed.
    var justUndone by remember { mutableStateOf(false) }
    Column(modifier) {
        Text("Wrong verdict?", style = PgType.Subtitle)
        if (answer == null) {
            val (label, value) = if (tier == RiskTier.ALLOW) "It's a scam" to UserVerdict.ACTUALLY_SCAM
            else "It's actually safe" to UserVerdict.ACTUALLY_SAFE
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 6.dp)) {
                OutlinedButton(onClick = { justUndone = false; onAnswer(value) }) { Text(label, color = PgColors.TextPrimary) }
            }
            Text(
                if (justUndone) "Answer removed. The original verdict stands."
                else "Your answer is saved on this phone only. It doesn't change the score or block anything by itself.",
                style = PgType.Caption.copy(color = if (justUndone) PgColors.Teal else PgColors.TextMuted),
                modifier = Modifier.padding(top = 4.dp),
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    (if (answer == UserVerdict.ACTUALLY_SCAM) "✓ Saved: you marked this as a scam." else "✓ Saved: you marked this as safe.") +
                        " Kept on this phone after restart.",
                    style = PgType.Body.copy(color = PgColors.Teal),
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { justUndone = true; onUndo() }) { Text("Undo", color = PgColors.Green) }
            }
        }
    }
}
