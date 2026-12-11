package com.phishguard.features.calls

import com.phishguard.core.Channel
import com.phishguard.core.RiskTier
import com.phishguard.core.Verdict
import com.phishguard.features.numbers.NumberHit
import com.phishguard.features.numbers.NumberKind
import com.phishguard.features.scoring.PhishGuardEngine
import com.phishguard.features.scoring.Thresholds
import kotlin.time.TimeSource

/** Which check decided a call. Shown in Logs and in `adb logcat`. */
enum class CallStage(val label: String) {
    BLOCKLIST("Block list"),
    CONTACTS("Saved contact"),
    TRUSTED("Your trusted list"),
    LOCAL_LIST("Local spam list"),
    SCORE("AI number model"),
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
 *  4. local spam list (community reports and saved scores, preloaded in memory)
 *     → its score: ≥ 85% reject if Auto-Drop is on (else warn), 50–84% warn, below 50% allow
 *  5. not on the list → mark it for an online lookup later (in the background) and score it with
 *     the AI number model (NumberModel, a Random Forest) and the safety rules (CallAnalyzer);
 *     the higher of the two decides, with the same thresholds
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
        lookup: (String) -> NumberHit? = { null },
        onMiss: (String) -> Unit = {},
        model: (CallInfo) -> Verdict? = { NumberModel.verdict(NumberModel.features(it)) },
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
                    val hit = lookup(number)
                    if (hit != null) {
                        val v = listVerdict(hit)
                        done(CallStage.LOCAL_LIST, actionFor(v, autoReject), v)
                    } else {
                        onMiss(number)
                        val v = combine(score(info), try { model(info) } catch (e: Throwable) { null })
                        done(CallStage.SCORE, actionFor(v, autoReject), v)
                    }
                }
            }
        } catch (e: Throwable) {
            done(CallStage.ERROR, CallAction.ALLOW, fixed(0.0, RiskTier.ALLOW, "Check failed, so the call was allowed"))
        }
    }

    /** The higher of the rules and the AI model decides; the reasons of both are kept, the decider's first. */
    fun combine(rules: Verdict, ai: Verdict?): Verdict {
        if (ai == null) return rules
        val (first, second) = if (ai.score >= rules.score) ai to rules else rules to ai
        val extra = if (second.score >= Thresholds.WARN || second === rules) second.reasons else emptyList()
        return first.copy(reasons = (first.reasons + extra).distinct())
    }

    private fun actionFor(v: Verdict, autoReject: Boolean): CallAction = when (v.tier) {
        RiskTier.BLOCK -> if (autoReject) CallAction.REJECT else CallAction.WARN
        RiskTier.WARN -> CallAction.WARN
        RiskTier.ALLOW -> CallAction.ALLOW
    }

    private fun listVerdict(hit: NumberHit): Verdict {
        val tier = when {
            hit.score >= Thresholds.BLOCK -> RiskTier.BLOCK
            hit.score >= Thresholds.WARN -> RiskTier.WARN
            else -> RiskTier.ALLOW
        }
        val reason = when (hit.kind) {
            NumberKind.COMMUNITY -> "On the community spam list" + when { hit.reports == 1 -> " (1 report)"; hit.reports > 1 -> " (${hit.reports} reports)"; else -> "" }
            NumberKind.CACHE -> "Score saved from an earlier check of this number"
            NumberKind.TEST -> "On the test spam list (made-up numbers for the speed test)"
            NumberKind.REPORTED -> "You reported this number as spam" + if (hit.reports > 1) " (${hit.reports} times)" else ""
        }
        return Verdict(Channel.CALL, hit.score, tier, listOf(reason), 0)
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
