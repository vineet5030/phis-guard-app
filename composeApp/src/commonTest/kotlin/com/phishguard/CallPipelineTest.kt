package com.phishguard

import com.phishguard.core.phoneKey
import com.phishguard.features.calls.CallAction
import com.phishguard.features.calls.CallInfo
import com.phishguard.features.calls.CallPipeline
import com.phishguard.features.calls.CallStage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Phase 2: block list → contacts → trusted → score, fail-open, and one key per phone number. */
class CallPipelineTest {

    private val blocked = setOf(phoneKey("+91 90000 00011"), phoneKey("+919000000012"))
    private val contacts = setOf(phoneKey("+919000000001"), phoneKey("+91 90000 00002"))
    private val trusted = setOf(phoneKey("9000000099"))

    private fun decide(number: String, autoReject: Boolean = true) = CallPipeline.decide(
        CallInfo(number),
        isBlocked = { phoneKey(it) in blocked },
        isContact = { phoneKey(it) in contacts },
        isTrusted = { phoneKey(it) in trusted },
        autoReject = autoReject,
    )

    @Test fun blocklistIsRejectedFirst() {
        val d = decide("+919000000011")
        assertEquals(CallStage.BLOCKLIST, d.stage)
        assertEquals(CallAction.REJECT, d.action)
    }

    @Test fun blocklistBeatsContacts() {
        val d = CallPipeline.decide(CallInfo("09000000001"), { true }, { true }, { false }, autoReject = false)
        assertEquals(CallStage.BLOCKLIST, d.stage)
        assertEquals(CallAction.REJECT, d.action)   // your own block is honoured even with Auto-Drop off
    }

    @Test fun savedContactIsAllowed() {
        val d = decide("090000 00002")   // same contact, written differently
        assertEquals(CallStage.CONTACTS, d.stage)
        assertEquals(CallAction.ALLOW, d.action)
    }

    @Test fun trustedNumberIsAllowed() {
        assertEquals(CallStage.TRUSTED, decide("+91 9000000099").stage)
    }

    @Test fun unknownNumberGoesToScore() {
        val d = decide("+919000000051")
        assertEquals(CallStage.SCORE, d.stage)
        assertEquals(CallAction.ALLOW, d.action)
    }

    @Test fun anyErrorAllowsTheCall() {
        val d = CallPipeline.decide(CallInfo("+919000000051"), { error("db broken") }, { false }, { false }, autoReject = true)
        assertEquals(CallStage.ERROR, d.stage)
        assertEquals(CallAction.ALLOW, d.action)
        val d2 = CallPipeline.decide(CallInfo("+919000000051"), { false }, { false }, { false }, true, score = { error("model broken") })
        assertEquals(CallAction.ALLOW, d2.action)
    }

    @Test fun sameNumberSameKey() {
        val k = phoneKey("+91 98765-43210")
        assertEquals("9876543210", k)
        assertEquals(k, phoneKey("098765 43210"))
        assertEquals(k, phoneKey("9876543210"))
        assertEquals(k, phoneKey("+919876543210"))
        assertEquals(k, phoneKey("0091 98765 43210"))
        assertEquals("23276123456", phoneKey("+232 76 123 456"))
        assertEquals("1400000001", phoneKey("1400000001"))
        assertEquals("", phoneKey("VM-HDFCBK"))   // sender names never turn into numbers
        assertEquals("", phoneKey(""))
    }

    @Test fun decisionIsFastAndTimed() {
        repeat(200) { decide("+919000000051") }   // warm up
        val times = (1..2000).map { decide("+9190000${10000 + it}").micros }.sorted()
        val p99 = times[(times.size * 0.99).toInt() - 1]
        assertTrue(times.all { it >= 0 })
        assertTrue(p99 < 10_000, "p99 decision time ${p99}µs should be under 10 ms")
        assertTrue(CallPipeline.summary(decide("+919000000011")).startsWith("Rejected · Block list · "))
    }
}
