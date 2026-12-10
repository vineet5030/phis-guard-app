package com.phishguard.features.scoring

import com.phishguard.core.Channel
import com.phishguard.core.Signal
import com.phishguard.core.Verdict
import com.phishguard.features.calls.CallAnalyzer
import com.phishguard.features.calls.CallInfo
import com.phishguard.features.email.EmailAnalyzer
import com.phishguard.features.email.EmailInfo
import com.phishguard.features.links.UrlAnalyzer
import com.phishguard.features.sms.SmsAnalyzer
import com.phishguard.features.sms.SmsInfo
import kotlin.time.TimeSource

/**
 * The single entry point every part of the app uses.
 * Everything runs on the device, with no network call, so each decision
 * takes well under 5 ms. The tests check this.
 */
object PhishGuardEngine {

    fun checkCall(info: CallInfo): Verdict = timed(Channel.CALL) { CallAnalyzer.analyze(info) }

    fun checkSms(info: SmsInfo): Verdict = timed(Channel.SMS) { SmsAnalyzer.analyze(info) }

    fun checkEmail(info: EmailInfo): Verdict = timed(Channel.EMAIL) { EmailAnalyzer.analyze(info) }

    fun checkLink(url: String): Verdict = timed(Channel.LINK) { UrlAnalyzer.analyzeUrl(url) }

    /**
     * For the "Check" screen: the user pastes anything and we guess what it is.
     * A phone number is checked as a call, a lone link as a link, anything else as an SMS.
     */
    fun checkAnything(input: String): Verdict {
        val trimmed = input.trim()
        val digits = trimmed.filter { it.isDigit() }
        val looksLikeNumber = trimmed.isNotEmpty() &&
            trimmed.all { it.isDigit() || it in "+-() " } && digits.length in 3..15
        return when {
            looksLikeNumber -> checkCall(CallInfo(number = trimmed))
            !trimmed.contains(' ') && UrlAnalyzer.extractUrls(trimmed).size == 1 -> checkLink(trimmed)
            else -> checkSms(SmsInfo(sender = "Unknown", body = trimmed))
        }
    }

    private inline fun timed(channel: Channel, analyze: () -> List<Signal>): Verdict {
        val mark = TimeSource.Monotonic.markNow()
        val signals = analyze()
        val verdict = ScoringEngine.score(channel, signals)
        return verdict.copy(elapsedMicros = mark.elapsedNow().inWholeMicroseconds)
    }
}
