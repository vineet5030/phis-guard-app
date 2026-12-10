package com.phishguard.ui.components.bottombar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.phishguard.ui.navigation.Tab
import com.phishguard.ui.theme.PgColors

/**
 * Material 3 navigation bar, shaped as a floating rounded dock.
 * It stays above Android's gesture bar / 3-button bar.
 */
@Composable
fun PgBottomBar(current: Tab, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier
            .fillMaxWidth()
            // fade the content out under the dock so nothing shows through around it
            .background(Brush.verticalGradient(listOf(Color.Transparent, PgColors.BackgroundBottom, PgColors.BackgroundBottom)))
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(top = 12.dp)
            .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
    ) {
        NavigationBar(
            modifier = Modifier.clip(shape).border(1.dp, PgColors.Outline, shape),
            containerColor = PgColors.Surface,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets(0, 0, 0, 0),
        ) {
            Tab.entries.forEach { tab ->
                val selected = tab == current
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelect(tab) },
                    icon = { Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = tab.label) },
                    label = { Text(tab.label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = PgColors.Green,
                        selectedTextColor = PgColors.Green,
                        unselectedIconColor = PgColors.TextSecondary,
                        unselectedTextColor = PgColors.TextSecondary,
                        indicatorColor = PgColors.Green.copy(alpha = 0.16f),
                    ),
                )
            }
        }
    }
}
