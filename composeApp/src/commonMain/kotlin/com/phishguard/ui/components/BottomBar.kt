package com.phishguard.ui.components

import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.phishguard.ui.navigation.Tab
import com.phishguard.ui.theme.PgColors

/** The tab bar at the bottom of the screen. */
@Composable
fun BottomBar(current: Tab, onSelect: (Tab) -> Unit) {
    NavigationBar(containerColor = PgColors.Surface) {
        Tab.entries.forEach { tab ->
            val selected = tab == current
            NavigationBarItem(
                selected = selected,
                onClick = { onSelect(tab) },
                icon = { PgIconView(tab.icon, if (selected) PgColors.Accent else PgColors.TextSecondary) },
                label = { Text(tab.label) },
                colors = NavigationBarItemDefaults.colors(
                    selectedTextColor = PgColors.Accent,
                    unselectedTextColor = PgColors.TextSecondary,
                    indicatorColor = PgColors.Accent.copy(alpha = 0.14f),
                ),
            )
        }
    }
}
