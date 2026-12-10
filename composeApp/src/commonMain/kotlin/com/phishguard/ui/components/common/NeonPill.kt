package com.phishguard.ui.components.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.phishguard.ui.theme.Dimens
import com.phishguard.ui.theme.PgType

/** Small outlined, glowing label: "UNIT 01", "BLOCKED · AI SCREENED", "21 Scams Blocked". */
@Composable
fun NeonPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    compact: Boolean = false,
) {
    val shape = RoundedCornerShape(Dimens.PillRadius)
    Text(
        text = text,
        style = PgType.Badge.copy(color = if (filled) Color(0xFF06121A) else color),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .clip(shape)
            .background(if (filled) color else color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.7f), shape)
            .padding(horizontal = if (compact) 7.dp else 10.dp, vertical = if (compact) 3.dp else 4.dp),
    )
}
