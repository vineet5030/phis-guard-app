package com.phishguard.features.calls

import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import android.telecom.Connection
import com.phishguard.core.Alerts
import com.phishguard.core.AndroidClock
import com.phishguard.core.Channel
import com.phishguard.core.ContactLookup
import com.phishguard.core.RiskTier
import com.phishguard.features.blocklist.Blocklist
import com.phishguard.features.scoring.PhishGuardEngine
import com.phishguard.features.settings.ProtectionSettings
import com.phishguard.features.threatlog.ThreatLog

/**
 * Android calls this before an unknown incoming call rings (needs the
 * "Caller ID & spam" role, which the app asks for in Settings).
 * We must answer quickly; our check takes well under 5 ms.
 */
class PhishCallScreeningService : CallScreeningService() {

    override fun onScreenCall(details: Call.Details) {
        val settings = ProtectionSettings.current
        if (details.callDirection != Call.Details.DIRECTION_INCOMING || !settings.callProtection) {
            respondToCall(details, CallResponse.Builder().build())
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
        val isContact = ContactLookup.isContact(this, number)
        val earlierCalls = CallStateTracker.noteIncoming(Blocklist.normalizeNumber(number))
        if (!isContact) CallStateTracker.markUnknownCall()

        val verdict = PhishGuardEngine.checkCall(
            CallInfo(
                number = number,
                isContact = isContact,
                verification = verification,
                callsFromNumberLast10Min = earlierCalls,
            )
        )

        val reject = verdict.tier == RiskTier.BLOCK && settings.autoRejectCalls
        val response = CallResponse.Builder().apply {
            if (reject) {
                setDisallowCall(true)
                setRejectCall(true)
                setSkipNotification(true)
            }
        }.build()
        respondToCall(details, response)

        // Log and notify after answering Android, so the decision is never delayed.
        val shown = number.ifEmpty { "Hidden number" }
        ThreatLog.record(Channel.CALL, shown, if (reject) "Call rejected" else "Incoming call", verdict, AndroidClock.label())
        Alerts.forVerdict(this, verdict, shown)
    }
}
