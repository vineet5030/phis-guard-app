package com.phishguard.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.phishguard.core.Channel
import com.phishguard.core.RiskTier
import com.phishguard.features.settings.ProtectionSettings
import com.phishguard.features.settings.Settings
import com.phishguard.features.threatlog.ThreatEvent
import com.phishguard.ui.components.common.SectionHeader
import com.phishguard.ui.components.home.HeroStatusCard
import com.phishguard.ui.components.home.HomeUnitCard
import com.phishguard.ui.components.topbar.AppTopBar
import com.phishguard.ui.model.ThreatCounts
import com.phishguard.ui.model.UnitCatalog
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.Dimens
import com.phishguard.core.PermissionStatus
import com.phishguard.ui.theme.PgColors

/** Home: "phone is secured" hero + the 4 big protection unit cards. */
@Composable
fun HomeScreen(
    settings: Settings,
    events: List<ThreatEvent>,
    fullyProtected: Boolean,
    contentPadding: PaddingValues,
    onOpenLogs: (Channel?) -> Unit,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    preview: Boolean = false,
    permissions: PermissionStatus = PermissionStatus(callScreening = false, sms = false, notifications = false),
) {
    val units = UnitCatalog.homeUnits(settings, events, preview, permissions)
    val blocked = ThreatCounts.of(events).caught
    // Live coverage = protections that are switched on AND have Android's permission (never in preview).
    val coverage = UnitCatalog.liveFlags(settings, permissions, preview).count { it } * 100 / units.size
    val toggles: List<(Boolean) -> Unit> = listOf(
        { v -> ProtectionSettings.update { it.copy(callProtection = v) } },
        { v -> ProtectionSettings.update { it.copy(smsProtection = v) } },
        { v -> ProtectionSettings.update { it.copy(linkProtection = v) } },
        { v -> ProtectionSettings.update { it.copy(emailProtection = v) } },
    )
    val channels = listOf(Channel.CALL, Channel.SMS, Channel.LINK, Channel.EMAIL)

    Column(modifier.fillMaxSize()) {
        AppTopBar(
            status = when { preview -> Strings.PreviewStatus; fullyProtected -> Strings.LiveActive; else -> Strings.ProtectionOff },
            statusOk = fullyProtected && !preview,
        ) {
            IconButton(onClick = { onOpenLogs(null) }) {
                BadgedBox(badge = { if (blocked > 0) Badge(containerColor = PgColors.Danger) { Text("$blocked") } }) {
                    Icon(Icons.Outlined.NotificationsNone, Strings.Notifications, tint = PgColors.TextPrimary)
                }
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(
                start = Dimens.ScreenPadding,
                end = Dimens.ScreenPadding,
                top = Dimens.ScreenPadding,
                bottom = contentPadding.calculateBottomPadding() + Dimens.ScreenPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(Dimens.Gap),
        ) {
            item { HeroStatusCard(fullyProtected, blocked, coverage, animate = animate, preview = preview) }
            item { SectionHeader(Strings.CoreUnits) }
            items(units.indices.toList(), key = { units[it].number }) { i ->
                HomeUnitCard(units[i], toggles[i], onViewHistory = { onOpenLogs(channels[i]) })
            }
        }
    }
}
