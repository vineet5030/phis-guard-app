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
}
