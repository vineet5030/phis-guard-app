package com.phishguard.features.scoring

import com.phishguard.core.Channel
import com.phishguard.core.RiskTier
import com.phishguard.core.Signal
import com.phishguard.core.Verdict
import kotlin.math.abs
import kotlin.math.exp

/**
 * Turns a list of signals into one score with a logistic function:
 * score = 1 / (1 + e^-(BIAS + sum of weights)).
 *
 * The weights are hand-set today. The ml/ folder explains how to learn them
 * from real data later without changing this code.
 */
object ScoringEngine {

    fun score(channel: Channel, signals: List<Signal>, elapsedMicros: Long = 0): Verdict {
        val unique = signals.distinctBy { it.id }
        val z = Thresholds.BIAS + unique.sumOf { it.weight }
        val p = sigmoid(z)
        val tier = when {
            p >= Thresholds.BLOCK -> RiskTier.BLOCK
            p >= Thresholds.WARN -> RiskTier.WARN
            else -> RiskTier.ALLOW
        }
        val reasons = unique
            .filter { abs(it.weight) >= 0.5 }
            .sortedByDescending { abs(it.weight) }
            .map { it.reason }
            .ifEmpty { listOf("No risk signals found") }
        return Verdict(channel, p, tier, reasons, elapsedMicros)
    }

    fun sigmoid(z: Double): Double = 1.0 / (1.0 + exp(-z))
}
