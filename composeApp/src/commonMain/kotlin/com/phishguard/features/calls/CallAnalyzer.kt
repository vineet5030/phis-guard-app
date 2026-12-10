package com.phishguard.features.calls

import com.phishguard.core.Signal
import com.phishguard.features.blocklist.Blocklist
import kotlin.math.min

/** Caller-ID check done by the mobile network (STIR/SHAKEN on Android 11+). */
enum class CallerVerification { PASSED, FAILED, NOT_VERIFIED }

/** What we know about an incoming call before it rings. */
data class CallInfo(
    val number: String,
    val isContact: Boolean = false,
    val verification: CallerVerification = CallerVerification.NOT_VERIFIED,
    val ownNumber: String? = null,
    val callsFromNumberLast10Min: Int = 0,
)

/**
 * Scores an incoming call from its number and metadata alone.
 * The phone never lets an app hear the audio before it rings, and we don't want to.
 */
object CallAnalyzer {

    /** Country codes often seen in one-ring "call me back" (wangiri) scams. */
    private val wangiriPrefixes = listOf(
        "+232", "+225", "+252", "+216", "+234", "+222", "+269",
        "+675", "+677", "+881", "+882", "+883",
    )

    fun analyze(info: CallInfo): List<Signal> {
        val out = ArrayList<Signal>()
        val raw = info.number.trim()
        val n = Blocklist.normalizeNumber(raw)

        if (n.isEmpty()) {
            out += Signal("call:hidden", 1.5, "Caller hid their number")
            return out
        }
        if (info.isContact) out += Signal("call:contact", -10.0, "Saved in your contacts")
        if (Blocklist.isTrustedNumber(n)) out += Signal("call:trusted", -8.0, "You marked this number as safe")
        if (Blocklist.isBlockedNumber(n)) out += Signal("call:blocked", 8.0, "Number is on your block list")

        val reports = Blocklist.reportCount(n)
        if (reports > 0) {
            out += Signal("call:reports", min(reports * 0.75, 4.0), "Reported as spam $reports time(s)")
        }

        if (info.verification == CallerVerification.FAILED) {
            out += Signal("call:spoofed", 3.0, "Network says the caller ID is fake (verification failed)")
        }

        val international = raw.startsWith("+") && !raw.startsWith("+91")
        val compact = raw.replace(" ", "").replace("-", "")
        when {
            international && wangiriPrefixes.any { compact.startsWith(it) } ->
                out += Signal("call:wangiri", 2.5, "Country code often used in one-ring scams")
            international ->
                out += Signal("call:international", 0.8, "International number")
        }

        if (!international) {
            if (n.startsWith("140")) {
                out += Signal("call:telemarketing", 2.0, "Telemarketing number series (140)")
            }
            if (n.startsWith("1600")) {
                out += Signal("call:service_series", -1.5, "Registered bank/service number series (1600)")
            }
        }

        val own = info.ownNumber?.let { Blocklist.normalizeNumber(it) }
        if (own != null && own.length == 10 && n.length == 10 && own != n && own.take(6) == n.take(6)) {
            out += Signal("call:neighbor_spoof", 1.5, "Looks like your own number (neighbour spoofing)")
        }

        if (info.callsFromNumberLast10Min >= 3) {
            out += Signal("call:burst", 1.0, "Called you many times in a few minutes")
        }
        return out
    }
}
