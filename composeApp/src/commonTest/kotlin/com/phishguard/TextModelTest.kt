package com.phishguard

import com.phishguard.core.RiskTier
import com.phishguard.features.scoring.TextModel
import com.phishguard.features.scoring.TextModelWeights
import com.phishguard.features.sms.SmsInfo
import com.phishguard.features.scoring.PhishGuardEngine
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The AI text model: same answers as the Python training code, and sensible on new messages. */
class TextModelTest {

    @Test fun matchesPythonExactly() {
        for ((text, expected) in TextModelWeights.parity) {
            val p = TextModel.probability(text)
            assertTrue(abs(p - expected) < 1e-4, "\"$text\": Kotlin $p vs Python $expected")
        }
    }

    @Test fun cleaningIsTheSameAsTraining() {
        assertEquals("win rs 0000 now", TextModel.clean("WIN Rs.5000 NOW!!!"))
        assertEquals("", TextModel.clean("  ...  "))
        assertEquals("बिजली कनेक्शन", TextModel.clean("बिजली कनेक्शन।"))   // vowel signs and virama stay inside the word
    }

    @Test fun scamsScoreHighNormalMessagesLow() {
        val scams = listOf(
            "Congratulations! You have won a free iPhone. Click here to claim your prize now",
            "URGENT: your bank account will be suspended. Verify your details at http://secure-bank-login.in",
            "Aapka KYC expire ho gaya hai, turant link par click karke update karein warna account band",
        )
        val normal = listOf(
            "Hey, are we still meeting for lunch tomorrow?",
            "Mummy I reached the hostel, will call at night",
            "Your OTP for login is 482910. Do not share it with anyone.",
        )
        scams.forEach { assertTrue(TextModel.probability(it) > 0.5, "should look like spam: $it (${TextModel.probability(it)})") }
        normal.forEach { assertTrue(TextModel.probability(it) < 0.5, "should look normal: $it (${TextModel.probability(it)})") }
    }

    @Test fun aiAloneWarnsButCannotBlockAndCantHideAScam() {
        val s = TextModel.signal("WINNER!! You have been selected to receive a cash prize. Call now to claim")!!
        assertTrue(s.weight <= 4.5)
        val n = TextModel.signal("ok see you at 5")!!
        assertTrue(n.weight >= -0.5)
        // the full engine still gives a normal chat message a safe verdict
        val v = PhishGuardEngine.checkSms(SmsInfo(sender = "+919812345678", body = "ok see you at 5"))
        assertEquals(RiskTier.ALLOW, v.tier)
    }

    @Test fun fastEnoughForEveryMessage() {
        TextModel.warmUp()
        val text = "Dear customer your SBI account will be blocked today. Update your KYC immediately at http://sbi-kyc-update.in"
        repeat(50) { TextModel.probability(text) }
        val start = kotlin.time.TimeSource.Monotonic.markNow()
        repeat(200) { TextModel.probability(text) }
        val perMessageMicros = start.elapsedNow().inWholeMicroseconds / 200
        println("AI text model: $perMessageMicros µs per message")
        assertTrue(perMessageMicros < 5_000)
    }
}
