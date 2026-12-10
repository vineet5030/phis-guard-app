package com.phishguard.ui.components.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.phishguard.ui.components.common.NeonSwitch
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/** What sits on the right of a settings row. */
sealed interface RowEnd {
    data class Switch(val checked: Boolean, val onChange: (Boolean) -> Unit, val color: Color = PgColors.Green) : RowEnd
    data class Value(val text: String) : RowEnd
    data class Permission(val granted: Boolean, val onAllow: () -> Unit, val unavailable: Boolean = false) : RowEnd
    data object Chevron : RowEnd
}

/** Icon, title, one-line description and a switch / value / chevron on the right. */
@Composable
fun SettingsRow(
    icon: ImageVector,
    title: String,
    description: String,
    end: RowEnd,
    modifier: Modifier = Modifier,
    titleColor: Color = PgColors.TextPrimary,
    onClick: (() -> Unit)? = null,
) {
    val click: (() -> Unit)? = onClick ?: (end as? RowEnd.Switch)?.let { s -> { s.onChange(!s.checked) } }
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .then(if (click != null) Modifier.clickable(onClick = click) else Modifier)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = PgColors.TextSecondary, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = PgType.Subtitle.copy(color = titleColor))
            Text(description, style = PgType.Body)
        }
        Spacer(Modifier.width(8.dp))
        when (end) {
            is RowEnd.Switch -> NeonSwitch(end.checked, end.onChange, end.color)
            is RowEnd.Value -> {
                Text(end.text, style = PgType.Label)
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = PgColors.TextMuted)
            }
            is RowEnd.Permission -> if (end.unavailable) {
                Text(Strings.PhoneOnly, style = PgType.Label.copy(color = PgColors.Warn))
            } else if (end.granted) {
                Icon(Icons.Outlined.CheckCircle, Strings.Allowed, tint = PgColors.Green)
            } else {
                FilledTonalButton(
                    onClick = end.onAllow,
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = PgColors.Green, contentColor = PgColors.OnAccent),
                ) { Text(Strings.Allow) }
            }
            RowEnd.Chevron -> Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = PgColors.TextMuted)
        }
    }
}
