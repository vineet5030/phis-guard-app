package com.phishguard.ui.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.automirrored.outlined.PhoneCallback
import androidx.compose.material.icons.outlined.PhoneDisabled
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Storage
import com.phishguard.core.Channel
import com.phishguard.core.RiskTier
import com.phishguard.features.settings.Settings
import com.phishguard.features.threatlog.ThreatEvent
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.PgColors

/**
 * Turns live app state (settings + threat log) into the unit cards.
 * Add, remove or reword a unit here; the screens just draw this list.
 */
object UnitCatalog {

    private fun List<ThreatEvent>.stopped(channel: Channel) =
        count { it.channel == channel && it.verdict.tier != RiskTier.ALLOW }

    private fun List<ThreatEvent>.checked(channel: Channel) = count { it.channel == channel }

    private fun onOff(on: Boolean) = if (on) "On" else "Off"
    private fun live(on: Boolean) = if (on) "Live" else "Off"

    /** The 4 big cards on Home. "Caught" = blocked + warned, same as everywhere else. */
    fun homeUnits(settings: Settings, events: List<ThreatEvent>, preview: Boolean = false): List<ProtectionUnit> {
        fun shown(on: Boolean) = if (preview && on) "Simulated" else live(on)
        return listOf(
        ProtectionUnit(
            number = 1,
            title = "CALL & ROBOCALL BLOCKER",
            subtitle = "Live Caller ID, Auto-Drop & Audio Assistant",
            icon = Icons.AutoMirrored.Outlined.PhoneCallback,
            color = PgColors.Green,
            status = "",
            toggleLabel = "Auto-Block Spam Calls",
            enabled = settings.callProtection,
            stats = listOf(
                "Caught" to "${events.stopped(Channel.CALL)}",
                "Checked" to "${events.checked(Channel.CALL)}",
                "Auto-Drop" to onOff(settings.autoRejectCalls),
            ),
            historyLabel = "View Call Block History",
        ),
        ProtectionUnit(
            number = 2,
            title = "SMS & PHISHING FILTER",
            subtitle = "AI Text Screening, Smishing & Spam Detection",
            icon = Icons.Outlined.Sms,
            color = PgColors.Cyan,
            status = "",
            toggleLabel = "Filter Spam Texts & Fraud",
            enabled = settings.smsProtection,
            stats = listOf(
                "Caught" to "${events.stopped(Channel.SMS)}",
                "Fraud Detection" to shown(settings.smsProtection),
                "OTP Guard" to onOff(settings.otpGuard),
            ),
            historyLabel = "View Filtered Messages",
        ),
        ProtectionUnit(
            number = 3,
            title = "SCAM LINK & WEB SHIELD",
            subtitle = "Real-time Malicious URL Scanner & Safe Browsing",
            icon = Icons.Outlined.Link,
            color = PgColors.Orange,
            status = "",
            toggleLabel = "Scan Web Links & URLs",
            enabled = settings.linkProtection,
            stats = listOf(
                "Caught" to "${events.stopped(Channel.LINK)}",
                "Safe Browsing" to if (!settings.linkProtection) "Off" else if (preview) "Simulated" else "Active",
                "Anti-Scam" to shown(settings.linkProtection),
            ),
            historyLabel = "View Web Protection Logs",
        ),
        ProtectionUnit(
            number = 4,
            title = "EMAIL SPAM GUARD",
            subtitle = "Inbox Phishing Protection & Sender Verification",
            icon = Icons.Outlined.MarkEmailUnread,
            color = PgColors.Purple,
            status = "",
            toggleLabel = "Email Protection & Filters",
            enabled = settings.emailProtection,
            stats = listOf(
                "Caught" to "${events.stopped(Channel.EMAIL)}",
                "Checked" to "${events.checked(Channel.EMAIL)}",
                "Live Screening" to if (!settings.emailProtection) "Off" else if (preview) "Simulated" else "Active",
            ),
            historyLabel = "View Email Logs",
        ),
    )
    }

    /** The 9 small tiles on the Shield screen. */
    fun shieldUnits(
        settings: Settings,
        events: List<ThreatEvent>,
        blockedNumbers: Int,
        trustedNumbers: Int,
    ): List<ProtectionUnit> = listOf(
        ProtectionUnit(1, "CALL BLOCKER", "Live Caller ID & Spam Shield", Icons.AutoMirrored.Outlined.PhoneCallback, PgColors.Green,
            if (settings.callProtection) "Active" else "Paused"),
        ProtectionUnit(2, "SMS FILTER", "AI Phishing & Fraud Screening", Icons.Outlined.Sms, PgColors.Cyan,
            "${events.stopped(Channel.SMS)} Caught"),
        ProtectionUnit(3, "ROBOCALL KILL", "Smart Audio Voice Intercept", Icons.Outlined.PhoneDisabled, PgColors.Orange,
            "${events.count { it.channel == Channel.CALL && it.verdict.tier == RiskTier.BLOCK }} Blocked"),
        ProtectionUnit(4, "EMAIL SHIELD", "Inbox Phishing & Spam Filter", Icons.Outlined.MarkEmailUnread, PgColors.Blue,
            if (settings.emailProtection) "Protected" else "Paused"),
        ProtectionUnit(5, "URL SCANNER", "Real-time Malicious Link Check", Icons.Outlined.Link, PgColors.Cyan,
            if (settings.linkProtection) "Scanning" else "Paused"),
        ProtectionUnit(6, "AI VOICE SCREEN", "Automated Call Screening", Icons.Outlined.GraphicEq, PgColors.Magenta,
            if (settings.autoRejectCalls) "Auto-Drop" else "Warn Only"),
        ProtectionUnit(7, "BLOCKLIST", "Numbers & domains you blocked", Icons.Outlined.Storage, PgColors.Teal,
            "$blockedNumbers Blocked"),
        ProtectionUnit(8, "SAFE WHITELIST", "Approved Contacts & Senders", Icons.Outlined.HowToReg, PgColors.Gold,
            "$trustedNumbers Trusted"),
        ProtectionUnit(9, "OTP GUARD", "Stops OTP theft during calls", Icons.Outlined.Fingerprint, PgColors.Red,
            if (settings.otpGuard) "Watching" else "Off"),
    )
}
