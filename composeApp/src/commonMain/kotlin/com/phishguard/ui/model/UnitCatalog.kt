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
import com.phishguard.core.PermissionStatus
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

    /**
     * Honest status word for a protection that needs an Android integration:
     * "Active" only when it is switched on AND Android granted the access it needs.
     */
    fun liveWord(on: Boolean, granted: Boolean, preview: Boolean): String = when {
        !on -> "Off"
        preview -> "Simulated"
        !granted -> "Needs access"
        else -> "Active"
    }

    /** Is each of the 4 Home protections really running (on + granted, never in preview)? */
    fun liveFlags(settings: Settings, perms: PermissionStatus, preview: Boolean): List<Boolean> =
        if (preview) listOf(false, false, false, false) else listOf(
            settings.callProtection && perms.callScreening,
            settings.smsProtection && perms.sms,
            settings.linkProtection && (perms.sms || perms.notifications),
            settings.emailProtection && perms.notifications,
        )

    /** The 4 big cards on Home. "Caught" = blocked + warned, same as everywhere else. */
    fun homeUnits(
        settings: Settings,
        events: List<ThreatEvent>,
        preview: Boolean = false,
        perms: PermissionStatus = PermissionStatus(callScreening = false, sms = false, notifications = false),
    ): List<ProtectionUnit> {
        val linkAccess = perms.sms || perms.notifications
        return listOf(
        ProtectionUnit(
            number = 1,
            title = "CALL & ROBOCALL BLOCKER",
            subtitle = "Caller ID checks, Auto-Drop & your block list",
            icon = Icons.AutoMirrored.Outlined.PhoneCallback,
            color = PgColors.Green,
            status = liveWord(settings.callProtection, perms.callScreening, preview),
            toggleLabel = "Auto-Block Spam Calls",
            enabled = settings.callProtection,
            stats = listOf(
                "Caught" to "${events.stopped(Channel.CALL)}",
                "Checked" to "${events.checked(Channel.CALL)}",
                "Screening" to liveWord(settings.callProtection, perms.callScreening, preview),
            ),
            historyLabel = "View Call Block History",
        ),
        ProtectionUnit(
            number = 2,
            title = "SMS & PHISHING FILTER",
            subtitle = "AI Text Screening, Smishing & Spam Detection",
            icon = Icons.Outlined.Sms,
            color = PgColors.Cyan,
            status = liveWord(settings.smsProtection, perms.sms, preview),
            toggleLabel = "Filter Spam Texts & Fraud",
            enabled = settings.smsProtection,
            stats = listOf(
                "Caught" to "${events.stopped(Channel.SMS)}",
                "SMS check" to liveWord(settings.smsProtection, perms.sms, preview),
                "OTP Guard" to onOff(settings.otpGuard),
            ),
            historyLabel = "View Filtered Messages",
        ),
        ProtectionUnit(
            number = 3,
            title = "SCAM LINK & WEB SHIELD",
            subtitle = "On-device link checks: look-alikes, short links, http",
            icon = Icons.Outlined.Link,
            color = PgColors.Orange,
            status = liveWord(settings.linkProtection, linkAccess, preview),
            toggleLabel = "Scan Web Links & URLs",
            enabled = settings.linkProtection,
            stats = listOf(
                "Caught" to "${events.stopped(Channel.LINK)}",
                "Checked" to "${events.checked(Channel.LINK)}",
                "Link check" to liveWord(settings.linkProtection, linkAccess, preview),
            ),
            historyLabel = "View Web Protection Logs",
        ),
        ProtectionUnit(
            number = 4,
            title = "EMAIL SPAM GUARD",
            subtitle = "Inbox Phishing Protection & Sender Verification",
            icon = Icons.Outlined.MarkEmailUnread,
            color = PgColors.Purple,
            status = liveWord(settings.emailProtection, perms.notifications, preview),
            toggleLabel = "Email Protection & Filters",
            enabled = settings.emailProtection,
            stats = listOf(
                "Caught" to "${events.stopped(Channel.EMAIL)}",
                "Checked" to "${events.checked(Channel.EMAIL)}",
                "Screening" to liveWord(settings.emailProtection, perms.notifications, preview),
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
        preview: Boolean = false,
        perms: PermissionStatus = PermissionStatus(callScreening = false, sms = false, notifications = false),
    ): List<ProtectionUnit> {
        val linkAccess = perms.sms || perms.notifications
        // A count only means something when the protection is really running; otherwise show its state.
        fun countOr(word: String, n: Int, label: String) = if (word == "Active") "$n $label" else word
        val call = liveWord(settings.callProtection, perms.callScreening, preview)
        val sms = liveWord(settings.smsProtection, perms.sms, preview)
        return listOf(
        ProtectionUnit(1, "CALL BLOCKER", "Caller ID & spam call checks", Icons.AutoMirrored.Outlined.PhoneCallback, PgColors.Green, call),
        ProtectionUnit(2, "SMS FILTER", "Phishing & fraud text checks", Icons.Outlined.Sms, PgColors.Cyan,
            countOr(sms, events.stopped(Channel.SMS), "Caught")),
        ProtectionUnit(3, "ROBOCALL CHECK", "One-ring & robocall number rules", Icons.Outlined.PhoneDisabled, PgColors.Orange,
            countOr(call, events.count { it.channel == Channel.CALL && it.verdict.tier == RiskTier.BLOCK }, "Blocked")),
        ProtectionUnit(4, "EMAIL SHIELD", "Mail-app phishing & sender checks", Icons.Outlined.MarkEmailUnread, PgColors.Blue,
            liveWord(settings.emailProtection, perms.notifications, preview)),
        ProtectionUnit(5, "URL SCANNER", "Look-alike, short & http link checks", Icons.Outlined.Link, PgColors.Cyan,
            liveWord(settings.linkProtection, linkAccess, preview)),
        ProtectionUnit(6, "AUTO-DROP", "Rejects calls scored 85% or more", Icons.Outlined.GraphicEq, PgColors.Magenta,
            if (preview) "Simulated" else if (settings.autoRejectCalls) "On" else "Warn only"),
        ProtectionUnit(7, "BLOCKLIST", "Numbers & domains you blocked", Icons.Outlined.Storage, PgColors.Teal,
            "$blockedNumbers Blocked"),
        ProtectionUnit(8, "SAFE WHITELIST", "Approved Contacts & Senders", Icons.Outlined.HowToReg, PgColors.Gold,
            "$trustedNumbers Trusted"),
        ProtectionUnit(9, "OTP GUARD", "Warns about OTP texts during calls", Icons.Outlined.Fingerprint, PgColors.Red,
            liveWord(settings.otpGuard, perms.sms, preview)),
    )
    }
}
