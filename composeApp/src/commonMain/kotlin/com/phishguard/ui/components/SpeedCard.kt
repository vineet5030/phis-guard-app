package com.phishguard.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/** Shows how fast decisions were (the 5 ms goal). */
@Composable
fun SpeedCard(fastestMicros: Long, slowestMicros: Long, modifier: Modifier = Modifier) {
    PgCard(modifier) {
        Text(Strings.SpeedTitle, style = PgType.Subtitle)
        Spacer(Modifier.height(8.dp))
        Row {
            Column(Modifier.weight(1f)) {
                Text(formatMicros(fastestMicros), style = PgType.Number.copy(color = PgColors.Safe))
                Text("fastest", style = PgType.Label)
            }
            Column(Modifier.weight(1f)) {
                Text(formatMicros(slowestMicros), style = PgType.Number.copy(color = PgColors.Safe))
                Text("slowest", style = PgType.Label)
            }
            Column(Modifier.weight(1f)) {
                Text("5 ms", style = PgType.Number.copy(color = PgColors.TextMuted))
                Text("goal", style = PgType.Label)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(Strings.SpeedSub, style = PgType.Caption)
    }
}

/** 420 -> "0.42 ms", 3 -> "0.003 ms". */
fun formatMicros(micros: Long): String {
    val ms = micros / 1000.0
    val text = when {
        ms >= 10 -> ms.toInt().toString()
        ms >= 1 -> ((ms * 10).toInt() / 10.0).toString()
        ms >= 0.01 -> ((ms * 100).toInt() / 100.0).toString()
        else -> ((ms * 1000).toInt() / 1000.0).toString()
    }
    return "$text ms"
}
