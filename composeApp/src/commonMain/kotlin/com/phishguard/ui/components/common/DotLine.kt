package com.phishguard.ui.components.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.ui.unit.dp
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
 * A row of "Label: value" stats that wraps cleanly on narrow screens.
 * Values are drawn in [valueColor] so the numbers stand out.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DotLine(
    items: List<Pair<String, String>>,
    modifier: Modifier = Modifier,
    valueColor: Color = PgColors.TextPrimary,
    center: Boolean = false,
) {
    // Each "Label: value" is its own piece and wraps as a whole, separated by space instead of "•",
    // so a wrapped line never ends or starts with a stray bullet.
    FlowRow(
        modifier = modifier,
        horizontalArrangement = if (center) Arrangement.Center else Arrangement.Start,
    ) {
        items.forEachIndexed { i, (rawLabel, rawValue) ->
            val label = rawLabel.replace(' ', '\u00A0')
            val value = rawValue.replace(' ', '\u00A0')
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = PgColors.TextSecondary)) { append(if (value.isEmpty()) label else "$label:\u00A0") }
                    withStyle(SpanStyle(color = valueColor, fontWeight = FontWeight.SemiBold)) { append(value) }
                    if (i < items.lastIndex) append("\u00A0\u00A0")
                },
                style = PgType.Body,
                textAlign = if (center) TextAlign.Center else TextAlign.Start,
                modifier = Modifier.padding(end = 6.dp),
            )
        }
    }
}
