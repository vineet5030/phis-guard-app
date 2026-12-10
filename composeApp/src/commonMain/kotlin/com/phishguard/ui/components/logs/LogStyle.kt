package com.phishguard.ui.components.logs

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PhoneMissed
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.phishguard.core.Channel
import com.phishguard.core.RiskTier
import com.phishguard.core.Verdict
import com.phishguard.ui.model.RiskWording
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.tierColor

/** Icon, colour and badge text for one log entry. Reword badges here. */
data class LogStyle(val icon: ImageVector, val color: Color, val badge: String)

fun logStyle(channel: Channel, verdict: Verdict): LogStyle {
    val tier = verdict.tier
    val color = when {
        tier == RiskTier.ALLOW -> if (RiskWording.isLowRisk(verdict)) PgColors.Teal else PgColors.Green
        channel == Channel.CALL -> PgColors.Red
        channel == Channel.SMS -> PgColors.Cyan
        channel == Channel.LINK -> PgColors.Orange
        else -> PgColors.Purple
    }.let { if (tier == RiskTier.WARN && channel == Channel.CALL) tierColor(tier) else it }

    val icon = when (channel) {
        Channel.CALL -> if (tier == RiskTier.BLOCK) Icons.AutoMirrored.Outlined.PhoneMissed else Icons.Outlined.Call
        Channel.SMS -> Icons.Outlined.Sms
        Channel.LINK -> Icons.Outlined.LinkOff
        Channel.EMAIL -> Icons.Outlined.MarkEmailUnread
    }

    val badge = when (tier) {
        RiskTier.ALLOW -> if (RiskWording.isLowRisk(verdict)) "LOW RISK" else "SAFE"
        RiskTier.WARN -> "SUSPICIOUS · WARNED"
        RiskTier.BLOCK -> when (channel) {
            Channel.CALL -> "BLOCKED · AI SCREENED"
            Channel.SMS -> "FILTERED TO SPAM"
            Channel.LINK -> "URL BLOCKED"
            Channel.EMAIL -> "MOVED TO SPAM"
        }
    }
    return LogStyle(icon, color, badge)
}
