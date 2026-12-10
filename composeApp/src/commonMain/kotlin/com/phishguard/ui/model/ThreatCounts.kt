package com.phishguard.ui.model

import com.phishguard.core.RiskTier
import com.phishguard.features.threatlog.ThreatEvent

/**
 * The one set of numbers every screen shows, so Home, Shield and Logs always agree.
 *
 * - checked  = everything PhishGuard looked at
 * - blocked  = scored ≥ 85% (call rejected / message moved to spam)
 * - warned   = scored 50–84% (let through with a "Suspicious" warning)
 * - caught   = blocked + warned  ("threats caught")
 * - autoBlockRate = blocked ÷ caught × 100: of the threats caught, how many were stopped
 *   automatically instead of only warned about. No rate (shown as "—") when nothing was caught.
 */
data class ThreatCounts(val checked: Int, val blocked: Int, val warned: Int) {
    val caught: Int get() = blocked + warned
    /** null when nothing has been caught yet (no rate to show). */
    val autoBlockRate: Double? get() = if (caught == 0) null else blocked * 100.0 / caught

    companion object {
        fun of(events: List<ThreatEvent>) = ThreatCounts(
            checked = events.size,
            blocked = events.count { it.verdict.tier == RiskTier.BLOCK },
            warned = events.count { it.verdict.tier == RiskTier.WARN },
        )
    }
}
