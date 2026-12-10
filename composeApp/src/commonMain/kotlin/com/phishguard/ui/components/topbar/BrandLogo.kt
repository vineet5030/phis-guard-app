package com.phishguard.ui.components.topbar

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GppGood
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.phishguard.ui.theme.PgColors

/** The shield-with-tick logo shown next to the app name. */
@Composable
fun BrandLogo(modifier: Modifier = Modifier, size: Dp = 34.dp) {
    Icon(Icons.Outlined.GppGood, contentDescription = null, tint = PgColors.Teal, modifier = modifier.size(size))
}
