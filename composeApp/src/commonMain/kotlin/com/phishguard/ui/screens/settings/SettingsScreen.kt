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
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Password
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.FactCheck
import com.phishguard.features.feedback.VerdictFeedback
import com.phishguard.ui.components.settings.PrivacyContent
import com.phishguard.ui.components.settings.ExportContent
import com.phishguard.features.settings.LogRetention
import com.phishguard.ui.components.settings.StatusContent
import com.phishguard.ui.components.settings.TestCenterContent
import com.phishguard.ui.components.settings.CallSpeedContent
import com.phishguard.ui.components.settings.DemoModeContent
import com.phishguard.features.calls.CallStats
import com.phishguard.features.numbers.NumberLists
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.TextIncrease
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import com.phishguard.core.PermissionStatus
import com.phishguard.core.PlatformActions
import com.phishguard.data.demo.DemoData
import com.phishguard.features.settings.ProtectionSettings
import com.phishguard.features.settings.Settings
import com.phishguard.features.threatlog.ThreatLog
import com.phishguard.features.blocklist.Blocklist
import com.phishguard.ui.components.common.InfoSheet
import com.phishguard.ui.components.settings.AboutContent
import com.phishguard.ui.components.settings.HelpContent
import com.phishguard.ui.components.settings.NumberListSheet
import com.phishguard.ui.components.settings.ProfileCard
import com.phishguard.ui.components.settings.RowEnd
import com.phishguard.ui.components.settings.SettingsGroup
import com.phishguard.ui.components.settings.SettingsRow
import com.phishguard.ui.components.topbar.AppTopBar
import com.phishguard.ui.model.Notify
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
    blockedNumbers: Set<String>,
    trustedNumbers: Set<String>,
    fullyProtected: Boolean,
    contentPadding: PaddingValues,
    notify: Notify,
    modifier: Modifier = Modifier,
) {
    fun set(change: (Settings) -> Settings) = ProtectionSettings.update(change)
    var sheet by remember { mutableStateOf<SettingsSheet?>(null) }
    val preview = platform.isPreview

    Column(modifier.fillMaxSize()) {
        AppTopBar(title = Strings.SettingsTitle) {
            IconButton(onClick = { sheet = SettingsSheet.HELP }) { Icon(Icons.AutoMirrored.Outlined.HelpOutline, Strings.Help, tint = PgColors.TextPrimary) }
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
            item { ProfileCard(platform.name, fullyProtected, preview) }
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
                    { SettingsRow(Icons.Outlined.VerifiedUser, Strings.TrustedTitle, Strings.TrustedDesc, RowEnd.Value("${trustedNumbers.size}"), onClick = { sheet = SettingsSheet.TRUSTED }) },
                    { SettingsRow(Icons.Outlined.Block, Strings.BlockedTitle, Strings.BlockedDesc, RowEnd.Value("${blockedNumbers.size}"), onClick = { sheet = SettingsSheet.BLOCKED }) },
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
                            RowEnd.Permission(permissions.callScreening, platform::requestCallScreening, unavailable = preview)) },
                        { SettingsRow(Icons.Outlined.Sms, Strings.PermSms, Strings.PermSmsDesc,
                            RowEnd.Permission(permissions.sms, platform::requestSmsAccess, unavailable = preview)) },
                        { SettingsRow(Icons.Outlined.NotificationsActive, Strings.PermNotif, Strings.PermNotifDesc,
                            RowEnd.Permission(permissions.notifications, platform::openNotificationAccess, unavailable = preview)) },
                    ))
                    if (platform.isPreview) Text(Strings.PreviewNote, style = PgType.Caption.copy(color = PgColors.Warn))
                }
            }
            item {
                SettingsGroup(Strings.SectionStatus, rows = listOf(
                    { SettingsRow(Icons.Outlined.MonitorHeart, Strings.StatusTitle, Strings.StatusDesc, RowEnd.Chevron, onClick = { sheet = SettingsSheet.STATUS }) },
                    { SettingsRow(Icons.Outlined.PrivacyTip, Strings.PrivacyTitle,
                        "Saved after restart: settings, lists, answers. Log: " +
                            if (settings.logRetention == LogRetention.SESSION) "not saved" else settings.logRetention.label.lowercase(),
                        RowEnd.Chevron, onClick = { sheet = SettingsSheet.PRIVACY }) },
                    { SettingsRow(Icons.Outlined.FactCheck, Strings.TestCenterTitle, Strings.TestCenterDesc, RowEnd.Chevron, onClick = { sheet = SettingsSheet.TESTS }) },
                    { SettingsRow(Icons.Outlined.Speed, Strings.CallSpeedTitle, Strings.CallSpeedDesc, RowEnd.Chevron, onClick = { sheet = SettingsSheet.SPEED }) },
                    { SettingsRow(Icons.Outlined.PlayCircle, Strings.DemoModeTitle, Strings.DemoModeDesc, RowEnd.Chevron, onClick = { sheet = SettingsSheet.DEMO }) },
                ))
            }
            item {
                SettingsGroup(Strings.SectionSystem, rows = listOf(
                    { SettingsRow(Icons.Outlined.TextIncrease, "Larger text", "Makes all text in PhishGuard 20% bigger",
                        RowEnd.Switch(settings.largeText, { v -> set { it.copy(largeText = v) } }, PgColors.Teal)) },
                    { SettingsRow(Icons.Outlined.Science, Strings.LoadDemo, Strings.LoadDemoDesc, RowEnd.Chevron, onClick = {
                        when (val r = DemoData.load()) {
                            is DemoData.LoadResult.Loaded -> notify("${Strings.DemoLoaded}: ${r.count} sample entries added", null)
                            is DemoData.LoadResult.AlreadyLoaded -> notify("${Strings.DemoAlready} (${r.count} entries), nothing added", null)
                        }
                    }) },
                    { SettingsRow(Icons.Outlined.RestartAlt, Strings.ResetDemo, Strings.ResetDemoDesc, RowEnd.Chevron, onClick = { sheet = SettingsSheet.RESET_DEMO }) },
                    { SettingsRow(Icons.Outlined.Info, Strings.About, Strings.AboutDesc, RowEnd.Chevron, onClick = { sheet = SettingsSheet.ABOUT }) },
                ))
            }
            item {
                OutlinedButton(
                    onClick = { sheet = SettingsSheet.CLEAR },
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

    when (sheet) {
        SettingsSheet.HELP -> InfoSheet(Strings.Help, { sheet = null }) { HelpContent() }
        SettingsSheet.ABOUT -> InfoSheet(Strings.About, { sheet = null }) { AboutContent(platform.name) }
        SettingsSheet.TRUSTED -> NumberListSheet(
            Strings.TrustedTitle, trustedNumbers, "No trusted numbers yet. Type one above, or tap Not spam on a log entry.",
            onRemove = { n -> Blocklist.untrustNumber(n); notify("$n removed from Trusted Whitelist") { Blocklist.trustNumber(n) } }, onDismiss = { sheet = null },
            onAdd = { raw ->
                val wasBlocked = Blocklist.isBlockedNumber(raw)
                Blocklist.trustNumber(raw)
                notify("${Blocklist.normalizeNumber(raw)} added to Trusted Whitelist") {
                    Blocklist.untrustNumber(raw); if (wasBlocked) Blocklist.blockNumber(raw)
                }
            },
            addLabel = "Trust",
        )
        SettingsSheet.BLOCKED -> NumberListSheet(
            Strings.BlockedTitle, blockedNumbers, "No blocked numbers yet. Type one above, or tap Block sender on a log entry.",
            onRemove = { n -> Blocklist.unblockNumber(n); notify("$n unblocked") { Blocklist.blockNumber(n) } }, onDismiss = { sheet = null },
            onAdd = { raw ->
                val wasTrusted = Blocklist.isTrustedNumber(raw)
                Blocklist.blockNumber(raw)
                notify("${Blocklist.normalizeNumber(raw)} blocked: calls from it are rejected") {
                    Blocklist.unblockNumber(raw); if (wasTrusted) Blocklist.trustNumber(raw)
                }
            },
            addLabel = "Block",
        )
        SettingsSheet.CLEAR -> AlertDialog(
            onDismissRequest = { sheet = null },
            containerColor = PgColors.Surface,
            title = { Text(Strings.ClearConfirmTitle, style = PgType.Title) },
            text = { Text(Strings.ClearConfirmBody, style = PgType.Body) },
            confirmButton = {
                TextButton(onClick = { ThreatLog.clear(); sheet = null; notify(Strings.ActivityCleared, null) }) {
                    Text(Strings.Clear, color = PgColors.Danger)
                }
            },
            dismissButton = { TextButton(onClick = { sheet = null }) { Text(Strings.Cancel, color = PgColors.TextPrimary) } },
        )
        SettingsSheet.RESET_DEMO -> AlertDialog(
            onDismissRequest = { sheet = null },
            containerColor = PgColors.Surface,
            title = { Text(Strings.ResetConfirmTitle, style = PgType.Title) },
            text = { Text(Strings.ResetConfirmBody, style = PgType.Body) },
            confirmButton = {
                TextButton(onClick = {
                    val n = DemoData.reset(); sheet = null
                    notify(if (n > 0) "${Strings.DemoReset} ($n)" else "No demo entries to remove", null)
                }) { Text(Strings.Remove, color = PgColors.Danger) }
            },
            dismissButton = { TextButton(onClick = { sheet = null }) { Text(Strings.Cancel, color = PgColors.TextPrimary) } },
        )
        SettingsSheet.STATUS -> InfoSheet(Strings.StatusTitle, { sheet = null }) { StatusContent(settings, permissions, preview) }
        SettingsSheet.PRIVACY -> InfoSheet(Strings.PrivacyTitle, { sheet = null }) {
            PrivacyContent(
                permissions, preview,
                retention = settings.logRetention,
                onRetention = { r ->
                    val old = settings.logRetention
                    set { it.copy(logRetention = r) }
                    if (r != old) notify("Activity log: ${if (r == LogRetention.SESSION) "not saved after closing" else "kept for ${r.label.lowercase()}"}") {
                        set { it.copy(logRetention = old) }
                    }
                },
                onExport = { sheet = SettingsSheet.EXPORT },
                onDeleteAll = { sheet = SettingsSheet.DELETE_ALL },
            )
        }
        SettingsSheet.EXPORT -> InfoSheet("Export my data", { sheet = null }) {
            ExportContent(ThreatLog.events.value.size) { msg -> sheet = null; notify(msg, null) }
        }
        SettingsSheet.TESTS -> InfoSheet(Strings.TestCenterTitle, { sheet = null }) { TestCenterContent() }
        SettingsSheet.SPEED -> InfoSheet(Strings.CallSpeedTitle, { sheet = null }) { CallSpeedContent { msg -> notify(msg, null) } }
        SettingsSheet.DEMO -> InfoSheet(Strings.DemoModeTitle, { sheet = null }) { DemoModeContent() }
        SettingsSheet.DELETE_ALL -> AlertDialog(
            onDismissRequest = { sheet = null },
            containerColor = PgColors.Surface,
            title = { Text("Delete all local data?", style = PgType.Title) },
            text = { Text("Permanently removes from this device: the activity log (your scans and demo samples), blocked and trusted numbers, blocked domains, report counts, your Wrong-verdict answers, the local spam list, call speed totals and unknown callers waiting for a lookup. Settings switches stay as they are. This can't be undone.", style = PgType.Body) },
            confirmButton = {
                TextButton(onClick = {
                    // Clearing the in-memory copies also removes them from storage (LocalData saves every change).
                    ThreatLog.clear(); Blocklist.clearAll(); VerdictFeedback.clearAll()
                    CallStats.clear(); NumberLists.clearAll()
                    sheet = null; notify("All local data deleted", null)
                }) { Text("Delete everything", color = PgColors.Danger) }
            },
            dismissButton = { TextButton(onClick = { sheet = null }) { Text(Strings.Cancel, color = PgColors.TextPrimary) } },
        )
        null -> {}
    }
}

private enum class SettingsSheet { HELP, ABOUT, TRUSTED, BLOCKED, CLEAR, RESET_DEMO, STATUS, PRIVACY, TESTS, DELETE_ALL, EXPORT, SPEED, DEMO }
