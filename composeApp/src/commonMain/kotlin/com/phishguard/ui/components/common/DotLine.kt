package com.phishguard.ui.components.common

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/**
 * One line of "Label: value • Label: value" stats.
 * Values are drawn in [valueColor] so the numbers stand out.
 */
@Composable
fun DotLine(
    items: List<Pair<String, String>>,
    modifier: Modifier = Modifier,
    valueColor: Color = PgColors.TextPrimary,
    center: Boolean = false,
) {
    Text(
        buildAnnotatedString {
            items.forEachIndexed { i, (rawLabel, rawValue) ->
                // keep each "Label: value" together; lines only break between items
                val label = rawLabel.replace(' ', '\u00A0')
                val value = rawValue.replace(' ', '\u00A0')
                if (i > 0) withStyle(SpanStyle(color = PgColors.TextMuted)) { append("  •  ") }
                withStyle(SpanStyle(color = PgColors.TextSecondary)) { append(if (value.isEmpty()) label else "$label:\u00A0") }
                withStyle(SpanStyle(color = valueColor, fontWeight = FontWeight.SemiBold)) { append(value) }
            }
        },
        style = PgType.Body,
        textAlign = if (center) TextAlign.Center else TextAlign.Start,
        modifier = modifier,
    )
}
