package com.phishguard.ui.components.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.phishguard.core.PermissionStatus
import com.phishguard.ui.components.common.InfoParagraph
import com.phishguard.ui.theme.PgColors

/** Privacy & Data sheet: what stays on the phone, what's granted, and a delete-everything button. */
@Composable
fun PrivacyContent(perms: PermissionStatus, preview: Boolean, onDeleteAll: () -> Unit) {
    InfoParagraph("Stays on this phone", "Activity log, blocked and trusted numbers, your Wrong-verdict answers and settings. Nothing is uploaded; PhishGuard has no account and no server.")
    InfoParagraph("Never stored", "Call audio is never heard or recorded. Message text is only kept in the activity log so you can review it.")
    fun g(b: Boolean) = if (preview) "n/a (preview)" else if (b) "granted" else "not granted"
    InfoParagraph(
        "Permissions",
        "Call screening role: ${g(perms.callScreening)}\nRead SMS: ${g(perms.sms)}\nNotification access: ${g(perms.notifications)}\nYou can withdraw any of these in Android Settings → Apps → PhishGuard.",
    )
    InfoParagraph("Note for v0.2", "Data is kept in memory while the app runs; saving to storage (and export) comes in the next phase.")
    OutlinedButton(
        onClick = onDeleteAll,
        modifier = Modifier.padding(top = 14.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = PgColors.Danger),
    ) { Text("Delete all local data…", color = PgColors.Danger) }
}
