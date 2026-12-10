package com.phishguard.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.phishguard.core.Channel
import com.phishguard.features.threatlog.ThreatEvent
import com.phishguard.ui.components.EmptyState
import com.phishguard.ui.components.FilterPills
import com.phishguard.ui.components.ThreatRow
import com.phishguard.ui.strings.Strings
import com.phishguard.ui.theme.Dimens

/** Everything PhishGuard has checked, filterable by channel. `null` filter = All. */
@Composable
fun ActivityScreen(
    events: List<ThreatEvent>,
    onOpenEvent: (ThreatEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var filter by remember { mutableStateOf<Channel?>(null) }
    val shown = if (filter == null) events else events.filter { it.channel == filter }

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.Gap),
    ) {
        item { ScreenHeader(Strings.ActivityTitle) }
        item {
            FilterPills(
                options = listOf<Channel?>(null) + Channel.entries,
                selected = filter,
                label = { it?.label ?: Strings.FilterAll },
                onSelect = { filter = it },
            )
        }
        if (shown.isEmpty()) {
            item { EmptyState(Strings.EmptyActivity) }
        } else {
            items(shown, key = { it.id }) { event -> ThreatRow(event, onClick = { onOpenEvent(event) }) }
        }
    }
}
