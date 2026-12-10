package com.phishguard.features.threatlog

import com.phishguard.core.Channel
import com.phishguard.core.RiskTier
import com.phishguard.core.Verdict
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/** One thing PhishGuard checked, shown in the Activity list. */
data class ThreatEvent(
    val id: Long,
    val channel: Channel,
    /** Who it came from: number, SMS header or email sender. */
    val source: String,
    /** Short preview: SMS text, email subject, or "Incoming call". */
    val preview: String,
    val verdict: Verdict,
    /** Already formatted by the platform, e.g. "10:42". */
    val timeLabel: String,
)

data class ThreatStats(
    val checked: Int,
    val blocked: Int,
    val warned: Int,
    val fastestMicros: Long,
    val slowestMicros: Long,
)

/** Everything checked in this run of the app, newest first. */
object ThreatLog {

    private const val MAX_EVENTS = 300
    private val _events = MutableStateFlow<List<ThreatEvent>>(emptyList())
    val events: StateFlow<List<ThreatEvent>> = _events
    private var nextId = 1L

    fun record(channel: Channel, source: String, preview: String, verdict: Verdict, timeLabel: String): ThreatEvent {
        val event = ThreatEvent(nextId++, channel, source, preview, verdict, timeLabel)
        _events.update { (listOf(event) + it).take(MAX_EVENTS) }
        return event
    }

    fun remove(id: Long) = _events.update { list -> list.filterNot { it.id == id } }

    fun clear() {
        _events.value = emptyList()
    }

    fun stats(events: List<ThreatEvent>): ThreatStats {
        val times = events.map { it.verdict.elapsedMicros }
        return ThreatStats(
            checked = events.size,
            blocked = events.count { it.verdict.tier == RiskTier.BLOCK },
            warned = events.count { it.verdict.tier == RiskTier.WARN },
            fastestMicros = times.minOrNull() ?: 0,
            slowestMicros = times.maxOrNull() ?: 0,
        )
    }
}
