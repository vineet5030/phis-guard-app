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
import com.phishguard.core.PermissionStatus
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.style.TextAlign
import com.phishguard.ui.model.ProtectionStatus
import com.phishguard.ui.model.ProtectionUnit
import com.phishguard.ui.model.StatusWords
import com.phishguard.ui.components.common.InfoSheet
import com.phishguard.ui.components.common.InfoParagraph
import com.phishguard.ui.theme.PgType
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
    permissions: PermissionStatus = PermissionStatus(callScreening = false, sms = false, notifications = false),
    live: Boolean = false,
) {
    var input by rememberSaveable { mutableStateOf("") }
    var result by remember { mutableStateOf<Verdict?>(null) }
    var qrNote by remember { mutableStateOf<String?>(null) }
    /** What the last QR contained, shown above the verdict so nothing is opened blind. */
    var qrText by remember { mutableStateOf<String?>(null) }
    val units = UnitCatalog.shieldUnits(settings, events, blockedNumbers, trustedNumbers, platform.isPreview, permissions)
    val counts = ThreatCounts.of(events)
    val grid = rememberLazyGridState()
    var openUnit by remember { mutableStateOf<ProtectionUnit?>(null) }

    fun scan(source: String = "Manual scan") {
        if (input.isBlank()) return
        val v = PhishGuardEngine.checkAnything(input)
        result = v
        ThreatLog.record(v.channel, source, input.trim(), v, platform.timeLabel())
    }

    // QR: read the code on the device, show what it contains, then check it like pasted text. Never opened.
    val onQr: (QrResult) -> Unit = { r ->
        when (r) {
            is QrResult.Found -> {
                input = r.text
                qrText = r.text
                qrNote = QrAdvice.noteFor(r.text)
                scan("QR code")
            }
            QrResult.NoCode -> { qrText = null; result = null; qrNote = "No QR code found in that picture. Try a sharper, closer one." }
            QrResult.Cancelled -> { qrNote = "No image chosen. Nothing was scanned." }
            is QrResult.Failed -> { qrText = null; result = null; qrNote = r.why }
        }
    }

    // After a scan, bring the verdict into view right under the Scan button.
    LaunchedEffect(result) { if (result != null) grid.animateScrollToItem(1) }

    Column(modifier.fillMaxSize()) {
        AppTopBar(title = Strings.ShieldTitle)
        LazyVerticalGrid(
            state = grid,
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
            // 0: Quick Scan first, so the main action is at the top.
            item(span = { GridItemSpan(3) }) {
                QuickScanCard(
                    input, { input = it; result = null; qrNote = null; qrText = null }, samples, { qrText = null; qrNote = null; scan() },
                    onQrImage = if (platform.supportsQr) ({ platform.pickQrImage(onQr) }) else null,
                    qrImageLabel = if (platform.isPreview) "Choose QR image" else "QR from photo",
                    onQrCamera = if (platform.supportsQrCamera) ({ platform.scanQrWithCamera(onQr) }) else null,
                    note = qrNote,
                )
            }
            // 1: the verdict, directly below.
            result?.let { v ->
                item(span = { GridItemSpan(3) }) {
                    GlassCard {
                        qrText?.let {
                            Text("QR code contains:", style = PgType.Caption)
                            Text(it, style = PgType.Subtitle, maxLines = 4, modifier = Modifier.padding(bottom = 12.dp))
                        }
                        VerdictPanel(v)
                        LinkDetails(input, Modifier.padding(top = 14.dp))
                    }
                }
            }
            item(span = { GridItemSpan(3) }) {
                DefenseSummaryCard(counts, platform.isPreview, live = live)
            }
            item(span = { GridItemSpan(3) }) {
                Text(
                    "Works offline · ${ProtectionStatus.RULES_VERSION}, updated ${ProtectionStatus.RULES_UPDATED}",
                    style = PgType.Caption,
                    textAlign = TextAlign.Center,
                )
            }
            item(span = { GridItemSpan(3) }) {
                Column {
                    SectionHeader(Strings.NineUnits)
                    Text("Tap a module for its full description and what its status means.", style = PgType.Caption)
                }
            }
            items(units, key = { it.number }) { unit -> UnitTile(unit, onClick = { openUnit = unit }) }
        }
    }

    // Tap a module: full name, full description and what its status means.
    openUnit?.let { u ->
        InfoSheet("${u.title.lowercase().replaceFirstChar { it.uppercase() }} (module ${u.number})", { openUnit = null }) {
            InfoParagraph("What it does", u.subtitle)
            InfoParagraph("Status: ${u.status}", StatusWords.explain(u.status))
        }
    }
}
