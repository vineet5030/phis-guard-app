package com.phishguard.ui.components.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.phishguard.data.demo.DemoRun
import com.phishguard.features.numbers.SpeedText
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType
import com.phishguard.ui.theme.tierColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Demo mode: runs the competition pack's 12 demo numbers and 13 sample messages through the
 * real checks and shows, for each one, the stage that decided, the decision, the score, the
 * reason and the time. Uses its own made-up lists; nothing is saved or logged.
 */
@Composable
fun DemoModeContent() {
    val scope = rememberCoroutineScope()
    var calls by remember { mutableStateOf<List<DemoRun.CallRow>?>(null) }
    var messages by remember { mutableStateOf<List<DemoRun.MessageRow>?>(null) }
    var running by remember { mutableStateOf(false) }

    Text(
        "Runs the 12 demo numbers and 13 sample messages from the competition pack through the same checks real calls and " +
            "messages use. The demo has its own contacts, block list and community list, so your lists, logs and settings are not touched.",
        style = PgType.Body,
    )
    Button(
        onClick = {
            running = true
            scope.launch {
                val (c, m) = withContext(Dispatchers.Default) { DemoRun.runCalls() to DemoRun.runMessages() }
                calls = c; messages = m; running = false
            }
        },
        enabled = !running,
        modifier = Modifier.padding(vertical = 10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = PgColors.Green, contentColor = PgColors.OnAccent),
    ) { Text(if (running) "Running…" else if (calls == null) "Run demo" else "Run again") }

    val c = calls
    val m = messages
    if (c != null && m != null) {
        val okCalls = c.count { it.passed }
        val okMessages = m.count { it.passed }
        val allOk = okCalls == c.size && okMessages == m.size
        Text(
            (if (allOk) "✓ " else "") + "$okCalls of ${c.size} calls and $okMessages of ${m.size} messages gave the expected result",
            style = PgType.Subtitle.copy(color = if (allOk) PgColors.Green else PgColors.Warn),
        )

        HorizontalDivider(color = PgColors.Divider, modifier = Modifier.padding(top = 14.dp))
        Text("Calls", style = PgType.Subtitle, modifier = Modifier.padding(top = 10.dp))
        Text("Stages in order: block list → saved contact → local spam list → AI number model. Auto-Drop is on, as in the brief.", style = PgType.Caption)
        c.forEach { r ->
            DemoRow(
                title = "${r.demo.number} · ${r.demo.note}",
                result = "${stageName(r.stage)} → ${r.decision.uppercase()} · ${(r.verdict.score * 100).toInt()}% · ${SpeedText.ms(r.micros)}",
                color = tierColor(r.verdict.tier),
                reason = r.verdict.reasons.firstOrNull().orEmpty() +
                    if (r.markedForLookup) " · marked for a background lookup" else "",
                passed = r.passed,
                expected = "${stageName(r.demo.expectedStage)} → ${r.demo.expectedDecision.uppercase()}",
            )
        }

        HorizontalDivider(color = PgColors.Divider, modifier = Modifier.padding(top = 14.dp))
        Text("Messages", style = PgType.Subtitle, modifier = Modifier.padding(top = 10.dp))
        Text("Rules and the AI text model together. Phishing should warn or block; normal messages should be allowed.", style = PgType.Caption)
        m.forEach { r ->
            DemoRow(
                title = "${r.demo.channel.uppercase()} · ${r.demo.language} · ${r.demo.text}",
                result = "${r.verdict.tier.name} · ${(r.verdict.score * 100).toInt()}% · ${SpeedText.ms(r.micros)}",
                color = tierColor(r.verdict.tier),
                reason = r.verdict.reasons.take(2).joinToString(" · "),
                passed = r.passed,
                expected = if (r.demo.label == "phishing") "a warning (${r.demo.scamType.replace('_', ' ')})" else "allowed",
            )
        }
    }
}

private fun stageName(stage: String) = when (stage) {
    "blocklist" -> "Block list"
    "contacts" -> "Saved contact"
    "cache" -> "Local spam list"
    "ai_score" -> "AI number model"
    "background" -> "Not in list, allowed, looked up later"
    else -> stage
}

@Composable
private fun DemoRow(title: String, result: String, color: androidx.compose.ui.graphics.Color, reason: String, passed: Boolean, expected: String) {
    Column(Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Text(title, style = PgType.Body.copy(color = PgColors.TextPrimary), maxLines = 2)
        Text(result, style = PgType.Subtitle.copy(color = color))
        if (reason.isNotBlank()) Text(reason, style = PgType.Caption)
        Text(
            if (passed) "✓ As expected" else "✗ Expected $expected",
            style = PgType.Caption.copy(color = if (passed) PgColors.Green else PgColors.Warn),
        )
    }
}
