package com.phishguard.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/** A phone permission PhishGuard needs, with an "Allow" button or an "Allowed" tick. */
@Composable
fun PermissionCard(
    title: String,
    description: String,
    granted: Boolean,
    onAllow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PgCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = PgType.Subtitle)
                Text(description, style = PgType.Body)
            }
            Spacer(Modifier.width(12.dp))
            if (granted) {
                Text("✓ ${Strings.Allowed}", style = PgType.Label.copy(color = PgColors.Safe))
            } else {
                PgButton(Strings.Allow, onAllow)
            }
        }
    }
}
