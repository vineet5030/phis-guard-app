package com.phishguard.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.phishguard.ui.theme.PgType

/** Big title at the top of each screen, with an optional line under it. */
@Composable
fun ScreenHeader(title: String, subtitle: String? = null, modifier: Modifier = Modifier) {
    Column(modifier.padding(top = 8.dp, bottom = 8.dp)) {
        Text(title, style = PgType.Display)
        if (subtitle != null) Text(subtitle, style = PgType.Body)
    }
}
