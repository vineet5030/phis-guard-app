package com.phishguard.features.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.phishguard.core.Alerts
import com.phishguard.core.AndroidClock
import com.phishguard.core.Channel
import com.phishguard.core.ContactLookup
import com.phishguard.features.calls.ContactsCache
import com.phishguard.features.calls.CallStateTracker
import com.phishguard.features.scoring.PhishGuardEngine
import com.phishguard.features.settings.ProtectionSettings
import com.phishguard.features.threatlog.ThreatLog

/**
 * Checks every incoming SMS the moment it arrives and warns about scams.
 * Note: only the phone's default SMS app can hide or delete a message, so
 * PhishGuard warns rather than deletes (see docs/ARCHITECTURE.md).
 */
class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val settings = ProtectionSettings.current
        if (!settings.smsProtection) return

        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        // Long messages arrive in several parts; join them per sender.
        val bySender = parts.filterNotNull().groupBy { it.originatingAddress.orEmpty() }

        for ((sender, pieces) in bySender) {
            val body = pieces.joinToString("") { it.messageBody.orEmpty() }
            val onCallWithUnknown = settings.otpGuard && CallStateTracker.isOnCallWithUnknown(context)
            val verdict = PhishGuardEngine.checkSms(
                SmsInfo(
                    sender = sender,
                    body = body,
                    isContact = if (ContactsCache.isLoaded) ContactsCache.contains(sender) else ContactLookup.isContact(context, sender),
                    onCallWithUnknown = onCallWithUnknown,
                )
            )
            ThreatLog.record(Channel.SMS, sender, body, verdict, AndroidClock.label())
            Alerts.forVerdict(context, verdict, sender)
        }
    }
}
