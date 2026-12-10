package com.phishguard.ui.components.common

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/** Upper-case section label, e.g. "CORE PROTECTION UNITS (4 UNITS)". */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, suffix: String? = null) {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = PgColors.TextPrimary)) { append(title) }
            if (suffix != null) withStyle(SpanStyle(color = PgColors.TextMuted)) { append(" $suffix") }
        },
        style = PgType.Section,
        modifier = modifier.padding(top = 8.dp, bottom = 2.dp, start = 4.dp),
    )
}
