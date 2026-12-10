package com.phishguard

import com.phishguard.features.scoring.PhishGuardEngine
import com.phishguard.ui.model.TestCases
import kotlin.test.Test
import kotlin.test.assertTrue

/** Every Test Center sample in the app must give the verdict it promises. */
class TestCenterSamplesTest {
    @Test
    fun allSamplesMatchExpectedVerdict() {
        TestCases.all.forEach { case ->
            val v = PhishGuardEngine.checkAnything(case.input)
            assertTrue(v.tier in case.expected, "'${case.title}' gave ${v.tier} (${v.score}), expected ${case.expected}")
        }
    }
}
