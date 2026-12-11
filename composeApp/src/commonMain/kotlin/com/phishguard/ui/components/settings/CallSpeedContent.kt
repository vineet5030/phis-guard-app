package com.phishguard.ui.components.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.phishguard.features.blocklist.Blocklist
import com.phishguard.features.calls.CallStats
import com.phishguard.features.numbers.NumberLists
import com.phishguard.features.numbers.SpeedBenchmark
import com.phishguard.features.numbers.SpeedResult
import com.phishguard.features.numbers.SpeedText
import com.phishguard.features.numbers.withCommas
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The 10 ms target from the competition brief: every call decision must be faster. */
private const val TARGET_MICROS = 10_000L

/**
 * Call check speed: how many calls were checked, how many were blocked, and how long
 * each decision took on this phone; the local spam list; a speed test; and a button
 * that fills the list with 100,000 made-up numbers to measure a full-size list.
 */
@Composable
fun CallSpeedContent(notify: (String) -> Unit) {
    val stats by CallStats.state.collectAsState()
    val info by NumberLists.info.collectAsState()
    val scope = rememberCoroutineScope()
    var result by remember { mutableStateOf<SpeedResult?>(null) }
    var running by remember { mutableStateOf(false) }

    Text(
        "Every incoming call is checked on this phone, with no internet, before it rings. Target: under 10 ms per call.",
        style = PgType.Body,
    )

    Text("Calls checked", style = PgType.Subtitle, modifier = Modifier.padding(top = 14.dp))
    if (stats.checked == 0) {
        Text("No calls checked yet. Totals start with the first call after this update.", style = PgType.Caption)
    } else {
        StatRow("Calls checked", stats.checked.withCommas())
        StatRow("Spam blocked", "${stats.rejected.withCommas()} rejected · ${stats.warned.withCommas()} rang with a warning")
        StatRow("Average decision time", SpeedText.ms(stats.averageMicros))
        StatRow("Slowest decision", SpeedText.ms(stats.worstMicros))
        StatRow("Last call", SpeedText.ms(stats.lastMicros))
        val ok = stats.averageMicros < TARGET_MICROS
        Text(
            if (ok) "✓ Average is under the 10 ms target" else "Average is above the 10 ms target",
            style = PgType.Subtitle.copy(color = if (ok) PgColors.Green else PgColors.Warn),
            modifier = Modifier.padding(top = 6.dp),
        )
    }

    HorizontalDivider(color = PgColors.Divider, modifier = Modifier.padding(top = 14.dp))
    Text("Local spam list", style = PgType.Subtitle, modifier = Modifier.padding(top = 10.dp))
    if (!info.loaded) {
        Text("Loading…", style = PgType.Caption)
    } else {
        StatRow("Numbers in memory", info.inMemory.withCommas())
        StatRow(
            "Where they came from",
            "Reported by you ${info.reported.withCommas()} · community ${info.community.withCommas()} · saved scores ${info.cached.withCommas()} · test ${info.test.withCommas()}",
        )
        StatRow("Loaded at start-up in", "${info.loadMillis} ms")
        StatRow("Unknown callers to look up online later", info.pending.withCommas())
        Text("Saved in: ${info.location}. Calls are checked against the copy in memory, never the database.", style = PgType.Caption)
    }

    HorizontalDivider(color = PgColors.Divider, modifier = Modifier.padding(top = 14.dp))
    Text("Speed test", style = PgType.Subtitle, modifier = Modifier.padding(top = 10.dp))
    Text(
        "Runs 10,000 lookups and 1,000 full call checks against a 100,000-number list. Nothing is saved or logged.",
        style = PgType.Body,
    )
    Button(
        onClick = {
            running = true
            scope.launch {
                result = withContext(Dispatchers.Default) {
                    SpeedBenchmark.run(isBlocked = Blocklist::isBlockedNumber, isTrusted = Blocklist::isTrustedNumber)
                }
                running = false
            }
        },
        enabled = !running,
        modifier = Modifier.padding(vertical = 10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = PgColors.Green, contentColor = PgColors.OnAccent),
    ) { Text(if (running) "Running…" else if (result == null) "Run speed test" else "Run again") }
    result?.let { r ->
        val ok = r.checkAvgMicros < TARGET_MICROS
        Text(
            if (ok) "✓ Average call check ${SpeedText.ms(r.checkAvgMicros)}, under 10 ms" else "Average call check ${SpeedText.ms(r.checkAvgMicros)}, above 10 ms",
            style = PgType.Subtitle.copy(color = if (ok) PgColors.Green else PgColors.Warn),
        )
        r.lines().forEach { Text(it, style = PgType.Caption) }
    }

    HorizontalDivider(color = PgColors.Divider, modifier = Modifier.padding(top = 14.dp))
    Text("Full-size list on this phone", style = PgType.Subtitle, modifier = Modifier.padding(top = 10.dp))
    Text(
        "Adds 100,000 made-up spam numbers (they start with 1, which no Indian phone number does) so real calls are " +
            "checked against a full-size list. Remove them when you're done.",
        style = PgType.Body,
    )
    info.busy?.let { Text(it, style = PgType.Caption.copy(color = PgColors.Cyan)) }
    val canAdd = info.loaded && info.busy == null && info.test == 0
    val canRemove = info.loaded && info.busy == null && info.test > 0
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
            onClick = { scope.launch { val n = NumberLists.addTestNumbers(); notify("${n.withCommas()} test numbers added") } },
            enabled = canAdd,
            modifier = Modifier.weight(1f),
        ) { Text("Add test list", color = if (canAdd) PgColors.Cyan else PgColors.TextMuted, maxLines = 1) }
        OutlinedButton(
            onClick = { scope.launch { val n = NumberLists.removeTestNumbers(); notify("${n.withCommas()} test numbers removed") } },
            enabled = canRemove,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = PgColors.Danger),
        ) { Text("Remove test list", color = if (canRemove) PgColors.Danger else PgColors.TextMuted, maxLines = 1) }
    }
}

@Composable
private fun StatRow(what: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        Text(what, style = PgType.Body.copy(color = PgColors.TextPrimary))
        Text(value, style = PgType.Caption)
    }
}
