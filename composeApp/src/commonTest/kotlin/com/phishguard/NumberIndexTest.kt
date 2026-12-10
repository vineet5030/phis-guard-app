package com.phishguard

import com.phishguard.core.RiskTier
import com.phishguard.core.phoneKey
import com.phishguard.features.calls.CallAction
import com.phishguard.features.calls.CallInfo
import com.phishguard.features.calls.CallPipeline
import com.phishguard.features.calls.CallStage
import com.phishguard.features.calls.CallStats
import com.phishguard.features.calls.CallStatsData
import com.phishguard.features.numbers.NumberHit
import com.phishguard.features.numbers.NumberIndex
import com.phishguard.features.numbers.NumberKind
import com.phishguard.features.numbers.NumberLists
import com.phishguard.features.numbers.NumberRecord
import com.phishguard.features.numbers.SpeedText
import com.phishguard.features.numbers.withCommas
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Phase 3: the in-memory spam list, call stage 3 and the speed totals. */
class NumberIndexTest {

    @Test fun codesKeepLeadingZerosAndSkipNames() {
        assertNotEquals(NumberIndex.codeOf("0123"), NumberIndex.codeOf("123"))
        assertNull(NumberIndex.codeOf("VM-HDFCBK"))
        assertNull(NumberIndex.codeOf(""))
        assertNull(NumberIndex.codeOf("123456789012345678"))   // 18 digits: never a phone number key
        assertNotNull(NumberIndex.codeOf("9876543210"))
    }

    @Test fun findsEveryNumberOnTheListAndNothingElse() {
        val records = NumberLists.testRecords(100_000)
        val index = NumberIndex.build(records)
        assertEquals(100_000, index.size)
        // no false negatives from the Bloom filter
        records.forEach { assertNotNull(index.find(it.key), it.key) }
        // ordinary mobiles are not on the list
        (0 until 5_000).forEach { i -> assertNull(index.find("98" + i.toString().padStart(8, '0'))) }
        val hit = index.find(NumberLists.testKey(7))!!
        assertEquals(NumberKind.TEST, hit.kind)
        assertEquals(0.97, hit.score, 0.001)
    }

    @Test fun duplicateNumberKeepsTheHigherScore() {
        val index = NumberIndex.build(listOf(
            NumberRecord("9876500001", NumberKind.CACHE, 0.30),
            NumberRecord("9876500001", NumberKind.COMMUNITY, 0.92, reports = 14),
            NumberRecord("9876500002", NumberKind.COMMUNITY, 0.60, reports = 2),
        ))
        assertEquals(2, index.size)
        val hit = index.find("9876500001")!!
        assertEquals(NumberKind.COMMUNITY, hit.kind)
        assertEquals(0.92, hit.score, 0.001)
        assertEquals(14, hit.reports)
    }

    private val list = NumberIndex.build(listOf(
        NumberRecord(phoneKey("+91 98765 00001"), NumberKind.COMMUNITY, 0.95, reports = 30),
        NumberRecord(phoneKey("+91 98765 00002"), NumberKind.CACHE, 0.60),
        NumberRecord(phoneKey("+91 98765 00003"), NumberKind.CACHE, 0.10),
    ))

    private fun decide(number: String, blocked: Set<String> = emptySet(), contacts: Set<String> = emptySet(), missed: MutableList<String> = mutableListOf()) =
        CallPipeline.decide(
            CallInfo(number),
            isBlocked = { phoneKey(it) in blocked },
            isContact = { phoneKey(it) in contacts },
            isTrusted = { false },
            autoReject = true,
            lookup = { list.find(phoneKey(it)) },
            onMiss = { missed += it },
        )

    @Test fun stage3UsesTheListScore() {
        val spam = decide("+919876500001")
        assertEquals(CallStage.LOCAL_LIST, spam.stage)
        assertEquals(CallAction.REJECT, spam.action)
        assertTrue(spam.verdict.reasons.first().contains("30 reports"))

        assertEquals(CallAction.WARN, decide("09876500002").action)
        val safe = decide("9876500003")
        assertEquals(CallStage.LOCAL_LIST, safe.stage)
        assertEquals(RiskTier.ALLOW, safe.verdict.tier)
    }

    @Test fun blockListAndContactsStillComeFirst() {
        assertEquals(CallStage.BLOCKLIST, decide("+919876500003", blocked = setOf("9876500003")).stage)
        assertEquals(CallStage.CONTACTS, decide("+919876500001", contacts = setOf("9876500001")).stage)
    }

    @Test fun missIsMarkedForLookupAndScored() {
        val missed = mutableListOf<String>()
        val d = decide("+91 91234 56789", missed = missed)
        assertEquals(CallStage.SCORE, d.stage)
        assertEquals(listOf("+91 91234 56789"), missed)
        // contacts are never marked
        decide("+919876511111", contacts = setOf("9876511111"), missed = missed)
        assertEquals(1, missed.size)
    }

    @Test fun lookupFailureStillAllowsTheCall() {
        val d = CallPipeline.decide(
            CallInfo("+919876500001"), { false }, { false }, { false }, autoReject = true,
            lookup = { throw IllegalStateException("list broken") },
        )
        assertEquals(CallStage.ERROR, d.stage)
        assertEquals(CallAction.ALLOW, d.action)
    }

    @Test fun statsCountEveryDecisionAndSurviveRestart() {
        CallStats.clear()
        CallStats.record(decide("+919876500001"))   // rejected
        CallStats.record(decide("09876500002"))     // warned
        CallStats.record(decide("9876500003"))      // allowed
        val s = CallStats.state.value
        assertEquals(3, s.checked)
        assertEquals(1, s.rejected)
        assertEquals(1, s.warned)
        assertTrue(s.worstMicros >= s.averageMicros)
        assertEquals(s, CallStats.decode(CallStats.encode(s)))
        assertNull(CallStats.decode("garbage"))
        CallStats.clear()
        assertEquals(CallStatsData(), CallStats.state.value)
    }

    @Test fun textHelpers() {
        assertEquals("100,000", 100_000.withCommas())
        assertEquals("999", 999.withCommas())
        assertEquals("0.04 ms", SpeedText.ms(40))
        assertEquals("0.70 ms", SpeedText.ms(700))
        assertEquals("6.3 ms", SpeedText.ms(6_300))
        assertEquals("12.0 ms", SpeedText.ms(12_000))
    }

    @Suppress("unused") private val keepImport: NumberHit? = null
}
