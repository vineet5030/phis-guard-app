package com.phishguard.ui.model

import com.phishguard.core.RiskTier
import com.phishguard.core.Verdict
import com.phishguard.features.scoring.Thresholds
import kotlin.math.roundToInt

/**
 * One place that decides how a verdict is worded, so the title, badge, score
 * and reasons always agree. Lines come from features/scoring/Thresholds.kt.
 */
object RiskWording {
    /** Below this, an ALLOW verdict is called "Safe"; above it "Low risk". */
    const val LOW_RISK_FROM = 0.25

    val warnPct get() = (Thresholds.WARN * 100).roundToInt()
    val blockPct get() = (Thresholds.BLOCK * 100).roundToInt()

    fun isLowRisk(v: Verdict) = v.tier == RiskTier.ALLOW && v.score >= LOW_RISK_FROM

    fun title(v: Verdict): String = when {
        v.tier == RiskTier.BLOCK -> "Blocked"
        v.tier == RiskTier.WARN -> "Suspicious"
        isLowRisk(v) -> "Low risk · allowed"
        else -> "Safe"
    }

    fun reasonsHeader(v: Verdict): String = when {
        v.tier == RiskTier.BLOCK -> "Why it was blocked"
        v.tier == RiskTier.WARN -> "Why it looks suspicious"
        isLowRisk(v) -> "Some warning signs, but not enough to warn (warning starts at $warnPct%)"
        else -> "What we checked"
    }

    val lowPct get() = (LOW_RISK_FROM * 100).roundToInt()

    /** "Safe < 25% · Low risk 25–49% · Suspicious 50–84% · Blocked ≥ 85%" */
    fun legend(): String =
        "Safe < $lowPct%  ·  Low risk $lowPct–${warnPct - 1}%  ·  Suspicious $warnPct–${blockPct - 1}%  ·  Blocked ≥ $blockPct%"
}
