package com.phishguard.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/** Friendly message when a list is empty. */
@Composable
fun EmptyState(message: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ShieldBadge(PgColors.Safe.copy(alpha = 0.6f), ok = true, size = 56.dp)
        Spacer(Modifier.height(12.dp))
        Text(message, style = PgType.Body, textAlign = TextAlign.Center)
    }
}
