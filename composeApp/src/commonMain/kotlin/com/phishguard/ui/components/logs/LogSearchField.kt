package com.phishguard.ui.components.logs

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/** "Search numbers, messages, URLs…" box. */
@Composable
fun LogSearchField(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        leadingIcon = { Icon(Icons.Outlined.Search, null, tint = PgColors.TextSecondary) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) { Icon(Icons.Outlined.Close, "Clear", tint = PgColors.TextSecondary) }
            }
        },
        placeholder = { Text(Strings.SearchHint, style = PgType.Body.copy(color = PgColors.TextMuted)) },
        textStyle = PgType.Body.copy(color = PgColors.TextPrimary),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = PgColors.Green,
            unfocusedBorderColor = PgColors.Outline,
            focusedContainerColor = PgColors.Surface.copy(alpha = 0.7f),
            unfocusedContainerColor = PgColors.Surface.copy(alpha = 0.7f),
            cursorColor = PgColors.Green,
        ),
    )
}
