package com.phishguard.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.phishguard.core.PermissionStatus
import com.phishguard.core.PlatformActions
import com.phishguard.data.demo.DemoData
import com.phishguard.features.settings.ProtectionSettings
import com.phishguard.features.settings.Settings
import com.phishguard.features.threatlog.ThreatLog
import com.phishguard.ui.components.PermissionCard
import com.phishguard.ui.components.PgOutlineButton
import com.phishguard.ui.components.ProtectionToggle
import com.phishguard.ui.components.SectionTitle
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.Dimens
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/** Protection switches, phone permissions and demo/clear buttons. */
@Composable
fun SettingsScreen(
    settings: Settings,
    permissions: PermissionStatus,
    platform: PlatformActions,
    modifier: Modifier = Modifier,
) {
    fun set(change: (Settings) -> Settings) = ProtectionSettings.update(change)

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.Gap),
    ) {
        ScreenHeader(Strings.SettingsTitle)

        SectionTitle(Strings.SectionProtection)
        ProtectionToggle(Strings.CallsTitle, Strings.CallsDesc, settings.callProtection, { v -> set { it.copy(callProtection = v) } })
        ProtectionToggle(Strings.AutoRejectTitle, Strings.AutoRejectDesc, settings.autoRejectCalls, { v -> set { it.copy(autoRejectCalls = v) } })
        ProtectionToggle(Strings.SmsTitle, Strings.SmsDesc, settings.smsProtection, { v -> set { it.copy(smsProtection = v) } })
        ProtectionToggle(Strings.OtpTitle, Strings.OtpDesc, settings.otpGuard, { v -> set { it.copy(otpGuard = v) } })
        ProtectionToggle(Strings.EmailTitle, Strings.EmailDesc, settings.emailProtection, { v -> set { it.copy(emailProtection = v) } })
        ProtectionToggle(Strings.LinkTitle, Strings.LinkDesc, settings.linkProtection, { v -> set { it.copy(linkProtection = v) } })

        SectionTitle(Strings.SectionPermissions)
        if (platform.isPreview) Text(Strings.PreviewNote, style = PgType.Caption.copy(color = PgColors.Warn))
        PermissionCard(Strings.PermCalls, Strings.PermCallsDesc, permissions.callScreening, platform::requestCallScreening)
        PermissionCard(Strings.PermSms, Strings.PermSmsDesc, permissions.sms, platform::requestSmsAccess)
        PermissionCard(Strings.PermNotif, Strings.PermNotifDesc, permissions.notifications, platform::openNotificationAccess)

        SectionTitle(Strings.SectionData)
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.Gap)) {
            PgOutlineButton(Strings.LoadDemo, onClick = { DemoData.load() }, modifier = Modifier.weight(1f))
            PgOutlineButton(Strings.ClearActivity, onClick = { ThreatLog.clear() }, modifier = Modifier.weight(1f), color = PgColors.Danger)
        }
        Text("${Strings.AppName} 0.1.0 · ${platform.name}", style = PgType.Caption)
    }
}
