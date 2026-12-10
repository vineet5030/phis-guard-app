package com.phishguard

import com.phishguard.core.PermissionStatus
import com.phishguard.features.settings.Settings
import com.phishguard.ui.model.Format
import com.phishguard.ui.model.ThreatCounts
import com.phishguard.ui.model.UnitCatalog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Percentages round the same way everywhere, and status words never claim "Active" when it isn't. */
class UiModelTest {

    @Test fun autoBlockRateUsesStandardRounding() {
        assertEquals("28.6%", Format.percent(ThreatCounts(checked = 9, blocked = 2, warned = 5).autoBlockRate!!))
        assertEquals("37.5%", Format.percent(ThreatCounts(checked = 14, blocked = 3, warned = 5).autoBlockRate!!))
        assertEquals("66.7%", Format.percent(200.0 / 3))
        assertEquals("100.0%", Format.percent(100.0))
        assertEquals("0.0%", Format.percent(0.0))
    }

    @Test fun previewNeverShowsLiveStatus() {
        val all = PermissionStatus(callScreening = true, sms = true, notifications = true)
        val tiles = UnitCatalog.shieldUnits(Settings(), emptyList(), 2, 1, preview = true, perms = all)
        val liveWords = setOf("Active", "Protected", "Scanning", "Watching", "Live")
        assertTrue(tiles.none { it.status in liveWords }, tiles.map { it.status }.toString())
        val home = UnitCatalog.homeUnits(Settings(), emptyList(), preview = true, perms = all)
        assertTrue(home.flatMap { it.stats }.none { it.second in liveWords })
        assertTrue(home.all { it.status == "Simulated" }, home.map { it.status }.toString())
    }

    @Test fun missingPermissionShowsNeedsAccess() {
        val none = PermissionStatus(callScreening = false, sms = false, notifications = false)
        val tiles = UnitCatalog.shieldUnits(Settings(), emptyList(), 0, 0, preview = false, perms = none)
        assertEquals("Needs access", tiles.first { it.number == 1 }.status)
        val all = PermissionStatus(callScreening = true, sms = true, notifications = true)
        assertEquals("Active", UnitCatalog.shieldUnits(Settings(), emptyList(), 0, 0, preview = false, perms = all).first { it.number == 1 }.status)
    }
}
