package com.phishguard.ui.model

import com.phishguard.core.RiskTier

/** One sample in the Test Center, with the verdict we expect. */
data class TestCase(val title: String, val input: String, val expected: Set<RiskTier>, val why: String)

/** Safe and scam samples so users (and judges) can see how verdicts work. Add more here. */
object TestCases {
    private val risky = setOf(RiskTier.WARN, RiskTier.BLOCK)
    private val safe = setOf(RiskTier.ALLOW)

    val all = listOf(
        TestCase("Fake KYC SMS", "Dear customer your SBI account will be blocked today. Update KYC immediately: http://sbi-kyc-update.xyz/login", risky, "Urgency + bank name + fake bank link"),
        TestCase("Look-alike PayPal link", "https://paypa1-secure-login.top/verify", risky, "Brand spelled with '1' + cheap domain"),
        TestCase("Hindi electricity scam", "आपका बिजली कनेक्शन आज रात तुरंत काट दिया जाएगा। बिल अपडेट करें bit.ly/3xYz", risky, "Hindi threat + short link"),
        TestCase("Real OTP message", "Your OTP for login is 482913. Do not share it with anyone.", safe, "Normal OTP, no link, no request"),
        TestCase("Friendly message", "Hi, are we still meeting at 6 for dinner?", safe, "No scam signals"),
        TestCase("Official bank link", "https://www.onlinesbi.sbi", safe, "SBI's real website"),
    )
}
