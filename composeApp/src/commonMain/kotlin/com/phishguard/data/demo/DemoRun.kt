package com.phishguard.data.demo

import com.phishguard.core.RiskTier
import com.phishguard.core.Verdict
import com.phishguard.core.phoneKey
import com.phishguard.features.calls.CallAction
import com.phishguard.features.calls.CallInfo
import com.phishguard.features.calls.CallPipeline
import com.phishguard.features.calls.CallStage
import com.phishguard.features.calls.NumberModel
import com.phishguard.features.email.EmailInfo
import com.phishguard.features.numbers.NumberHit
import com.phishguard.features.numbers.NumberKind
import com.phishguard.features.scoring.PhishGuardEngine
import com.phishguard.features.sms.SmsInfo

/**
 * Demo mode (phase 10): runs the competition pack's demo numbers and sample messages through the
 * real call pipeline and the real message checks, and shows each one's stage, decision, score,
 * reason and time. It uses its own made-up lists (demo contacts, demo block list, demo community
 * list) and never reads or changes the user's own lists, logs or settings.
 */
object DemoRun {

    /** One demo number from data/demo_numbers.csv, with the made-up behaviour the scenario describes. */
    data class DemoNumber(
        val number: String, val label: String, val expectedStage: String, val expectedDecision: String, val note: String,
        val features: FloatArray? = null,
    )

    data class DemoMessage(val channel: String, val language: String, val text: String, val label: String, val scamType: String)

    data class CallRow(val demo: DemoNumber, val stage: String, val decision: String, val verdict: Verdict, val micros: Long, val markedForLookup: Boolean) {
        val passed get() = stage == demo.expectedStage && decision == demo.expectedDecision
    }

    data class MessageRow(val demo: DemoMessage, val verdict: Verdict, val micros: Long) {
        val flagged get() = verdict.tier != RiskTier.ALLOW
        val passed get() = flagged == (demo.label == "phishing")
    }

    private const val U = NumberModel.UNKNOWN
    private fun f(n: String, cph: Float = U, people: Float = U, secs: Float = U, night: Float = U, back: Float = U) =
        NumberModel.features(n, cph, people, secs, night, back)

    val numbers = listOf(
        DemoNumber("+919000000001", "saved_contact", "contacts", "allow", "Pre-saved contact \"Mom (demo)\""),
        DemoNumber("+919000000002", "saved_contact", "contacts", "allow", "Pre-saved contact \"Teacher (demo)\""),
        DemoNumber("+919000000011", "blocklisted", "blocklist", "reject", "User blocked this number earlier"),
        DemoNumber("+919000000012", "blocklisted", "blocklist", "reject", "Repeat caller blocked by user"),
        DemoNumber("1400000001", "telemarketing_series", "ai_score", "reject", "140 series, calling thousands of people",
            f("1400000001", cph = 6f, people = 60f, secs = 14f, back = 0.02f)),
        DemoNumber("+929000000021", "foreign_voip", "ai_score", "reject", "Unknown country code, short calls",
            f("+929000000021", cph = 4f, secs = 15f)),
        DemoNumber("+919000000031", "community_reported", "cache", "reject", "Reported spam by many demo users"),
        DemoNumber("+919000000041", "unknown_medium", "ai_score", "warn", "Borderline: new number, odd hours",
            f("+919000000041", night = 0.7f)),
        DemoNumber("+919000000042", "unknown_medium", "ai_score", "warn", "Short repeated calls to many users",
            f("+919000000042", cph = 1.5f, people = 12f)),
        DemoNumber("+919000000051", "unknown_clean", "ai_score", "allow", "Normal mobile number, daytime",
            f("+919000000051", cph = 0.3f, secs = 120f, night = 0f, back = 0.6f)),
        DemoNumber("+919000000052", "unknown_clean", "ai_score", "allow", "Delivery-style call, not reported",
            f("+919000000052", cph = 1.5f, people = 8f, secs = 40f, night = 0.05f)),
        DemoNumber("+919000000061", "not_in_cache", "background", "allow", "Cache miss: allow now, look up later"),
    )

    val messages = listOf(
        DemoMessage("sms", "en", "Your bank account will be blocked today. Update your KYC now at http://secure-kyc-update.example/login", "phishing", "fake_kyc"),
        DemoMessage("sms", "en", "Dear customer, your UPI is suspended. Click http://upi-verify.example to reactivate within 2 hours", "phishing", "upi_fraud"),
        DemoMessage("sms", "hinglish", "Aapka parcel atka hua hai. Address confirm karne ke liye link kholein http://courier-track.example", "phishing", "fake_courier"),
        DemoMessage("sms", "hi", "आपका खाता आज बंद हो जाएगा। तुरंत KYC अपडेट करें http://kyc-help.example", "phishing", "fake_kyc"),
        DemoMessage("whatsapp", "en", "This is the cyber police. A case is registered against your Aadhaar. Video call us now to avoid arrest.", "phishing", "digital_arrest"),
        DemoMessage("whatsapp", "hinglish", "Congratulations! Aapne lucky draw jeeta hai. Prize lene ke liye fee bhejein", "phishing", "prize_scam"),
        DemoMessage("whatsapp", "en", "Work from home, earn 5000 per day. Send your details and a small registration fee", "phishing", "job_scam"),
        DemoMessage("email", "en", "Your account is locked. Verify your password here: http://mail-secure-check.example", "phishing", "credential_phishing"),
        DemoMessage("sms", "en", "Your OTP for login is 482913. Do not share it with anyone.", "legit", "otp"),
        DemoMessage("sms", "en", "Your order has been shipped and will arrive tomorrow. Track in the app.", "legit", "order_update"),
        DemoMessage("sms", "hinglish", "Kal 5 baje milte hain, theek hai?", "legit", "personal"),
        DemoMessage("whatsapp", "en", "Hey, are we still on for the project meeting at 4?", "legit", "personal"),
        DemoMessage("email", "en", "Your monthly statement is ready. Log in to the official app to view it.", "legit", "statement"),
    )

    private val demoContacts = setOf(phoneKey("+919000000001"), phoneKey("+919000000002"))
    private val demoBlocked = setOf(phoneKey("+919000000011"), phoneKey("+919000000012"))
    private val demoCommunity = mapOf(phoneKey("+919000000031") to NumberHit(NumberKind.COMMUNITY, 0.95, 23))

    /** Runs every demo number through the real pipeline (Auto-Drop on, as in the brief). */
    fun runCalls(): List<CallRow> = numbers.map { d ->
        var marked = false
        val res = CallPipeline.decide(
            CallInfo(d.number),
            isBlocked = { phoneKey(it) in demoBlocked },
            isContact = { phoneKey(it) in demoContacts },
            isTrusted = { false },
            autoReject = true,
            lookup = { demoCommunity[phoneKey(it)] },
            onMiss = { marked = true },
            model = { info -> NumberModel.verdict(d.features ?: NumberModel.features(info)) },
        )
        val stage = when (res.stage) {
            CallStage.BLOCKLIST -> "blocklist"
            CallStage.CONTACTS, CallStage.TRUSTED -> "contacts"
            CallStage.LOCAL_LIST -> "cache"
            CallStage.SCORE -> if (d.features == null && marked && res.action == CallAction.ALLOW) "background" else "ai_score"
            else -> res.stage.name.lowercase()
        }
        val decision = when (res.action) { CallAction.REJECT -> "reject"; CallAction.WARN -> "warn"; CallAction.ALLOW -> "allow" }
        CallRow(d, stage, decision, res.verdict, res.micros, marked)
    }

    /** Runs every sample message through the same check the SMS receiver / notification reader uses. */
    fun runMessages(): List<MessageRow> = messages.map { m ->
        val v = when (m.channel) {
            "email" -> PhishGuardEngine.checkEmail(EmailInfo(fromName = "Demo sender", fromAddress = "demo@example.com", subject = "", body = m.text))
            else -> PhishGuardEngine.checkSms(SmsInfo(sender = if (m.channel == "whatsapp") "Unknown WhatsApp contact" else "+919800000000", body = m.text))
        }
        MessageRow(m, v, v.elapsedMicros)
    }
}
