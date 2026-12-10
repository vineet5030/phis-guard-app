package com.phishguard

import com.phishguard.core.RiskTier
import com.phishguard.features.blocklist.Blocklist
import com.phishguard.features.calls.CallInfo
import com.phishguard.features.calls.CallerVerification
import com.phishguard.features.email.EmailInfo
import com.phishguard.features.links.BrandRegistry
import com.phishguard.features.links.UrlAnalyzer
import com.phishguard.features.scoring.PhishGuardEngine
import com.phishguard.features.scoring.TextNormalizer
import com.phishguard.features.sms.SmsInfo
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EngineTest {

    @BeforeTest
    fun reset() = Blocklist.clearAll()

    // ---------- Text tricks ----------

    @Test
    fun normalizerUndoesLookAlikesAndInvisibleCharacters() {
        val r = TextNormalizer.normalize("Uрdate K​YC on PаyPal")   // Cyrillic р and а, zero-width space
        assertEquals("update kyc on paypal", r.text)
        assertEquals(2, r.mixedScriptCount)
        assertEquals(1, r.zeroWidthCount)
    }

    @Test
    fun plainHindiIsNotCountedAsTrickery() {
        val r = TextNormalizer.normalize("आपका खाता बंद हो जाएगा")
        assertEquals(0, r.mixedScriptCount)
    }

    // ---------- Links ----------

    @Test
    fun registrableDomainHandlesIndianSuffixes() {
        assertEquals("sbi.co.in", BrandRegistry.registrableDomain("retail.onlinesbi.sbi.co.in"))
        assertEquals("hdfcbank.com", BrandRegistry.registrableDomain("netbanking.hdfcbank.com"))
        assertEquals("hdfcbank.bank.in", BrandRegistry.registrableDomain("www.hdfcbank.bank.in"))
    }

    @Test
    fun realBankLinkIsSafe() {
        val v = PhishGuardEngine.checkLink("https://netbanking.hdfcbank.com/login")
        assertEquals(RiskTier.ALLOW, v.tier)
    }

    @Test
    fun fakeBankLinkIsCaught() {
        val v = PhishGuardEngine.checkLink("http://hdfc-kyc-update.xyz/login")
        assertTrue(v.tier != RiskTier.ALLOW, "expected warning or block, got ${v.tier} ${v.score}")
        assertTrue(v.reasons.any { it.contains("HDFC") })
    }

    @Test
    fun digitLookalikeDomainIsCaught() {
        val v = PhishGuardEngine.checkLink("https://paypa1-secure.com")
        assertTrue(v.reasons.any { it.contains("PAYPAL") })
    }

    @Test
    fun extractsLinksFromText() {
        val urls = UrlAnalyzer.extractUrls("Pay now at bit.ly/abc, or visit https://example.com/x.")
        assertEquals(listOf("https://example.com/x", "bit.ly/abc").sorted(), urls.sorted())
    }

    // ---------- SMS ----------

    @Test
    fun kycScamSmsIsBlocked() {
        val v = PhishGuardEngine.checkSms(
            SmsInfo("+91 81234 56789", "Dear customer your SBI account will be blocked today. Update KYC immediately: http://sbi-kyc-update.xyz/login")
        )
        assertEquals(RiskTier.BLOCK, v.tier, "score=${v.score} reasons=${v.reasons}")
    }

    @Test
    fun normalBankAlertIsSafe() {
        val v = PhishGuardEngine.checkSms(
            SmsInfo("VM-HDFCBK", "Rs 2,500 debited from a/c XX1234 on 09-Dec. Not you? Call 1800-202-6161.")
        )
        assertEquals(RiskTier.ALLOW, v.tier, "score=${v.score} reasons=${v.reasons}")
    }

    @Test
    fun otpDuringUnknownCallIsFlagged() {
        val msg = SmsInfo("AD-ICICIB", "Your OTP for transaction is 482913.", onCallWithUnknown = true)
        val v = PhishGuardEngine.checkSms(msg)
        assertTrue(v.tier != RiskTier.ALLOW, "score=${v.score}")
        val calm = PhishGuardEngine.checkSms(msg.copy(onCallWithUnknown = false))
        assertEquals(RiskTier.ALLOW, calm.tier)
    }

    @Test
    fun messageFromContactStaysSafe() {
        val v = PhishGuardEngine.checkSms(SmsInfo("+91 98110 22334", "Urgent! call me immediately", isContact = true))
        assertEquals(RiskTier.ALLOW, v.tier)
    }

    // ---------- Calls ----------

    @Test
    fun contactCallIsSafe() {
        val v = PhishGuardEngine.checkCall(CallInfo("+91 98110 22334", isContact = true))
        assertEquals(RiskTier.ALLOW, v.tier)
    }

    @Test
    fun spoofedNeighbourCallIsFlagged() {
        val v = PhishGuardEngine.checkCall(
            CallInfo("+91 98765 40001", verification = CallerVerification.FAILED, ownNumber = "+91 98765 43210")
        )
        assertTrue(v.tier != RiskTier.ALLOW, "score=${v.score}")
    }

    @Test
    fun blockedNumberIsBlockedAndTrustOverrides() {
        Blocklist.blockNumber("+91 70000 11111")
        assertEquals(RiskTier.BLOCK, PhishGuardEngine.checkCall(CallInfo("07000011111")).tier)
        Blocklist.trustNumber("7000011111")
        assertEquals(RiskTier.ALLOW, PhishGuardEngine.checkCall(CallInfo("+917000011111")).tier)
    }

    // ---------- Email ----------

    @Test
    fun spoofedPaypalEmailIsBlocked() {
        val v = PhishGuardEngine.checkEmail(
            EmailInfo(
                fromName = "PayPal Security",
                fromAddress = "security-alert@paypa1-support.com",
                subject = "Urgent: verify your account within 24 hours",
                replyTo = "help@mailbox-recovery.top",
                authResults = "spf=softfail dkim=none dmarc=fail",
            )
        )
        assertEquals(RiskTier.BLOCK, v.tier, "score=${v.score} reasons=${v.reasons}")
    }

    @Test
    fun genuineAmazonEmailIsSafe() {
        val v = PhishGuardEngine.checkEmail(
            EmailInfo("Amazon Orders", "order-update@amazon.in", "Your order has been shipped", authResults = "spf=pass dkim=pass dmarc=pass")
        )
        assertEquals(RiskTier.ALLOW, v.tier, "score=${v.score} reasons=${v.reasons}")
    }

    // ---------- Speed: the 5 ms promise ----------

    @Test
    fun everyDecisionTakesUnderFiveMilliseconds() {
        val longText = "Dear customer your SBI account will be blocked. Update KYC http://sbi-kyc.xyz ".repeat(20)
        repeat(200) { PhishGuardEngine.checkSms(SmsInfo("+91 81234 56789", longText)) }   // warm up
        // 99th percentile, not the single slowest: one OS/GC pause on a busy PC
        // shouldn't fail the build, but 1 in 100 decisions over 5 ms still would.
        val times = (1..500).map { PhishGuardEngine.checkSms(SmsInfo("+91 81234 56789", longText)).elapsedMicros }.sorted()
        val p99 = times[(times.size * 99) / 100 - 1]
        assertTrue(p99 < 5_000, "99% of decisions should take < 5 ms, but p99 was $p99 µs")
    }
}
