package com.phishguard.ui.components.settings

import com.phishguard.core.RiskTier
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.phishguard.core.Verdict
import com.phishguard.features.scoring.PhishGuardEngine
import com.phishguard.ui.components.common.NeonPill
import com.phishguard.ui.model.RiskWording
import com.phishguard.ui.model.TestCases
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType
import com.phishguard.ui.theme.verdictColor
import kotlin.math.roundToInt

/** Test Center: runs safe and scam samples through the real engine (nothing is logged). */
@Composable
fun TestCenterContent() {
    var results by remember { mutableStateOf<List<Verdict>?>(null) }
    Text("Runs ${TestCases.all.size} samples through the same engine that checks your calls and messages. Results are not added to your log.", style = PgType.Body)
    Button(
        onClick = { results = TestCases.all.map { PhishGuardEngine.checkAnything(it.input) } },
        modifier = Modifier.padding(vertical = 10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = PgColors.Green, contentColor = PgColors.OnAccent),
    ) { Text(if (results == null) "Run all tests" else "Run again") }
    results?.let { r ->
        val passed = TestCases.all.indices.count { r[it].tier in TestCases.all[it].expected }
        Text("$passed of ${r.size} as expected", style = PgType.Subtitle.copy(color = if (passed == r.size) PgColors.Green else PgColors.Warn))
    }
    TestCases.all.forEachIndexed { i, case ->
        HorizontalDivider(color = PgColors.Divider, modifier = Modifier.padding(top = 6.dp))
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(case.title, style = PgType.Subtitle)
                Text(case.why, style = PgType.Caption)
                Text(
                    "Expected: " + if (RiskTier.ALLOW in case.expected) "Safe" else "Suspicious or Blocked",
                    style = PgType.Caption.copy(color = PgColors.TextSecondary),
                )
            }
            results?.get(i)?.let { v ->
                val ok = v.tier in case.expected
                NeonPill("${if (ok) "✓" else "✗"} ${RiskWording.title(v)} ${(v.score * 100).roundToInt()}%", if (ok) verdictColor(v) else PgColors.Danger)
            }
        }
    }
}
