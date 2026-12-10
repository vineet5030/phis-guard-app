package com.phishguard.features.numbers

import com.phishguard.core.phoneKey
import com.phishguard.features.calls.CallInfo
import com.phishguard.features.calls.CallPipeline
import kotlin.time.TimeSource

/** Result of one speed test. Times are per lookup / per call check. */
data class SpeedResult(
    val listSize: Int,
    /** True when the test used a temporary 100,000-number list (the saved list was smaller). */
    val temporaryList: Boolean,
    val lookups: Int,
    val lookupHits: Int,
    val lookupAvgNanos: Long,
    val lookupWorstNanos: Long,
    val checks: Int,
    val checkAvgMicros: Long,
    val checkP99Micros: Long,
    val checkWorstMicros: Long,
) {
    fun lines(): List<String> = listOf(
        "List: ${listSize.withCommas()} numbers${if (temporaryList) " (temporary, not saved)" else ""}",
        "${lookups.withCommas()} lookups (${lookupHits.withCommas()} on the list): average ${micros(lookupAvgNanos)}, slowest ${micros(lookupWorstNanos)}",
        "${checks.withCommas()} full call checks: average ${SpeedText.ms(checkAvgMicros)}, 99% within ${SpeedText.ms(checkP99Micros)}, slowest ${SpeedText.ms(checkWorstMicros)}",
    )

    private fun micros(nanos: Long): String = "${nanos / 1000}.${((nanos % 1000) / 100)} µs"
}

/**
 * The speed test behind "Run speed test" and the benchmark test:
 *  1. 10,000 lookups in the local spam list (half on the list, half not), each timed;
 *  2. 1,000 complete call checks through [CallPipeline] (number parsing, block list,
 *     contacts, trusted, local list, risk score), each timed like a real call.
 * Uses the saved list if it already has 100,000 numbers, otherwise a temporary one.
 * Nothing is saved, logged or marked for lookup.
 */
object SpeedBenchmark {

    fun run(
        current: NumberIndex = NumberLists.index,
        lookups: Int = 10_000,
        checks: Int = 1_000,
        isBlocked: (String) -> Boolean = { false },
        isContact: (String) -> Boolean = { false },
        isTrusted: (String) -> Boolean = { false },
    ): SpeedResult {
        val temporary = current.size < NumberLists.TEST_SIZE
        val index = if (temporary) NumberIndex.build(NumberLists.testRecords(NumberLists.TEST_SIZE)) else current

        // Half the keys are test numbers (on the list when it holds test numbers), half are ordinary mobiles.
        val keys = List(lookups) { i ->
            if (i % 2 == 0) NumberLists.testKey((i * 7919) % NumberLists.TEST_SIZE)
            else "9" + ((i * 104_729L + 12_345) % 1_000_000_000).toString().padStart(9, '0')
        }
        repeat(500) { index.find(keys[it % keys.size]) }   // warm-up, not counted

        var hits = 0
        var total = 0L
        var worst = 0L
        for (k in keys) {
            val t = TimeSource.Monotonic.markNow()
            val hit = index.find(k)
            val ns = t.elapsedNow().inWholeNanoseconds
            if (hit != null) hits++
            total += ns
            if (ns > worst) worst = ns
        }

        val times = LongArray(checks)
        val lookup: (String) -> NumberHit? = { index.find(phoneKey(it)) }
        repeat(50) { i -> decide(keys[i], lookup, isBlocked, isContact, isTrusted) }   // warm-up
        for (i in 0 until checks) {
            times[i] = decide(keys[(i * 31) % keys.size], lookup, isBlocked, isContact, isTrusted)
        }
        times.sort()

        return SpeedResult(
            listSize = index.size,
            temporaryList = temporary,
            lookups = lookups,
            lookupHits = hits,
            lookupAvgNanos = if (lookups == 0) 0 else total / lookups,
            lookupWorstNanos = worst,
            checks = checks,
            checkAvgMicros = if (checks == 0) 0 else times.sum() / checks,
            checkP99Micros = if (checks == 0) 0 else times[((checks * 99) / 100).coerceAtMost(checks - 1)],
            checkWorstMicros = if (checks == 0) 0 else times[checks - 1],
        )
    }

    private fun decide(
        key: String,
        lookup: (String) -> NumberHit?,
        isBlocked: (String) -> Boolean,
        isContact: (String) -> Boolean,
        isTrusted: (String) -> Boolean,
    ): Long = CallPipeline.decide(
        info = CallInfo(number = "+91 $key"),
        isBlocked = isBlocked,
        isContact = isContact,
        isTrusted = isTrusted,
        autoReject = false,
        lookup = lookup,
        onMiss = {},
    ).micros
}

/** Decision times for the screen: 40 µs → "0.04 ms", 6300 µs → "6.3 ms". */
object SpeedText {
    fun ms(micros: Long): String =
        if (micros < 1000) "0.${(micros / 10).toString().padStart(2, '0')} ms" else "${micros / 1000}.${(micros % 1000) / 100} ms"
}
