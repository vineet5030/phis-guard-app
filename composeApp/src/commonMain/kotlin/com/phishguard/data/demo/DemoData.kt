package com.phishguard.data.demo

import com.phishguard.core.Channel
import com.phishguard.features.calls.CallInfo
import com.phishguard.features.calls.CallerVerification
import com.phishguard.features.email.EmailInfo
import com.phishguard.features.scoring.PhishGuardEngine
import com.phishguard.features.sms.SmsInfo
import com.phishguard.features.threatlog.ThreatLog

/**
 * Sample calls, texts and emails so the UI has something to show on Windows
 * and on a phone before real traffic arrives. Each one goes through the real
 * engine, so the scores and reasons you see are genuine.
 */
object DemoData {

    /** What [load] did, so the UI can say so. */
    sealed interface LoadResult {
        data class Loaded(val count: Int) : LoadResult
        data class AlreadyLoaded(val count: Int) : LoadResult
    }

    /** Ids of the demo entries currently in the log (so they can be removed without touching anything else). */
    private val demoIds = mutableSetOf<Long>()

    /** Demo entries still in the log. */
    fun loadedCount(): Int = ThreatLog.events.value.count { it.id in demoIds }

    /**
     * Adds the sample entries. Skips if they're already there, so pressing it twice
     * doesn't duplicate them. Your own scans, blocked and trusted numbers are untouched.
     */
    fun load(): LoadResult {
        val present = loadedCount()
        if (present > 0) return LoadResult.AlreadyLoaded(present)
        demoIds.clear()
        addAll()
        return LoadResult.Loaded(demoIds.size)
    }

    /** Removes only the demo entries. Returns how many were removed. */
    fun reset(): Int {
        val ids = demoIds.toSet()
        val removed = ThreatLog.events.value.count { it.id in ids }
        ids.forEach { ThreatLog.remove(it) }
        demoIds.clear()
        return removed
    }

    private fun addAll() {

        sms("VM-HDFCBK", "Rs 2,500 debited from a/c XX1234 on 09-Dec. Not you? Call 1800-202-6161.", "09:02")
        call(CallInfo("+91 98110 22334", isContact = true, verification = CallerVerification.PASSED), "09:15")
        email(
            EmailInfo(
                fromName = "Amazon Orders",
                fromAddress = "order-update@amazon.in",
                subject = "Your order has been shipped",
                authResults = "spf=pass dkim=pass dmarc=pass",
            ),
            "09:40",
        )
        sms("+91 70123 45678", "Hi Mom, this is my new number. My phone broke, can you send me money urgently?", "10:05")
        call(CallInfo("1401234567"), "10:21")
        sms(
            "+91 81234 56789",
            "Dear customer your SBI account will be blocked today. Update KYC immediately: http://sbi-kyc-update.xyz/login",
            "10:42",
        )
        email(
            EmailInfo(
                fromName = "PayPaI Security",
                fromAddress = "security-alert@paypa1-support.com",
                subject = "Urgent: verify your account within 24 hours",
                body = "Click here to restore access https://paypa1-support.com/verify",
                replyTo = "help@mailbox-recovery.top",
                authResults = "spf=softfail dkim=none dmarc=fail",
            ),
            "11:03",
        )
        call(CallInfo("+232 76 123 456"), "11:18")
        sms("+91 99887 66554", "आपका बिजली कनेक्शन आज रात तुरंत काट दिया जाएगा। बिल अपडेट करें bit.ly/3xYz", "11:30")
        call(CallInfo("+91 98765 40001", verification = CallerVerification.FAILED, ownNumber = "+91 98765 43210"), "11:47")
        sms("AD-ACTFIB", "Your OTP for login is 482913. Do not share it with anyone.", "12:05")
        email(
            EmailInfo(
                fromName = "HR Team",
                fromAddress = "hr.payroll2026@gmail.com",
                subject = "Salary revision letter",
                attachments = listOf("Salary_Revision.html"),
            ),
            "12:20",
        )
    }

    private fun sms(sender: String, body: String, time: String) {
        val v = PhishGuardEngine.checkSms(SmsInfo(sender = sender, body = body))
        demoIds += ThreatLog.record(Channel.SMS, sender, body, v, time).id
    }

    private fun call(info: CallInfo, time: String) {
        val v = PhishGuardEngine.checkCall(info)
        demoIds += ThreatLog.record(Channel.CALL, info.number, "Incoming call", v, time).id
    }

    private fun email(info: EmailInfo, time: String) {
        val v = PhishGuardEngine.checkEmail(info)
        demoIds += ThreatLog.record(Channel.EMAIL, "${info.fromName} <${info.fromAddress}>", info.subject, v, time).id
    }
}
