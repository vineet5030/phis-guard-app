package com.phishguard.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.filled.History
import androidx.compose.ui.graphics.vector.ImageVector
import com.phishguard.ui.strings.Strings

/** The four main screens in the bottom bar. Reorder or remove a tab here. */
enum class Tab(val label: String, val icon: ImageVector, val selectedIcon: ImageVector) {
    HOME(Strings.TabHome, Icons.Outlined.Home, Icons.Filled.Home),
    LOGS(Strings.TabLogs, Icons.Outlined.History, Icons.Filled.History),
    SHIELD(Strings.TabShield, Icons.Outlined.Shield, Icons.Filled.Shield),
    SETTINGS(Strings.TabSettings, Icons.Outlined.Settings, Icons.Filled.Settings),
}
