package com.phishguard.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.phishguard.core.RiskTier
import com.phishguard.features.threatlog.ThreatEvent
import com.phishguard.features.threatlog.ThreatLog
import com.phishguard.ui.components.EmptyState
import com.phishguard.ui.components.SectionTitle
import com.phishguard.ui.components.SpeedCard
import com.phishguard.ui.components.StatTile
import com.phishguard.ui.components.StatusHero
import com.phishguard.ui.components.ThreatRow
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.Dimens
import com.phishguard.ui.theme.PgColors

/** Home: protection status, today's numbers, speed and the latest threats. */
@Composable
fun HomeScreen(
    events: List<ThreatEvent>,
    fullyProtected: Boolean,
    onOpenEvent: (ThreatEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val stats = ThreatLog.stats(events)
    val threats = events.filter { it.verdict.tier != RiskTier.ALLOW }.take(4)

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.Gap),
    ) {
        item { StatusHero(fullyProtected) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.Gap)) {
                StatTile(stats.checked.toString(), Strings.StatChecked, Modifier.weight(1f))
                StatTile(stats.blocked.toString(), Strings.StatBlocked, Modifier.weight(1f), accent = PgColors.Danger)
                StatTile(stats.warned.toString(), Strings.StatWarned, Modifier.weight(1f), accent = PgColors.Warn)
            }
        }
        item { SpeedCard(stats.fastestMicros, stats.slowestMicros) }
        item { SectionTitle(Strings.RecentThreats) }
        if (threats.isEmpty()) {
            item { EmptyState(Strings.NoThreats) }
        } else {
            items(threats, key = { it.id }) { event -> ThreatRow(event, onClick = { onOpenEvent(event) }) }
        }
    }
}
