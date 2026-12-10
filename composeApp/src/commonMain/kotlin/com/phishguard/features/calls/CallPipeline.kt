package com.phishguard.features.calls

import com.phishguard.core.Channel
import com.phishguard.core.RiskTier
import com.phishguard.core.Verdict
import com.phishguard.features.scoring.PhishGuardEngine
import kotlin.time.TimeSource

/** Which check decided a call. Shown in Logs and in `adb logcat`. */
enum class CallStage(val label: String) {
    BLOCKLIST("Block list"),
    CONTACTS("Saved contact"),
    TRUSTED("Your trusted list"),
    SCORE("Risk score"),
    HIDDEN("Hidden number"),
    ERROR("Error, allowed to be safe"),
}

/** What to do with the call. */
enum class CallAction { ALLOW, WARN, REJECT }

data class CallDecision(
    val stage: CallStage,
    val action: CallAction,
    val verdict: Verdict,
    /** Time for the whole decision, in microseconds. */
    val micros: Long,
)

/**
 * The real-time call path. Runs on the device with no network, in order:
 *  1. block list   → reject (your own choice, always honoured)
 *  2. saved contact → allow
 *  3. trusted list ("Not spam") → allow
 *  4. everything else → the on-device risk score (reject ≥ 85% if Auto-Drop is on, warn 50–84%)
 * Any exception at any stage → ALLOW. A bug must never block a real call.
 *
 * The lookups are passed in, so the same code runs in tests and on the phone.
 */
object CallPipeline {

    fun decide(
        info: CallInfo,
        isBlocked: (String) -> Boolean,
        isContact: (String) -> Boolean,
        isTrusted: (String) -> Boolean,
        autoReject: Boolean,
        score: (CallInfo) -> Verdict = { PhishGuardEngine.checkCall(it) },
    ): CallDecision {
        val start = TimeSource.Monotonic.markNow()
        fun done(stage: CallStage, action: CallAction, verdict: Verdict): CallDecision {
            val us = start.elapsedNow().inWholeMicroseconds
            return CallDecision(stage, action, verdict.copy(elapsedMicros = us), us)
        }
        return try {
            val number = info.number.trim()
            when {
                number.isEmpty() -> {
                    val v = score(info)
                    done(CallStage.HIDDEN, actionFor(v, autoReject), v)
                }
                isBlocked(number) ->
                    done(CallStage.BLOCKLIST, CallAction.REJECT, fixed(1.0, RiskTier.BLOCK, "Number is on your block list"))
                isContact(number) ->
                    done(CallStage.CONTACTS, CallAction.ALLOW, fixed(0.0, RiskTier.ALLOW, "Saved in your contacts"))
                isTrusted(number) ->
                    done(CallStage.TRUSTED, CallAction.ALLOW, fixed(0.0, RiskTier.ALLOW, "You marked this number as safe"))
                else -> {
                    val v = score(info)
                    done(CallStage.SCORE, actionFor(v, autoReject), v)
                }
            }
        } catch (e: Throwable) {
            done(CallStage.ERROR, CallAction.ALLOW, fixed(0.0, RiskTier.ALLOW, "Check failed, so the call was allowed"))
        }
    }

    private fun actionFor(v: Verdict, autoReject: Boolean): CallAction = when (v.tier) {
        RiskTier.BLOCK -> if (autoReject) CallAction.REJECT else CallAction.WARN
        RiskTier.WARN -> CallAction.WARN
        RiskTier.ALLOW -> CallAction.ALLOW
    }

    private fun fixed(score: Double, tier: RiskTier, reason: String) =
        Verdict(Channel.CALL, score, tier, listOf(reason), 0)

    /** One line for logcat and the log entry, e.g. "Rejected · Block list · 0.04 ms". */
    fun summary(d: CallDecision): String {
        val what = when (d.action) { CallAction.REJECT -> "Rejected"; CallAction.WARN -> "Rang with warning"; CallAction.ALLOW -> "Allowed" }
        val ms = d.micros / 1000.0
        val time = if (ms < 1) "${(d.micros / 10) / 100.0} ms" else "${(d.micros / 100) / 10.0} ms"
        return "$what · ${d.stage.label} · $time"
    }
}
