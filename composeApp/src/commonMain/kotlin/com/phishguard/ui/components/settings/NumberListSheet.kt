package com.phishguard.ui.components.settings

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import com.phishguard.core.phoneKey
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

/** Bottom sheet listing blocked or trusted numbers, each with a Remove button, plus an "Add a number" field. */
@Composable
fun NumberListSheet(
    title: String,
    numbers: Set<String>,
    emptyText: String,
    onRemove: (String) -> Unit,
    onDismiss: () -> Unit,
    /** Null hides the add field. Gets the number as typed; the list stores it normalised. */
    onAdd: ((String) -> Unit)? = null,
    addLabel: String = "Add",
) {
    InfoSheet(title, onDismiss) {
        if (onAdd != null) {
            var text by remember { mutableStateOf("") }
            var error by remember { mutableStateOf<String?>(null) }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it; error = null },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    placeholder = { Text("Phone number, e.g. +91 98765 43210", style = PgType.Body.copy(color = PgColors.TextMuted)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    textStyle = PgType.Body.copy(color = PgColors.TextPrimary),
                    isError = error != null,
                )
                TextButton(onClick = {
                    val key = phoneKey(text)
                    if (key.length < 6) {
                        error = "Enter a full phone number (at least 6 digits)."
                    } else {
                        onAdd(text.trim()); text = ""
                    }
                }) { Text(addLabel, color = PgColors.Green) }
            }
            error?.let { Text(it, style = PgType.Caption.copy(color = PgColors.Danger)) }
        }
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
