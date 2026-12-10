package com.phishguard.features.threatlog

import com.phishguard.core.Channel
import com.phishguard.core.RiskTier
import com.phishguard.core.Verdict
import com.phishguard.core.nowMillis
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
    /** When it was recorded (ms since 1970), used for day headers and retention. */
    val atMillis: Long = 0L,
    /** A sample from Load Demo Data; Reset Demo Data removes only these. */
    val isDemo: Boolean = false,
)

data class ThreatStats(
    val checked: Int,
    val blocked: Int,
    val warned: Int,
    val fastestMicros: Long,
    val slowestMicros: Long,
)

/**
 * Everything PhishGuard checked, newest first. Saved on the device by
 * [com.phishguard.data.storage.LocalData] according to the retention setting.
 */
object ThreatLog {

    private const val MAX_EVENTS = 300
    private val _events = MutableStateFlow<List<ThreatEvent>>(emptyList())
    val events: StateFlow<List<ThreatEvent>> = _events
    private var nextId = 1L

    fun record(
        channel: Channel,
        source: String,
        preview: String,
        verdict: Verdict,
        timeLabel: String,
        isDemo: Boolean = false,
    ): ThreatEvent {
        val event = ThreatEvent(nextId++, channel, source, preview, verdict, timeLabel, nowMillis(), isDemo)
        _events.update { (listOf(event) + it).take(MAX_EVENTS) }
        return event
    }

    /** Puts back entries saved by an earlier run (called once at start-up). */
    fun restore(saved: List<ThreatEvent>) {
        val merged = (_events.value + saved).distinctBy { it.id }.sortedByDescending { it.id }.take(MAX_EVENTS)
        _events.value = merged
        nextId = maxOf(nextId, (merged.maxOfOrNull { it.id } ?: 0L) + 1)
    }

    /** Removes the given entries (used by Reset Demo Data). */
    fun removeWhere(predicate: (ThreatEvent) -> Boolean): Int {
        val before = _events.value.size
        _events.update { list -> list.filterNot(predicate) }
        return before - _events.value.size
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
