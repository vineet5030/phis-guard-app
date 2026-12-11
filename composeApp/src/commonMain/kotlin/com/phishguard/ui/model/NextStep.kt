package com.phishguard.ui.model

import com.phishguard.core.Channel
import com.phishguard.core.RiskTier
import com.phishguard.core.Verdict

/** "What should I do now?" advice for a verdict. Edit the wording here. */
object NextStep {
    fun of(v: Verdict): String = when (v.tier) {
        RiskTier.ALLOW -> if (RiskWording.isLowRisk(v)) {
            "Probably fine. Still, never share an OTP, PIN or password because a message or caller asks."
        } else {
            "No action needed."
        }
        RiskTier.WARN, RiskTier.BLOCK -> when (v.channel) {
            Channel.CALL -> "Don't call back and never share OTPs, PINs or card details on a call. If you know this caller, tap Not spam."
            Channel.SMS -> if (v.reasons.any { "lottery" in it.lowercase() || "prize" in it.lowercase() })
                "Don't call, reply or pay any \"fee\": real prizes never ask you to pay first. Lost money? Call 1930 or report at cybercrime.gov.in."
            else
                "Don't tap links or reply. Banks never ask for KYC or OTP by SMS. Lost money? Call 1930 or report at cybercrime.gov.in."
            Channel.LINK -> "Don't open it. Type the bank's or shop's address yourself, or use its official app."
            Channel.EMAIL -> "Don't open attachments or sign in from this email. Mark it as spam in your mail app."
        }
    }
}
