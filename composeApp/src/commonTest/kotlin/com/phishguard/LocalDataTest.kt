package com.phishguard

import com.phishguard.core.Channel
import com.phishguard.core.RiskTier
import com.phishguard.core.Verdict
import com.phishguard.data.storage.Codec
import com.phishguard.data.storage.LocalData
import com.phishguard.features.feedback.UserVerdict
import com.phishguard.features.links.UrlAnalyzer
import com.phishguard.features.settings.LogRetention
import com.phishguard.features.settings.Settings
import com.phishguard.features.threatlog.ThreatEvent
import com.phishguard.ui.model.QrAdvice
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Saved data must come back exactly as it was, and links must keep their real scheme. */
class LocalDataTest {

    private fun event(id: Long, preview: String, at: Long = 1_000L, demo: Boolean = false) = ThreatEvent(
        id = id, channel = Channel.SMS, source = "+91 81234|56789",
        preview = preview,
        verdict = Verdict(Channel.LINK, 0.91, RiskTier.BLOCK, listOf("Fake bank link ~ 100%", "Urgent = pressure"), 420),
        timeLabel = "10:42", atMillis = at, isDemo = demo,
    )

    @Test fun eventRoundTripsWithSpecialCharacters() {
        val e = event(7, "Line 1\nLine 2 | 50% off ~ now = free\r\nhttp://sbi-kyc-update.xyz/login आपका", demo = true)
        val back = Codec.decodeLog(Codec.encodeLog(listOf(e)))
        assertEquals(listOf(e), back)
    }

    @Test fun brokenLinesAreSkippedNotFatal() {
        val good = Codec.encodeEvent(event(1, "ok"))
        val back = Codec.decodeLog("garbage\n$good\ne1|x|y")
        assertEquals(1, back.size)
    }

    @Test fun settingsListsAndFeedbackRoundTrip() {
        val s = Settings(callProtection = false, otpGuard = false, logRetention = LogRetention.DAYS_7)
        assertEquals(s, Codec.decodeSettings(Codec.encodeSettings(s)))
        val set = setOf("9876543210", "odd|value=1")
        assertEquals(set, Codec.decodeSet(Codec.encodeSet(set)))
        val fb = mapOf(3L to UserVerdict.ACTUALLY_SAFE, 9L to UserVerdict.ACTUALLY_SCAM)
        assertEquals(fb, Codec.decodeFeedback(Codec.encodeFeedback(fb)))
        assertEquals(mapOf("98" to 2), Codec.decodeCounts(Codec.encodeCounts(mapOf("98" to 2))))
    }

    @Test fun retentionDropsOnlyOldEntries() {
        val day = 24L * 60 * 60 * 1000
        val now = 100 * day
        val list = listOf(event(1, "new", at = now - day), event(2, "old", at = now - 10 * day))
        assertEquals(listOf(1L), LocalData.keep(list, LogRetention.DAYS_7, now).map { it.id })
        assertEquals(2, LocalData.keep(list, LogRetention.DAYS_30, now).size)
        assertEquals(2, LocalData.keep(list, LogRetention.FOREVER, now).size)
        assertTrue(LocalData.keep(list, LogRetention.SESSION, now).isEmpty())
    }

    @Test fun schemeIsKeptAsWritten() {
        assertEquals("http", UrlAnalyzer.schemeOf("http://sbi-kyc-update.xyz/login"))
        assertEquals("https", UrlAnalyzer.schemeOf("HTTPS://paypa1-secure-login.top/verify"))
        assertNull(UrlAnalyzer.schemeOf("bit.ly/3xYz"))
        val text = "Update KYC immediately: http://sbi-kyc-update.xyz/login"
        assertEquals(listOf("http://sbi-kyc-update.xyz/login"), UrlAnalyzer.extractUrls(text))
    }

    @Test fun upiQrGetsPaymentWarning() {
        val note = QrAdvice.noteFor("upi://pay?pa=scammer@ybl&pn=Prize%20Desk&am=4999")
        assertTrue("SEND" in note && "Prize Desk" in note && "4999" in note, note)
    }
}
