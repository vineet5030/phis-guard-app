package com.phishguard.ui.components.topbar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/** Yellow strip under the top bar in the Windows preview: nothing here is live protection. */
@Composable
fun PreviewBanner(modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().background(PgColors.Warn.copy(alpha = 0.14f)).padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Science, null, tint = PgColors.Warn, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(Strings.PreviewBanner, style = PgType.Label.copy(color = PgColors.Warn))
    }
}
