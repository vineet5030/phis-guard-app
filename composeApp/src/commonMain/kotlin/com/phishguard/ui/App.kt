package com.phishguard.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.phishguard.core.PermissionStatus
import com.phishguard.core.PlatformActions
import com.phishguard.features.blocklist.Blocklist
import com.phishguard.features.settings.ProtectionSettings
import com.phishguard.features.threatlog.ThreatEvent
import com.phishguard.features.threatlog.ThreatLog
import com.phishguard.ui.components.BottomBar
import com.phishguard.ui.components.EventDetailDialog
import com.phishguard.ui.navigation.Tab
import com.phishguard.ui.screens.ActivityScreen
import com.phishguard.ui.screens.CheckScreen
import com.phishguard.ui.screens.HomeScreen
import com.phishguard.ui.screens.SettingsScreen
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PhishGuardTheme

/**
 * The whole app UI. Android (MainActivity) and Windows (main.kt) both just call this.
 * @param permissions current permission state; the platform refreshes it when the app returns to front.
 */
@Composable
fun PhishGuardApp(platform: PlatformActions, permissions: PermissionStatus) {
    PhishGuardTheme {
        val events by ThreatLog.events.collectAsState()
        val settings by ProtectionSettings.state.collectAsState()
        var tab by remember { mutableStateOf(Tab.HOME) }
        var openEvent by remember { mutableStateOf<ThreatEvent?>(null) }

        val fullyProtected = permissions.callScreening && permissions.sms &&
            settings.callProtection && settings.smsProtection

        Scaffold(
            containerColor = PgColors.Background,
            bottomBar = { BottomBar(tab) { tab = it } },
        ) { padding ->
            val m = Modifier.padding(padding)
            when (tab) {
                Tab.HOME -> HomeScreen(events, fullyProtected, { openEvent = it }, m)
                Tab.ACTIVITY -> ActivityScreen(events, { openEvent = it }, m)
                Tab.CHECK -> CheckScreen(platform, m)
                Tab.SETTINGS -> SettingsScreen(settings, permissions, platform, m)
            }
        }

        openEvent?.let { event ->
            EventDetailDialog(
                event = event,
                onDismiss = { openEvent = null },
                onBlock = {
                    Blocklist.blockNumber(event.source)
                    openEvent = null
                },
                onNotSpam = {
                    Blocklist.trustNumber(event.source)
                    openEvent = null
                },
            )
        }
    }
}
