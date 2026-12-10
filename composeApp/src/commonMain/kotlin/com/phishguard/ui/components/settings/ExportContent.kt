package com.phishguard.ui.components.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.phishguard.data.storage.LocalData
import com.phishguard.ui.components.common.InfoParagraph
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/**
 * Export only happens after the user ticks the consent box. The copy goes to the
 * clipboard; PhishGuard never sends it anywhere itself.
 */
@Suppress("DEPRECATION") // LocalClipboardManager: simple and works on Android + desktop
@Composable
fun ExportContent(entryCount: Int, onDone: (String) -> Unit) {
    var agreed by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    InfoParagraph(
        "What the export contains",
        "Your settings, blocked and trusted numbers, Wrong-verdict answers and all $entryCount activity log entries, " +
            "including full message text, email subjects and phone numbers.",
    )
    InfoParagraph(
        "Where it goes",
        "It is copied to the clipboard as plain text. Paste it only where you choose (for example a note to yourself). " +
            "PhishGuard doesn't upload or send it.",
    )
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = agreed,
            onCheckedChange = { agreed = it },
            colors = CheckboxDefaults.colors(checkedColor = PgColors.Green),
        )
        Text("I understand this copies private messages and phone numbers.", style = PgType.Body, modifier = Modifier.weight(1f))
    }
    Button(
        onClick = {
            clipboard.setText(AnnotatedString(LocalData.exportText()))
            onDone("Exported $entryCount entries to the clipboard")
        },
        enabled = agreed,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        colors = ButtonDefaults.buttonColors(containerColor = PgColors.Green, disabledContainerColor = PgColors.Outline),
    ) { Text("Copy export to clipboard", color = if (agreed) PgColors.OnAccent else PgColors.TextSecondary) }
}
