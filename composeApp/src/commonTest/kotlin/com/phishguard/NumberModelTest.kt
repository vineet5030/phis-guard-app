package com.phishguard

import com.phishguard.core.RiskTier
import com.phishguard.features.calls.CallAction
import com.phishguard.features.calls.CallInfo
import com.phishguard.features.calls.CallPipeline
import com.phishguard.features.calls.CallStage
import com.phishguard.features.calls.NumberModel
import com.phishguard.features.calls.NumberModel.UNKNOWN
import com.phishguard.features.calls.NumberModelWeights
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.TimeSource

/** Phase 5: the AI number model (call pipeline stage 4). */
class NumberModelTest {

    @Test fun sameAnswerAsPython() {
        for ((x, expected) in NumberModelWeights.parity) {
            val p = NumberModel.probability(x)
            assertTrue(abs(p - expected) < 1e-3, "Kotlin $p vs Python $expected for ${x.toList()}")
        }
    }

    @Test fun lineTypes() {
        assertEquals(NumberModel.MOBILE, NumberModel.lineOf("+91 98765 43210"))
        assertEquals(NumberModel.MOBILE, NumberModel.lineOf("09876543210"))
        assertEquals(NumberModel.TELEMARKETING, NumberModel.lineOf("1400000001"))
        assertEquals(NumberModel.TOLL_FREE, NumberModel.lineOf("1800 123 4567"))
        assertEquals(NumberModel.FOREIGN, NumberModel.lineOf("+929000000021"))
        assertEquals(NumberModel.FOREIGN, NumberModel.lineOf("+234 803 000 0000"))
        assertEquals(NumberModel.LANDLINE, NumberModel.lineOf("022 2345 6789"))
    }

    @Test fun normalCallerIsAllowedAndScammerIsFlagged() {
        val first = NumberModel.verdict(NumberModel.features("+919000000051"))
        assertEquals(RiskTier.ALLOW, first.tier)
        val clean = NumberModel.features("+919000000051", callsPerHour = 0.3f, callSeconds = 120f, nightShare = 0f, calledBack = 0.6f)
        assertTrue(NumberModel.probability(clean) < 0.2)
        val scam = NumberModel.features("+919000000042", callsPerHour = 4f, peopleCalled = 30f, callSeconds = 10f)
        val v = NumberModel.verdict(scam)
        assertEquals(RiskTier.BLOCK, v.tier)
        assertTrue(v.reasons.size >= 2, "reasons: ${v.reasons}")
        assertTrue(v.reasons.drop(1).all { r -> listOf("often", "people", "short").any { it in r } }, "reasons: ${v.reasons}")
    }

    @Test fun reportsAndRepeatCallsRaiseTheScore() {
        val base = NumberModel.probability(NumberModel.features("+919812345678"))
        assertTrue(NumberModel.probability(NumberModel.features("+919812345678", reports = 2)) > 0.85)
        val burst = NumberModel.probability(NumberModel.features(CallInfo("+919812345678", callsFromNumberLast10Min = 1)))
        assertTrue(burst > base + 0.3, "burst $burst vs $base")
    }

    @Test fun unknownValuesNeverCrash() {
        val x = NumberModel.features("", UNKNOWN, UNKNOWN, UNKNOWN, UNKNOWN, UNKNOWN, 0)
        val p = NumberModel.probability(x)
        assertTrue(p in 0.0..1.0)
    }

    @Test fun pipelineUsesTheModelAndRulesTogether() {
        val d = CallPipeline.decide(CallInfo("+919000000042"), { false }, { false }, { false }, autoReject = true,
            model = { NumberModel.verdict(NumberModel.features(it.number, callsPerHour = 4f, peopleCalled = 30f, callSeconds = 10f)) })
        assertEquals(CallStage.SCORE, d.stage)
        assertEquals(CallAction.REJECT, d.action)
        assertTrue(d.verdict.reasons.first().startsWith("AI number model"))
        // a broken model falls back to the rules, never blocks
        val d2 = CallPipeline.decide(CallInfo("+919000000051"), { false }, { false }, { false }, true, model = { error("broken") })
        assertEquals(CallAction.ALLOW, d2.action)
    }

    @Test fun inferenceIsUnder5ms() {
        NumberModel.warmUp()
        val x = NumberModel.features("+919000000042", callsPerHour = 4f, peopleCalled = 30f, callSeconds = 10f)
        repeat(500) { NumberModel.verdict(x) }
        val t = TimeSource.Monotonic.markNow()
        repeat(1000) { NumberModel.verdict(x) }
        val perCall = t.elapsedNow().inWholeMicroseconds / 1000.0
        assertTrue(perCall < 5000, "verdict took $perCall µs")
        println("NumberModel verdict with reasons: $perCall µs")
    }
}
