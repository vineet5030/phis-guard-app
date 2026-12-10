package com.phishguard.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/** A number with a label under it, e.g. "12 / Blocked". */
@Composable
fun StatTile(value: String, label: String, modifier: Modifier = Modifier, accent: Color = PgColors.TextPrimary) {
    PgCard(modifier) {
        Text(value, style = PgType.Number.copy(color = accent))
        Spacer(Modifier.height(2.dp))
        Text(label, style = PgType.Label)
    }
}
