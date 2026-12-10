package com.phishguard.ui.components.verdict

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.phishguard.ui.theme.PgType

/** Bullet list of the reasons behind a verdict. */
@Composable
fun ReasonList(reasons: List<String>, dotColor: Color, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        reasons.forEach { reason ->
            Row {
                Box(Modifier.padding(top = 7.dp).size(6.dp).clip(CircleShape).background(dotColor))
                Spacer(Modifier.width(10.dp))
                Text(reason, style = PgType.Body)
            }
        }
    }
}
