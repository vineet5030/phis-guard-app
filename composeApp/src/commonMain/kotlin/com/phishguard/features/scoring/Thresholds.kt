package com.phishguard.features.scoring

/** Tune how strict PhishGuard is. Scores are 0.0 .. 1.0. */
object Thresholds {
    /** At or above this the item is blocked (call rejected, SMS flagged as scam). */
    const val BLOCK = 0.85

    /** At or above this the user sees a "Suspicious" warning. */
    const val WARN = 0.50

    /**
     * Starting point before any evidence. With -3.0 an item with no signals
     * scores about 0.05, and roughly +3.0 of evidence reaches the warning line.
     */
    const val BIAS = -3.0
}
