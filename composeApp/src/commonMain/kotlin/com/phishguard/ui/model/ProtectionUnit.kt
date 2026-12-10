package com.phishguard.ui.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/** One protection "unit" card as the UI shows it. Built in [UnitCatalog]. */
data class ProtectionUnit(
    val number: Int,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val color: Color,
    /** Short status for the small Shield tile, e.g. "21 Scams Blocked". */
    val status: String,
    /** Big Home card only: switch label, whether it's on, and a stats line. */
    val toggleLabel: String = "",
    val enabled: Boolean = true,
    val stats: List<Pair<String, String>> = emptyList(),
    val historyLabel: String = "",
)
