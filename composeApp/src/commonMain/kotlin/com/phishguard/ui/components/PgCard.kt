package com.phishguard.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.phishguard.ui.theme.Dimens
import com.phishguard.ui.theme.PgColors

/** The rounded panel used everywhere. Restyle every card in the app from here. */
@Composable
fun PgCard(
    modifier: Modifier = Modifier,
    color: Color = PgColors.Surface,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(Dimens.CardRadius)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(color)
            .border(androidx.compose.ui.unit.Dp.Hairline, PgColors.Outline, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(Dimens.CardPadding),
        content = content,
    )
}
