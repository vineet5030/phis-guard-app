package com.phishguard.ui.screens.shield

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.phishguard.core.PlatformActions
import com.phishguard.core.QrResult
import com.phishguard.core.RiskTier
import com.phishguard.core.Verdict
import com.phishguard.features.scoring.PhishGuardEngine
import com.phishguard.features.settings.Settings
import com.phishguard.features.threatlog.ThreatEvent
import com.phishguard.features.threatlog.ThreatLog
import com.phishguard.ui.components.common.GlassCard
import com.phishguard.ui.components.common.SectionHeader
import com.phishguard.ui.components.shield.DefenseSummaryCard
import com.phishguard.ui.components.shield.QuickScanCard
import com.phishguard.ui.components.shield.UnitTile
import com.phishguard.ui.components.topbar.AppTopBar
import com.phishguard.ui.components.verdict.LinkDetails
import com.phishguard.ui.components.verdict.VerdictPanel
import androidx.compose.foundation.layout.padding
import com.phishguard.ui.model.ThreatCounts
import com.phishguard.ui.model.QrAdvice
import com.phishguard.ui.model.UnitCatalog
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.Dimens

/** Sample texts for the Quick Scan chips. */
private val samples = linkedMapOf(
    Strings.TrySms to "Dear customer, your SBI account will be blocked today. Update KYC immediately: http://sbi-kyc-update.xyz/login",
    Strings.TryLink to "https://paypa1-secure-login.top/verify",
    Strings.TryNumber to "+232 76 123 456",
)

/** Shield: block-rate ring, Quick Scan tool and the 3×3 grid of 9 protection units. */
@Composable
fun ShieldScreen(
    settings: Settings,
    events: List<ThreatEvent>,
    blockedNumbers: Int,
    trustedNumbers: Int,
    platform: PlatformActions,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    var input by rememberSaveable { mutableStateOf("") }
    var result by remember { mutableStateOf<Verdict?>(null) }
    var qrNote by remember { mutableStateOf<String?>(null) }
    val units = UnitCatalog.shieldUnits(settings, events, blockedNumbers, trustedNumbers)
    val counts = ThreatCounts.of(events)

    fun scan(source: String = "Manual scan") {
        if (input.isBlank()) return
        val v = PhishGuardEngine.checkAnything(input)
        result = v
        ThreatLog.record(v.channel, source, input.trim(), v, platform.timeLabel())
    }

    // QR: read the code from a picture on the device, then check what it contains like any pasted text.
    fun pickQr() = platform.pickQrImage { r ->
        when (r) {
            is QrResult.Found -> {
                input = r.text
                qrNote = QrAdvice.noteFor(r.text)
                scan("QR code (picture)")
            }
            QrResult.NoCode -> { qrNote = "No QR code found in that picture. Try a sharper, closer one."; result = null }
            QrResult.Cancelled -> {}
            is QrResult.Failed -> { qrNote = r.why; result = null }
        }
    }

    Column(modifier.fillMaxSize()) {
        AppTopBar(title = Strings.ShieldTitle)
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(
                start = Dimens.ScreenPadding,
                end = Dimens.ScreenPadding,
                top = Dimens.ScreenPadding,
                bottom = contentPadding.calculateBottomPadding() + Dimens.ScreenPadding,
            ),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(span = { GridItemSpan(3) }) {
                DefenseSummaryCard(counts, platform.isPreview)
            }
            item(span = { GridItemSpan(3) }) {
                QuickScanCard(
                    input, { input = it; result = null; qrNote = null }, samples, { scan() },
                    onQr = if (platform.supportsQr) ({ pickQr() }) else null,
                    note = qrNote,
                )
            }
            result?.let { v ->
                item(span = { GridItemSpan(3) }) { GlassCard { VerdictPanel(v); LinkDetails(input, Modifier.padding(top = 14.dp)) } }
            }
            item(span = { GridItemSpan(3) }) { SectionHeader(Strings.NineUnits) }
            items(units, key = { it.number }) { unit -> UnitTile(unit) }
        }
    }
}
