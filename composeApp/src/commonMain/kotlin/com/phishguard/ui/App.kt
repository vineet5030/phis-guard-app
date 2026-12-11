package com.phishguard.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.CompositionLocalProvider
import com.phishguard.ui.model.LocalPreviewMode
import com.phishguard.ui.model.Notify
import com.phishguard.ui.strings.Strings
import androidx.compose.runtime.rememberCoroutineScope
import com.phishguard.features.numbers.NumberLists
import kotlinx.coroutines.launch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.phishguard.core.PermissionStatus
import com.phishguard.core.PlatformActions
import com.phishguard.features.blocklist.Blocklist
import com.phishguard.features.settings.ProtectionSettings
import com.phishguard.features.threatlog.ThreatEvent
import com.phishguard.features.threatlog.ThreatLog
import com.phishguard.ui.components.bottombar.PgBottomBar
import com.phishguard.ui.components.common.ScreenBackground
import com.phishguard.ui.components.verdict.EventDetailSheet
import com.phishguard.ui.model.LogFilter
import com.phishguard.ui.navigation.SystemBack
import com.phishguard.ui.navigation.Tab
import com.phishguard.ui.screens.home.HomeScreen
import com.phishguard.ui.screens.logs.LogsScreen
import com.phishguard.ui.screens.settings.SettingsScreen
import com.phishguard.ui.screens.shield.ShieldScreen
import com.phishguard.ui.theme.PhishGuardTheme
import com.phishguard.ui.components.splash.IntroSplash

/**
 * The whole app UI. Android (MainActivity) and Windows (main.kt) both just call this.
 * @param permissions current permission state; the platform refreshes it when the app returns to front.
 * @param startTab which tab to open first (used by the screenshot test).
 * @param animate false freezes the radar so screenshots are stable.
 */
@Composable
fun PhishGuardApp(
    platform: PlatformActions,
    permissions: PermissionStatus,
    startTab: Tab = Tab.HOME,
    animate: Boolean = true,
    /** Show the animated brand intro first (phone and Windows app; off in screenshot tests). */
    intro: Boolean = false,
) {
    var showIntro by rememberSaveable { mutableStateOf(intro) }
    val settings by ProtectionSettings.state.collectAsState()
    PhishGuardTheme(largeText = settings.largeText) {
        val events by ThreatLog.events.collectAsState()
        val blocked by Blocklist.blockedNumbers.collectAsState()
        val trusted by Blocklist.trustedNumbers.collectAsState()
        var tab by rememberSaveable { mutableStateOf(startTab) }
        var logFilter by remember { mutableStateOf(LogFilter.ALL) }
        var openEvent by remember { mutableStateOf<ThreatEvent?>(null) }
        val snackbar = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()
        val notify: Notify = { msg, undo ->
            scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                val r = snackbar.showSnackbar(msg, actionLabel = if (undo != null) Strings.Undo else null, duration = SnackbarDuration.Short)
                if (r == SnackbarResult.ActionPerformed) undo?.invoke()
            }
        }

        val fullyProtected = permissions.callScreening && permissions.sms &&
            settings.callProtection && settings.smsProtection

        // Android back gesture: from any other tab, go back to Home first.
        SystemBack(enabled = tab != Tab.HOME) { tab = Tab.HOME }

        CompositionLocalProvider(LocalPreviewMode provides platform.isPreview) {
        ScreenBackground {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = { PgBottomBar(tab, { tab = it }) },
                snackbarHost = { SnackbarHost(snackbar) },
            ) { padding ->
                val pad = PaddingValues(bottom = padding.calculateBottomPadding())
                Box(Modifier.fillMaxSize()) {
                    when (tab) {
                        Tab.HOME -> HomeScreen(
                            settings, events, fullyProtected, pad,
                            onOpenLogs = { channel ->
                                logFilter = channel?.let(LogFilter::of) ?: LogFilter.ALL
                                tab = Tab.LOGS
                            },
                            animate = animate,
                            preview = platform.isPreview,
                            permissions = permissions,
                        )
                        Tab.LOGS -> LogsScreen(events, logFilter, { logFilter = it }, { openEvent = it }, pad)
                        Tab.SHIELD -> ShieldScreen(settings, events, blocked.size, trusted.size, platform, pad, permissions = permissions, live = fullyProtected)
                        Tab.SETTINGS -> SettingsScreen(
                            settings, permissions, platform, blocked, trusted, fullyProtected, pad, notify,
                        )
                    }
                }
            }
        }

        }

        openEvent?.let { event ->
            EventDetailSheet(
                event = event,
                onDismiss = { openEvent = null },
                onBlock = {
                    val wasTrusted = Blocklist.isTrustedNumber(event.source)
                    Blocklist.blockNumber(event.source)
                    openEvent = null
                    notify("${event.source} blocked (calls & SMS)") {
                        Blocklist.unblockNumber(event.source)
                        if (wasTrusted) Blocklist.trustNumber(event.source)
                    }
                },
                onNotSpam = {
                    val wasBlocked = Blocklist.isBlockedNumber(event.source)
                    Blocklist.trustNumber(event.source)
                    openEvent = null
                    notify("${event.source} marked as not spam (calls & SMS)") {
                        Blocklist.untrustNumber(event.source)
                        if (wasBlocked) Blocklist.blockNumber(event.source)
                    }
                },
                onReportSpam = {
                    val source = event.source
                    openEvent = null
                    scope.launch {
                        val n = NumberLists.reportSpam(source) ?: return@launch
                        val what = if (n == 1) "next call rings with a warning" else "reported $n times: rejected if Auto-Drop is on"
                        notify("$source reported as spam: $what") { scope.launch { NumberLists.setReports(source, n - 1) } }
                    }
                },
            )
        }
        if (showIntro) IntroSplash(onFinished = { showIntro = false })
    }
}
