package com.phishguard.ui.screens.logs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.phishguard.core.RiskTier
import com.phishguard.features.threatlog.ThreatEvent
import com.phishguard.ui.components.common.EmptyMessage
import com.phishguard.ui.components.logs.DayHeader
import com.phishguard.ui.components.logs.LogFilterChips
import com.phishguard.ui.components.logs.LogRow
import com.phishguard.ui.components.logs.LogSearchField
import com.phishguard.ui.components.logs.LogSummaryStrip
import com.phishguard.ui.components.topbar.AppTopBar
import com.phishguard.ui.model.LogFilter
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.Dimens
import com.phishguard.ui.theme.PgColors

/** Activity Logs: search, filter chips with counts, summary strip and the list. */
@Composable
fun LogsScreen(
    events: List<ThreatEvent>,
    filter: LogFilter,
    onFilterChange: (LogFilter) -> Unit,
    onOpen: (ThreatEvent) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val counts = remember(events) {
        LogFilter.entries.associateWith { f -> events.count { f.channel == null || it.channel == f.channel } }
    }
    val shown = events.filter { e ->
        (filter.channel == null || e.channel == filter.channel) &&
            (query.isBlank() || e.source.contains(query, true) || e.preview.contains(query, true))
    }

    Column(modifier.fillMaxSize()) {
        AppTopBar(title = Strings.LogsTitle) {
            IconButton(onClick = { onFilterChange(LogFilter.ALL); query = "" }) {
                Icon(Icons.Outlined.Tune, "Reset filters", tint = PgColors.TextPrimary)
            }
        }
        Column(
            Modifier.padding(horizontal = Dimens.ScreenPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LogSearchField(query, { query = it })
            LogFilterChips(filter, counts, onFilterChange)
            LogSummaryStrip(
                blocked = events.count { it.verdict.tier == RiskTier.BLOCK },
                warned = events.count { it.verdict.tier == RiskTier.WARN },
            )
        }
        LazyColumn(
            contentPadding = PaddingValues(
                start = Dimens.ScreenPadding,
                end = Dimens.ScreenPadding,
                bottom = contentPadding.calculateBottomPadding() + Dimens.ScreenPadding,
            ),
        ) {
            item { DayHeader(Strings.Today) }
            if (shown.isEmpty()) {
                item { EmptyMessage(if (events.isEmpty()) Strings.EmptyLogs else Strings.NoMatch) }
            }
            itemsIndexed(shown, key = { _, e -> e.id }) { i, e ->
                if (i > 0) HorizontalDivider(color = PgColors.Divider)
                LogRow(e, onClick = { onOpen(e) })
            }
        }
    }
}
