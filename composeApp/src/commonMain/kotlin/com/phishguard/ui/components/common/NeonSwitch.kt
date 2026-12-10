package com.phishguard.ui.components.common

import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.phishguard.ui.theme.PgColors

/** Material 3 switch coloured to match each unit. */
@Composable
fun NeonSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    color: Color = PgColors.Green,
    modifier: Modifier = Modifier,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = color,
            checkedBorderColor = color,
            uncheckedThumbColor = PgColors.TextSecondary,
            uncheckedTrackColor = PgColors.SurfaceHigh,
            uncheckedBorderColor = PgColors.Outline,
        ),
    )
}
