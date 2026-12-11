package com.phishguard.features.sms

import com.phishguard.core.Signal
import com.phishguard.features.blocklist.Blocklist
import com.phishguard.features.links.BrandRegistry
import com.phishguard.features.links.UrlAnalyzer
import com.phishguard.features.scoring.ScamLexicon
import com.phishguard.features.scoring.TextModel
import com.phishguard.features.scoring.TextNormalizer
import kotlin.math.min

/** One incoming text message. */
data class SmsInfo(
    val sender: String,
    val body: String,
    val isContact: Boolean = false,
    /** True when the phone is on a call with a number that is not a contact (OTP guard). */
    val onCallWithUnknown: Boolean = false,
)

object SmsAnalyzer {

    /** Indian registered business headers look like "VM-HDFCBK" or "AD-AIRTEL-S". */
    private val dltHeader = Regex("""^[A-Za-z]{2}-[A-Za-z0-9]{3,9}(-[A-Za-z])?$""")
    private val otpCode = Regex("""\b\d{4,8}\b""")
    private val otpWords = listOf("otp", "one time password", "verification code", "code is", "ओटीपी")

    fun isOtpMessage(normalizedText: String): Boolean =
        otpCode.containsMatchIn(normalizedText) && otpWords.any { normalizedText.contains(it) }

    fun analyze(info: SmsInfo): List<Signal> {
        val out = ArrayList<Signal>()
        val norm = TextNormalizer.normalize(info.body)
        val text = norm.text
        val senderDigits = Blocklist.normalizeNumber(info.sender)
        val fromPersonalNumber = senderDigits.length == 10 && info.sender.none { it.isLetter() }

        if (info.isContact) out += Signal("sms:contact", -4.0, "From a saved contact")
        if (Blocklist.isTrustedNumber(info.sender)) out += Signal("sms:trusted", -6.0, "You marked this sender as safe")
        if (senderDigits.isNotEmpty() && Blocklist.isBlockedNumber(info.sender)) {
            out += Signal("sms:blocked", 8.0, "Sender is on your block list")
        }
        if (dltHeader.matches(info.sender.trim())) {
            out += Signal("sms:dlt", -1.0, "Sent by a registered business header")
        }

        if (norm.mixedScriptCount > 0) {
            out += Signal("text:lookalike", min(1.0 + 0.5 * norm.mixedScriptCount, 3.0), "Uses look-alike letters to hide words")
        }
        if (norm.zeroWidthCount > 0) {
            out += Signal("text:invisible", 1.5, "Contains invisible characters to dodge filters")
        }

        out += ScamLexicon.signals(text)

        val urls = UrlAnalyzer.extractUrls(text)
        for (url in urls) out += UrlAnalyzer.analyzeUrl(url)
        if (urls.isNotEmpty() && fromPersonalNumber && !info.isContact) {
            out += Signal("sms:link_from_unknown", 0.7, "Link sent from an unknown personal number")
            if (BrandRegistry.brandIn(text) != null) {
                out += Signal("sms:brand_from_personal", 1.5, "Claims to be a bank or company but comes from a personal number")
            }
        }

        if (isOtpMessage(text) && info.onCallWithUnknown) {
            out += Signal("sms:otp_during_call", 5.0, "OTP arrived while you're on a call with an unknown number. Never read it out.")
        }
        TextModel.signal(text)?.let { ai -> if (ai.weight >= 0 || out.none { it.weight >= 1.0 }) out += ai }
        return out
    }
}
