package com.phishguard.ui.components.verdict

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.phishguard.features.feedback.VerdictFeedback
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.phishguard.core.Channel
import com.phishguard.features.threatlog.ThreatEvent
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/**
 * Android-style bottom sheet that slides up when you tap a log entry:
 * full text, verdict, and Not spam / Block sender / Report spam buttons.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventDetailSheet(
    event: ThreatEvent,
    onDismiss: () -> Unit,
    onBlock: () -> Unit,
    onNotSpam: () -> Unit,
    onReportSpam: () -> Unit = {},
) {
    val canActOnSender = (event.channel == Channel.CALL || event.channel == Channel.SMS) &&
        event.source.any { it.isDigit() }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = PgColors.Surface,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding(),
        ) {
            Text(event.source, style = PgType.Title)
            Text("${event.channel.label} · ${event.timeLabel}", style = PgType.Caption)
            Spacer(Modifier.height(10.dp))
            Text(event.preview, style = PgType.Body)
            Spacer(Modifier.height(16.dp))
            VerdictPanel(event.verdict)
            LinkDetails(event.preview, Modifier.padding(top = 16.dp))
            Spacer(Modifier.height(16.dp))
            val answers by VerdictFeedback.answers.collectAsState()
            WrongVerdictRow(
                tier = event.verdict.tier,
                answer = answers[event.id],
                onAnswer = { VerdictFeedback.set(event.id, it) },
                onUndo = { VerdictFeedback.clear(event.id) },
            )
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (canActOnSender) {
                    OutlinedButton(onClick = onNotSpam, modifier = Modifier.weight(1f)) { Text(Strings.NotSpam, color = PgColors.Green) }
                    Button(
                        onClick = onBlock,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = PgColors.Danger),
                    ) { Text(Strings.BlockSender, color = PgColors.OnAccent) }
                } else {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text(Strings.Close, color = PgColors.TextPrimary) }
                }
            }
            if (canActOnSender) {
                OutlinedButton(onClick = onReportSpam, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                    Text(Strings.ReportSpam, color = PgColors.Orange)
                }
                Text(
                    "Report spam adds the number to your spam list on this phone (nothing is sent). Its next call rings with a warning; after 2 reports it's rejected if Auto-Drop is on.",
                    style = PgType.Caption, modifier = Modifier.padding(top = 6.dp),
                )
            }
            if (!canActOnSender) {
                Text(Strings.SenderActionsNote, style = PgType.Caption, modifier = Modifier.padding(top = 10.dp))
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
