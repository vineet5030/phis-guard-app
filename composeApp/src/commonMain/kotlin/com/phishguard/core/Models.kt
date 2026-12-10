package com.phishguard.core

/** Where a suspicious item came from. */
enum class Channel(val label: String) {
    CALL("Call"),
    SMS("SMS"),
    EMAIL("Email"),
    LINK("Link"),
}

/** What PhishGuard decides to do. */
enum class RiskTier(val label: String) {
    ALLOW("Safe"),
    WARN("Suspicious"),
    BLOCK("Blocked"),
}

/**
 * One piece of evidence. Positive weight raises risk, negative weight lowers it
 * (for example a saved contact).
 */
data class Signal(
    val id: String,
    val weight: Double,
    val reason: String,
)

/** The final answer for one call, SMS, email or link. */
data class Verdict(
    val channel: Channel,
    val score: Double,          // 0.0 (safe) .. 1.0 (certain scam)
    val tier: RiskTier,
    val reasons: List<String>,
    val elapsedMicros: Long,    // how long the decision took on this device
)
