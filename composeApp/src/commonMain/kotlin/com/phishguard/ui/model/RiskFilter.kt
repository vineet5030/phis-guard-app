package com.phishguard.ui.model

import com.phishguard.core.RiskTier

/** Risk level filter in the Logs filter sheet. */
enum class RiskFilter(val label: String, val tier: RiskTier?) {
    ANY("Any risk", null),
    BLOCKED("Blocked", RiskTier.BLOCK),
    SUSPICIOUS("Suspicious", RiskTier.WARN),
    SAFE("Safe / low risk", RiskTier.ALLOW),
}
