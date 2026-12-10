package com.phishguard.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.phishguard.core.Channel
import com.phishguard.features.threatlog.ThreatEvent
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/** Pops up when you tap an Activity item: full text, verdict and Block / Not spam buttons. */
@Composable
fun EventDetailDialog(
    event: ThreatEvent,
    onDismiss: () -> Unit,
    onBlock: () -> Unit,
    onNotSpam: () -> Unit,
) {
    val canActOnSender = (event.channel == Channel.CALL || event.channel == Channel.SMS) &&
        event.source.any { it.isDigit() }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PgColors.Surface,
        title = { Text(event.source, style = PgType.Title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(event.preview, style = PgType.Body)
                Spacer(Modifier.height(16.dp))
                VerdictPanel(event.verdict)
            }
        },
        confirmButton = {
            if (canActOnSender) {
                TextButton(onClick = onBlock) { Text(Strings.BlockSender, color = PgColors.Danger) }
            }
        },
        dismissButton = {
            Column {
                if (canActOnSender) {
                    TextButton(onClick = onNotSpam) { Text(Strings.NotSpam, color = PgColors.Safe) }
                }
                TextButton(onClick = onDismiss) { Text(Strings.Close, color = PgColors.TextSecondary) }
            }
        },
    )
}
