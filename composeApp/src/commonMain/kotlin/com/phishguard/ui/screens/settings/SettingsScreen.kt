package com.phishguard.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.PhoneCallback
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.GppGood
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Password
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import com.phishguard.core.PermissionStatus
import com.phishguard.core.PlatformActions
import com.phishguard.data.demo.DemoData
import com.phishguard.features.settings.ProtectionSettings
import com.phishguard.features.settings.Settings
import com.phishguard.features.threatlog.ThreatLog
import com.phishguard.ui.components.settings.ProfileCard
import com.phishguard.ui.components.settings.RowEnd
import com.phishguard.ui.components.settings.SettingsGroup
import com.phishguard.ui.components.settings.SettingsRow
import com.phishguard.ui.components.topbar.AppTopBar
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.Dimens
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/** Settings: grouped rows like the reference, wired to the real switches and permissions. */
@Composable
fun SettingsScreen(
    settings: Settings,
    permissions: PermissionStatus,
    platform: PlatformActions,
    blockedNumbers: Int,
    trustedNumbers: Int,
    fullyProtected: Boolean,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    fun set(change: (Settings) -> Settings) = ProtectionSettings.update(change)

    Column(modifier.fillMaxSize()) {
        AppTopBar(title = Strings.SettingsTitle) {
            IconButton(onClick = {}) { Icon(Icons.AutoMirrored.Outlined.HelpOutline, Strings.Help, tint = PgColors.TextPrimary) }
        }
        LazyColumn(
            contentPadding = PaddingValues(
                start = Dimens.ScreenPadding,
                end = Dimens.ScreenPadding,
                top = Dimens.ScreenPadding,
                bottom = contentPadding.calculateBottomPadding() + Dimens.ScreenPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(Dimens.GapLarge),
        ) {
            item { ProfileCard(platform.name, fullyProtected) }
            item {
                SettingsGroup(Strings.SectionBlocking, rows = listOf(
                    { SettingsRow(Icons.AutoMirrored.Outlined.PhoneCallback, Strings.CallsTitle, Strings.CallsDesc,
                        RowEnd.Switch(settings.callProtection, { v -> set { it.copy(callProtection = v) } })) },
                    { SettingsRow(Icons.Outlined.Sms, Strings.SmsTitle, Strings.SmsDesc,
                        RowEnd.Switch(settings.smsProtection, { v -> set { it.copy(smsProtection = v) } }, PgColors.Cyan)) },
                    { SettingsRow(Icons.Outlined.Link, Strings.LinkTitle, Strings.LinkDesc,
                        RowEnd.Switch(settings.linkProtection, { v -> set { it.copy(linkProtection = v) } }, PgColors.Orange)) },
                    { SettingsRow(Icons.Outlined.MarkEmailUnread, Strings.EmailTitle, Strings.EmailDesc,
                        RowEnd.Switch(settings.emailProtection, { v -> set { it.copy(emailProtection = v) } }, PgColors.Purple)) },
                    { SettingsRow(Icons.Outlined.VerifiedUser, Strings.TrustedTitle, Strings.TrustedDesc, RowEnd.Value("$trustedNumbers")) },
                    { SettingsRow(Icons.Outlined.Block, Strings.BlockedTitle, Strings.BlockedDesc, RowEnd.Value("$blockedNumbers")) },
                ))
            }
            item {
                SettingsGroup(Strings.SectionAi, rows = listOf(
                    { SettingsRow(Icons.Outlined.GraphicEq, Strings.AutoRejectTitle, Strings.AutoRejectDesc,
                        RowEnd.Value(if (settings.autoRejectCalls) Strings.AutoDrop else Strings.WarnOnly),
                        onClick = { set { it.copy(autoRejectCalls = !it.autoRejectCalls) } }) },
                    { SettingsRow(Icons.Outlined.Password, Strings.OtpTitle, Strings.OtpDesc,
                        RowEnd.Switch(settings.otpGuard, { v -> set { it.copy(otpGuard = v) } }, PgColors.Teal)) },
                ))
            }
            item {
                Column {
                    SettingsGroup(Strings.SectionPermissions, rows = listOf(
                        { SettingsRow(Icons.Outlined.GppGood, Strings.PermCalls, Strings.PermCallsDesc,
                            RowEnd.Permission(permissions.callScreening, platform::requestCallScreening)) },
                        { SettingsRow(Icons.Outlined.Sms, Strings.PermSms, Strings.PermSmsDesc,
                            RowEnd.Permission(permissions.sms, platform::requestSmsAccess)) },
                        { SettingsRow(Icons.Outlined.NotificationsActive, Strings.PermNotif, Strings.PermNotifDesc,
                            RowEnd.Permission(permissions.notifications, platform::openNotificationAccess)) },
                    ))
                    if (platform.isPreview) Text(Strings.PreviewNote, style = PgType.Caption.copy(color = PgColors.Warn))
                }
            }
            item {
                SettingsGroup(Strings.SectionSystem, rows = listOf(
                    { SettingsRow(Icons.Outlined.Science, Strings.LoadDemo, Strings.LoadDemoDesc, RowEnd.Chevron, onClick = { DemoData.load() }) },
                    { SettingsRow(Icons.Outlined.Info, Strings.About, Strings.AboutDesc, RowEnd.Chevron) },
                ))
            }
            item {
                OutlinedButton(
                    onClick = { ThreatLog.clear() },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(Dimens.CardRadius),
                    border = BorderStroke(1.dp, PgColors.Outline),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PgColors.Danger),
                ) {
                    Icon(Icons.Outlined.DeleteSweep, null)
                    Text("  ${Strings.ClearActivity}", style = PgType.Subtitle.copy(color = PgColors.Danger))
                }
            }
        }
    }
}
