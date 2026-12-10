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
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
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
import com.phishguard.ui.components.logs.LogFilterSheet
import com.phishguard.ui.components.logs.LogRow
import com.phishguard.ui.components.logs.LogSearchField
import com.phishguard.ui.components.logs.LogSummaryStrip
import com.phishguard.ui.components.topbar.AppTopBar
import com.phishguard.ui.model.LogFilter
import com.phishguard.ui.model.RiskFilter
import com.phishguard.ui.model.ThreatCounts
import com.phishguard.data.storage.LocalData
import com.phishguard.features.settings.LogRetention
import com.phishguard.features.settings.ProtectionSettings
import com.phishguard.ui.theme.PgType
import androidx.compose.runtime.collectAsState
import com.phishguard.core.dateTimeLabel
import com.phishguard.core.localEpochDay
import com.phishguard.core.nowMillis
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
    var risk by remember { mutableStateOf(RiskFilter.ANY) }
    var showFilters by remember { mutableStateOf(false) }
    val counts = remember(events) {
        LogFilter.entries.associateWith { f -> events.count { f.channel == null || it.channel == f.channel } }
    }
    val shown = events.filter { e ->
        (filter.channel == null || e.channel == filter.channel) &&
            (risk.tier == null || e.verdict.tier == risk.tier) &&
            (query.isBlank() || e.source.contains(query, true) || e.preview.contains(query, true))
    }

    Column(modifier.fillMaxSize()) {
        AppTopBar(title = Strings.LogsTitle) {
            IconButton(onClick = { showFilters = true }) {
                BadgedBox(badge = { if (risk != RiskFilter.ANY) Badge(containerColor = PgColors.Green) }) {
                    Icon(Icons.Outlined.Tune, "Filters", tint = PgColors.TextPrimary)
                }
            }
        }
        Column(
            Modifier.padding(horizontal = Dimens.ScreenPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LogSearchField(query, { query = it })
            LogFilterChips(filter, counts, onFilterChange)
            if (risk != RiskFilter.ANY) {
                AssistChip(
                    onClick = { risk = RiskFilter.ANY },
                    label = { Text("Risk: ${risk.label}  ✕") },
                    colors = AssistChipDefaults.assistChipColors(labelColor = PgColors.Green),
                )
            }
            LogSummaryStrip(ThreatCounts.of(events))
            val retention by ProtectionSettings.state.collectAsState()
            Text(
                when {
                    !LocalData.isPersistent -> "Not saved: this view keeps the log in memory only."
                    retention.logRetention == LogRetention.SESSION -> "This log is not saved: it clears when the app closes. Change in Settings → Privacy & Data."
                    else -> "Saved on this device for ${retention.logRetention.label.lowercase()}. Change in Settings → Privacy & Data."
                },
                style = PgType.Caption,
            )
        }
        LazyColumn(
            contentPadding = PaddingValues(
                start = Dimens.ScreenPadding,
                end = Dimens.ScreenPadding,
                bottom = contentPadding.calculateBottomPadding() + Dimens.ScreenPadding,
            ),
        ) {
            if (shown.isEmpty()) {
                item { DayHeader(Strings.Today) }
                item {
                    val inCategory = events.count { filter.channel == null || it.channel == filter.channel }
                    EmptyMessage(
                        when {
                            events.isEmpty() -> Strings.EmptyLogs
                            inCategory == 0 -> "No ${filter.label} activity yet. Nothing in this category has been checked."
                            query.isNotBlank() -> Strings.NoMatch
                            else -> "No ${risk.label.lowercase()} items in ${filter.label}."
                        },
                    )
                }
            }
            // Saved entries survive a restart, so group them under Today / Yesterday / date.
            val today = localEpochDay(nowMillis())
            shown.groupBy { if (it.atMillis == 0L) today else localEpochDay(it.atMillis) }.forEach { (day, dayEvents) ->
                item(key = "day-$day") {
                    DayHeader(
                        when (day) {
                            today -> Strings.Today
                            today - 1 -> "YESTERDAY"
                            else -> dateTimeLabel(dayEvents.first().atMillis).substringBefore(',').uppercase()
                        },
                    )
                }
                itemsIndexed(dayEvents, key = { _, e -> e.id }) { i, e ->
                    if (i > 0) HorizontalDivider(color = PgColors.Divider)
                    LogRow(e, onClick = { onOpen(e) })
                }
            }
        }
    }

    if (showFilters) {
        LogFilterSheet(
            channel = filter,
            risk = risk,
            counts = counts,
            onChannel = onFilterChange,
            onRisk = { risk = it },
            onReset = { onFilterChange(LogFilter.ALL); risk = RiskFilter.ANY; query = "" },
            onDismiss = { showFilters = false },
        )
    }
}
