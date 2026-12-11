package com.phishguard

import com.phishguard.features.numbers.InMemoryNumberStore
import com.phishguard.features.numbers.NumberKind
import com.phishguard.features.numbers.NumberLists
import com.phishguard.features.numbers.SpeedBenchmark
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Phase 3 benchmark: 10,000 lookups and 1,000 full call checks against a
 * 100,000-number list. Prints the timings (see the test report / console).
 * Uses an in-memory store only: never touches saved data.
 */
class SpeedBenchmarkTest {

    @Test fun tenThousandLookupsOnAHundredThousandNumberList() {
        val r = SpeedBenchmark.run()
        println("=== PhishGuard speed benchmark ===")
        r.lines().forEach { println(it) }
        assertEquals(100_000, r.listSize)
        assertEquals(10_000, r.lookups)
        assertEquals(5_000, r.lookupHits)
        assertTrue(r.checkAvgMicros < 10_000, "average call check ${r.checkAvgMicros} µs is over 10 ms")
    }

    @Test fun testNumbersCanBeAddedAndRemovedWithoutTouchingOtherRows() = runBlocking {
        val store = InMemoryNumberStore()
        store.upsert(listOf(com.phishguard.features.numbers.NumberRecord("9876500001", NumberKind.COMMUNITY, 0.95, 12)))
        NumberLists.installNow(store)
        assertEquals(1, NumberLists.info.value.community)

        assertEquals(100_000, NumberLists.addTestNumbers())
        val info = NumberLists.info.value
        assertEquals(100_000, info.test)
        assertEquals(100_001, info.inMemory)
        assertNotNull(NumberLists.lookup("+91 1000000042"))
        assertNotNull(NumberLists.lookup("+91 98765 00001"))
        assertNull(NumberLists.lookup("+91 98765 00009"))

        val withList = SpeedBenchmark.run()
        println("With the saved 100,000-number list: " + withList.lines().joinToString(" | "))
        assertTrue(!withList.temporaryList)

        assertEquals(100_000, NumberLists.removeTestNumbers())
        assertEquals(0, NumberLists.info.value.test)
        assertEquals(1, NumberLists.info.value.community)
        assertNull(NumberLists.lookup("+91 1000000042"))
        NumberLists.installNow(InMemoryNumberStore())
    }

    @Test fun unknownCallersAreQueuedOnceForLookup() = runBlocking {
        val store = InMemoryNumberStore()
        NumberLists.installNow(store)
        NumberLists.markForLookup("+91 91234 56789")
        NumberLists.markForLookup("09123456789")   // same number, written once
        NumberLists.markForLookup("VM-HDFCBK")     // sender names are never queued
        var waited = 0
        while (store.pendingCount() < 1 && waited < 2000) { Thread.sleep(10); waited += 10 }
        Thread.sleep(50)
        assertEquals(1, store.pendingCount())
        NumberLists.installNow(InMemoryNumberStore())
    }

    @Test fun reportSpamPutsTheNumberOnYourListAndUndoRemovesIt() = runBlocking {
        NumberLists.installNow(InMemoryNumberStore())
        assertEquals(1, NumberLists.reportSpam("+91 98765 43210"))
        var hit = NumberLists.lookup("09876543210")!!
        assertEquals(NumberKind.REPORTED, hit.kind)
        assertEquals(0.75, hit.score, 0.001)

        val decision = com.phishguard.features.calls.CallPipeline.decide(
            com.phishguard.features.calls.CallInfo("+919876543210"), { false }, { false }, { false }, autoReject = true,
            lookup = NumberLists::lookup,
        )
        assertEquals(com.phishguard.features.calls.CallStage.LOCAL_LIST, decision.stage)
        assertEquals(com.phishguard.features.calls.CallAction.WARN, decision.action)
        assertEquals("You reported this number as spam", decision.verdict.reasons.first())

        assertEquals(2, NumberLists.reportSpam("9876543210"))
        hit = NumberLists.lookup("9876543210")!!
        assertEquals(2, hit.reports)
        assertTrue(hit.score >= 0.85)
        assertEquals(1, NumberLists.info.value.reported)

        assertNull(NumberLists.reportSpam("VM-HDFCBK"))   // sender names can't be reported as numbers

        NumberLists.setReports("9876543210", 1)            // Undo of the 2nd report
        assertEquals(1, NumberLists.reportsByYou("9876543210"))
        NumberLists.setReports("9876543210", 0)            // Undo of the 1st report
        assertNull(NumberLists.lookup("9876543210"))
        assertEquals(0, NumberLists.info.value.reported)
    }
}
