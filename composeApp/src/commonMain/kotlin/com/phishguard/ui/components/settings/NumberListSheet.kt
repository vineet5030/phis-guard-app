package com.phishguard.ui.components.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.phishguard.ui.components.common.InfoSheet
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/** Bottom sheet listing blocked or trusted numbers, each with a Remove button. */
@Composable
fun NumberListSheet(
    title: String,
    numbers: Set<String>,
    emptyText: String,
    onRemove: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    InfoSheet(title, onDismiss) {
        if (numbers.isEmpty()) {
            Text(emptyText, style = PgType.Body)
        }
        numbers.sorted().forEachIndexed { i, n ->
            if (i > 0) HorizontalDivider(color = PgColors.Divider)
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(n, style = PgType.Subtitle, modifier = Modifier.weight(1f))
                TextButton(onClick = { onRemove(n) }) { Text("Remove", color = PgColors.Danger) }
            }
        }
    }
}
