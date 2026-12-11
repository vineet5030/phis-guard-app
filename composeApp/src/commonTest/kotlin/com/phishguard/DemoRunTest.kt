package com.phishguard

import com.phishguard.data.demo.DemoRun
import kotlin.test.Test
import kotlin.test.assertTrue

/** The competition pack's demo numbers and sample messages give the expected outcome (phases 8 and 10). */
class DemoRunTest {
    @Test fun everyDemoNumberGivesTheExpectedStageAndDecision() {
        val rows = DemoRun.runCalls()
        rows.forEach { println("${it.demo.number} ${it.stage}/${it.decision} ${(it.verdict.score * 100).toInt()}% ${it.micros}µs ${it.verdict.reasons}") }
        val bad = rows.filter { !it.passed }
        assertTrue(bad.isEmpty(), bad.joinToString("\n") { "${it.demo.number}: got ${it.stage}/${it.decision}, want ${it.demo.expectedStage}/${it.demo.expectedDecision}" })
    }

    @Test fun phishingSamplesWarnAndLegitSamplesDoNot() {
        val rows = DemoRun.runMessages()
        rows.forEach { println("${it.demo.label} ${it.verdict.tier} ${(it.verdict.score * 100).toInt()}% ${it.demo.text.take(40)} ${it.verdict.reasons.take(2)}") }
        val bad = rows.filter { !it.passed }
        assertTrue(bad.isEmpty(), bad.joinToString("\n") { "${it.demo.label} → ${it.verdict.tier}: ${it.demo.text}" })
    }
}
