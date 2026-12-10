package com.phishguard.ui.components.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.phishguard.core.PermissionStatus
import com.phishguard.core.dateTimeLabel
import com.phishguard.data.storage.LocalData
import com.phishguard.features.settings.LogRetention
import com.phishguard.ui.components.common.InfoParagraph
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/**
 * Privacy & Data sheet: exactly what is saved and for how long, the activity-log
 * retention choice, permissions, export (with consent) and delete-everything.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrivacyContent(
    perms: PermissionStatus,
    preview: Boolean,
    retention: LogRetention,
    onRetention: (LogRetention) -> Unit,
    onExport: () -> Unit,
    onDeleteAll: () -> Unit,
) {
    val lastSaved by LocalData.lastSaved.collectAsState()

    Text("What is kept after you close the app", style = PgType.Subtitle, modifier = Modifier.padding(top = 4.dp))
    SavedRow("Settings (switches, retention)", "Kept until you change them")
    SavedRow("Blocked & trusted numbers", "Kept until you remove them")
    SavedRow("Wrong-verdict answers", "Kept until you undo them or delete all data")
    SavedRow("Local spam list, call speed totals and unknown callers to look up later", "Kept until you delete all data (never uploaded yet)")
    SavedRow("Activity log (incl. message text)", if (retention == LogRetention.SESSION) "Not kept: cleared when the app closes" else "Kept for: ${retention.label}")
    SavedRow("Call audio", "Never heard, recorded or stored")
    Text(
        if (LocalData.isPersistent) "Saved privately on this device." else "Saving is off in this view (memory only).",
        style = PgType.Caption, modifier = Modifier.padding(top = 6.dp),
    )
    // The full path can contain the user's name, so it's hidden unless asked for (keeps screenshots clean).
    var showPath by remember { mutableStateOf(false) }
    if (LocalData.isPersistent) {
        TextButton(onClick = { showPath = !showPath }, contentPadding = PaddingValues(horizontal = 0.dp)) {
            Text(if (showPath) "Hide advanced storage details" else "Advanced storage details", color = PgColors.Cyan)
        }
        if (showPath) Text("Location: ${LocalData.location}", style = PgType.Caption)
    }
    Text(
        "Last saved: ${lastSaved?.let { dateTimeLabel(it) } ?: "nothing saved yet"}",
        style = PgType.Caption,
    )
    Text(
        "Nothing is uploaded: PhishGuard has no account and no server. Android cloud backup is turned off for this app, so uninstalling removes everything.",
        style = PgType.Caption, modifier = Modifier.padding(top = 4.dp),
    )

    Text("Keep the activity log for", style = PgType.Subtitle, modifier = Modifier.padding(top = 16.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LogRetention.entries.forEach { r ->
            FilterChip(
                selected = r == retention,
                onClick = { onRetention(r) },
                label = { Text(if (r == LogRetention.SESSION) "Don't save" else r.label) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = PgColors.Green.copy(alpha = 0.18f),
                    selectedLabelColor = PgColors.Green,
                    labelColor = PgColors.TextSecondary,
                ),
            )
        }
    }
    Text("Older entries are removed automatically. Shorter keeps less private text on the phone.", style = PgType.Caption)

    fun g(b: Boolean) = if (preview) "n/a (preview)" else if (b) "granted" else "not granted"
    InfoParagraph(
        "Permissions",
        "Call screening role: ${g(perms.callScreening)}\nRead SMS: ${g(perms.sms)}\nNotification access: ${g(perms.notifications)}\nYou can withdraw any of these in Android Settings → Apps → PhishGuard.",
    )

    Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(onClick = onExport, modifier = Modifier.weight(1f)) { Text("Export my data…", color = PgColors.Cyan) }
        OutlinedButton(
            onClick = onDeleteAll,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = PgColors.Danger),
        ) { Text("Delete all data…", color = PgColors.Danger) }
    }
}

@Composable
private fun SavedRow(what: String, howLong: String) {
    Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        Text(what, style = PgType.Body.copy(color = PgColors.TextPrimary))
        Text(howLong, style = PgType.Caption)
    }
}
