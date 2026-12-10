package com.phishguard.features.calls

import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import android.telecom.Connection
import android.util.Log
import com.phishguard.core.Alerts
import com.phishguard.core.AndroidClock
import com.phishguard.core.Channel
import com.phishguard.core.ContactLookup
import com.phishguard.features.blocklist.Blocklist
import com.phishguard.features.numbers.NumberLists
import com.phishguard.features.settings.ProtectionSettings
import com.phishguard.features.threatlog.ThreatLog

/**
 * Android asks this service about each incoming call before it rings (needs the
 * "Caller ID & spam" role; Settings → Permissions asks for it). Android gives us about
 * 5 seconds; the pipeline answers in well under 10 ms with no network.
 *
 * Order: block list → saved contacts → trusted list → local spam list → risk score (see [CallPipeline]).
 * Fail-open: if anything goes wrong, the call is allowed.
 */
class PhishCallScreeningService : CallScreeningService() {

    override fun onScreenCall(details: Call.Details) {
        var answered = false
        fun answer(response: CallResponse) {
            if (answered) return
            answered = true
            respondToCall(details, response)
        }
        val allow = CallResponse.Builder().build()

        try {
            val settings = ProtectionSettings.current
            if (details.callDirection != Call.Details.DIRECTION_INCOMING || !settings.callProtection) {
                answer(allow)
                return
            }

            val number = details.handle?.schemeSpecificPart.orEmpty()
            val verification = if (Build.VERSION.SDK_INT >= 30) {
                when (details.callerNumberVerificationStatus) {
                    Connection.VERIFICATION_STATUS_PASSED -> CallerVerification.PASSED
                    Connection.VERIFICATION_STATUS_FAILED -> CallerVerification.FAILED
                    else -> CallerVerification.NOT_VERIFIED
                }
            } else {
                CallerVerification.NOT_VERIFIED
            }
            val key = Blocklist.normalizeNumber(number)
            val earlierCalls = CallStateTracker.noteIncoming(key)

            // In-memory contacts; only if the cache isn't ready yet do we query the database.
            val isContact: (String) -> Boolean = { n ->
                if (ContactsCache.isLoaded) ContactsCache.contains(n) else ContactLookup.isContact(this, n)
            }
            // Normally loaded seconds after start-up. If Android started the app just for this call,
            // wait up to 1.5 s for the local spam list (Android allows about 5 s).
            var waitedMs = 0
            while (!NumberLists.isLoaded && waitedMs < 1500) { Thread.sleep(10); waitedMs += 10 }

            val decision = CallPipeline.decide(
                info = CallInfo(number = number, verification = verification, callsFromNumberLast10Min = earlierCalls),
                isBlocked = Blocklist::isBlockedNumber,
                isContact = isContact,
                isTrusted = Blocklist::isTrustedNumber,
                autoReject = settings.autoRejectCalls,
                lookup = NumberLists::lookup,
                onMiss = NumberLists::markForLookup,
            )

            val reject = decision.action == CallAction.REJECT
            answer(
                CallResponse.Builder().apply {
                    if (reject) {
                        setDisallowCall(true)
                        setRejectCall(true)
                        setSkipNotification(true)
                    }
                }.build(),
            )

            // Log and notify only after Android has its answer, so the decision is never delayed.
            CallStats.record(decision)
            if (decision.stage != CallStage.CONTACTS && decision.stage != CallStage.TRUSTED) CallStateTracker.markUnknownCall()
            val summary = CallPipeline.summary(decision)
            Log.i(TAG, "call ${mask(key)}: $summary (stage=${decision.stage}, micros=${decision.micros}" +
                (if (waitedMs > 0) ", waited ${waitedMs} ms for the spam list" else "") + ")")
            val shown = number.ifEmpty { "Hidden number" }
            ThreatLog.record(Channel.CALL, shown, summary, decision.verdict, AndroidClock.label())
            // Numbers you blocked yourself are rejected silently; scored scams get a notification.
            if (decision.action != CallAction.ALLOW && decision.stage != CallStage.BLOCKLIST) Alerts.forVerdict(this, decision.verdict, shown)
        } catch (e: Throwable) {
            Log.e(TAG, "call screening failed; allowing the call", e)
            answer(allow)
        }
    }

    /** Never print full numbers to the system log: "98xxxxxx10". */
    private fun mask(key: String) = if (key.length <= 4) "****" else key.take(2) + "x".repeat(key.length - 4) + key.takeLast(2)

    private companion object {
        const val TAG = "PhishGuard"
    }
}
