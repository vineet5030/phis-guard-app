package com.phishguard.features.scoring

import com.phishguard.core.Signal
import kotlin.math.min

/**
 * Scam phrases in English, Hinglish and Hindi with a weight each.
 * Add a phrase on its own line to teach PhishGuard a new lure.
 * Matching runs on normalized lower-case text (see TextNormalizer).
 */
object ScamLexicon {

    data class Lure(val phrase: String, val weight: Double, val label: String)

    val lures: List<Lure> = listOf(
        // Bank / KYC
        Lure("kyc", 1.2, "Mentions KYC update"),
        Lure("account blocked", 1.5, "Threatens to block your account"),
        Lure("account will be blocked", 1.5, "Threatens to block your account"),
        Lure("suspended", 0.8, "Says something is suspended"),
        Lure("verify your account", 1.2, "Asks you to verify your account"),
        Lure("account is locked", 1.5, "Says your account is locked"),
        Lure("account locked", 1.5, "Says your account is locked"),
        Lure("verify your password", 2.0, "Asks for your password"),
        Lure("confirm your password", 2.0, "Asks for your password"),
        Lure("enter your password", 2.0, "Asks for your password"),
        Lure("reactivate", 1.0, "Asks you to reactivate something"),
        Lure("upi", 0.4, "Mentions UPI"),
        Lure("update pan", 1.2, "Asks for a PAN update"),
        Lure("aadhaar", 0.4, "Mentions Aadhaar"),
        // Urgency
        Lure("urgent", 0.7, "Pushes urgency"),
        Lure("immediately", 0.6, "Pushes urgency"),
        Lure("within 24 hours", 1.0, "Sets a short deadline"),
        Lure("within 2 hours", 1.0, "Sets a short deadline"),
        Lure("within 1 hour", 1.0, "Sets a short deadline"),
        Lure("within 30 minutes", 1.0, "Sets a short deadline"),
        Lure("last warning", 1.0, "Says it is a last warning"),
        Lure("click here", 0.8, "Asks you to click a link"),
        Lure("click the link", 0.8, "Asks you to click a link"),
        // Prizes and money
        Lure("lottery", 1.5, "Lottery or prize lure"),
        Lure("you have won", 1.5, "Lottery or prize lure"),
        Lure("prize", 1.0, "Lottery or prize lure"),
        Lure("lucky draw", 1.5, "Lottery or prize lure"),
        Lure("congratulations", 0.5, "Opens with \"Congratulations\""),
        Lure("registration fee", 1.5, "Asks for an upfront fee"),
        Lure("processing fee", 1.5, "Asks for an upfront fee"),
        Lure("per day", 0.5, "Promises daily earnings"),
        Lure("cashback", 0.6, "Cashback lure"),
        Lure("refund", 0.6, "Refund lure"),
        Lure("guaranteed return", 1.5, "Promises guaranteed returns"),
        Lure("part time job", 1.2, "Part-time job lure"),
        Lure("work from home", 1.0, "Work-from-home lure"),
        // Bills, couriers, police
        Lure("electricity", 0.8, "Electricity bill lure"),
        Lure("disconnect", 0.8, "Threatens disconnection"),
        Lure("customs", 0.8, "Courier customs lure"),
        Lure("parcel", 0.5, "Parcel or courier lure"),
        Lure("digital arrest", 3.0, "\"Digital arrest\" threat"),
        Lure("cbi ", 1.0, "Claims to be police or CBI"),
        Lure("cyber police", 2.0, "Claims to be police or CBI"),
        Lure("crime branch", 2.0, "Claims to be police or CBI"),
        Lure("case is registered", 1.5, "Says a police case is registered"),
        Lure("case registered", 1.5, "Says a police case is registered"),
        Lure("arrest", 1.5, "Threatens arrest"),
        Lure("money laundering", 1.5, "Money-laundering threat"),
        Lure("warrant", 1.0, "Threatens a warrant"),
        // OTP
        Lure("share otp", 2.0, "Asks you to share an OTP"),
        Lure("share the otp", 2.0, "Asks you to share an OTP"),
        // Reply bait
        Lure("hi mom", 1.5, "\"Hi Mom, new number\" reply bait"),
        Lure("my new number", 1.0, "\"New number\" reply bait"),
        // Hinglish
        Lure("turant", 0.8, "Pushes urgency (Hinglish)"),
        Lure("band ho jayega", 1.5, "Threatens to block (Hinglish)"),
        Lure("bijli", 0.8, "Electricity lure (Hinglish)"),
        Lure("kat jayega", 1.2, "Threatens disconnection (Hinglish)"),
        Lure("inaam", 1.2, "Prize lure (Hinglish)"),
        Lure("jeeta", 1.0, "Prize lure (Hinglish)"),
        Lure("fee bhej", 1.5, "Asks for an upfront fee"),
        Lure("parcel atka", 1.2, "Parcel or courier lure"),
        Lure("address confirm", 0.8, "Asks you to confirm your address"),
        Lure("link kholein", 1.0, "Asks you to open a link (Hinglish)"),
        Lure("link kholo", 1.0, "Asks you to open a link (Hinglish)"),
        Lure("link par click", 1.0, "Asks you to open a link (Hinglish)"),
        Lure("otp batao", 2.0, "Asks you to share an OTP (Hinglish)"),
        Lure("otp bataye", 2.0, "Asks you to share an OTP (Hinglish)"),
        // Hindi
        Lure("तुरंत", 0.8, "Pushes urgency (Hindi)"),
        Lure("बंद हो जाएगा", 1.5, "Threatens to block (Hindi)"),
        Lure("बिजली", 0.8, "Electricity lure (Hindi)"),
        Lure("इनाम", 1.2, "Prize lure (Hindi)"),
        Lure("लॉटरी", 1.5, "Lottery lure (Hindi)"),
        Lure("केवाईसी", 1.2, "Mentions KYC update (Hindi)"),
    )

    /** Phrases alone can't add more than this, so a long newsletter can't max out the score. */
    private const val CAP = 4.0

    fun signals(normalizedText: String): List<Signal> {
        val hits = lures.filter { normalizedText.contains(it.phrase) }
            .distinctBy { it.label }
        if (hits.isEmpty()) return emptyList()
        var budget = CAP
        val out = ArrayList<Signal>(hits.size)
        for (lure in hits.sortedByDescending { it.weight }) {
            if (budget <= 0.0) break
            val w = min(lure.weight, budget)
            budget -= w
            out += Signal("lure:${lure.label}", w, lure.label)
        }
        return out
    }
}
