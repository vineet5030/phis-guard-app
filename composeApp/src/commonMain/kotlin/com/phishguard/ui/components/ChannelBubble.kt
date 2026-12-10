package com.phishguard.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.phishguard.core.Channel
import com.phishguard.ui.theme.Dimens

/** Round icon showing where an item came from (call, SMS, email, link), tinted by risk. */
@Composable
fun ChannelBubble(channel: Channel, tint: Color, modifier: Modifier = Modifier) {
    Box(
        modifier.size(Dimens.IconCircle).clip(CircleShape).background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        PgIconView(channel.icon(), tint)
    }
}
