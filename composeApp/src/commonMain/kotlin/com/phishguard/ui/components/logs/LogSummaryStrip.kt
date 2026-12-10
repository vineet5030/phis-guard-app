package com.phishguard.ui.components.logs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.phishguard.ui.components.common.DotLine
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.PgColors

/** "12 Threats Blocked • 3 Warned • Engine Live" strip under the chips. */
@Composable
fun LogSummaryStrip(blocked: Int, warned: Int, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(12.dp)
    DotLine(
        listOf("$blocked ${Strings.ThreatsThisSession}" to "", "$warned ${Strings.Warned}" to "", Strings.EngineLive to ""),
        center = true,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(PgColors.Surface.copy(alpha = 0.6f))
            .border(1.dp, PgColors.Outline, shape)
            .padding(vertical = 10.dp, horizontal = 8.dp),
    )
}
