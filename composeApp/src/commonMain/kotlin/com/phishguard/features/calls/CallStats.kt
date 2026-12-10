package com.phishguard.features.calls

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/** Running totals for Call check speed. Counted from the first call after this was added. */
data class CallStatsData(
    val checked: Int = 0,
    val rejected: Int = 0,
    val warned: Int = 0,
    val totalMicros: Long = 0,
    val worstMicros: Long = 0,
    val lastMicros: Long = 0,
) {
    val averageMicros: Long get() = if (checked == 0) 0 else totalMicros / checked
}

/**
 * Records the decision time of every screened call (see [CallPipeline.decide]).
 * Saved on the device by [com.phishguard.data.storage.LocalData].
 */
object CallStats {
    private val _state = MutableStateFlow(CallStatsData())
    val state: StateFlow<CallStatsData> = _state

    fun record(d: CallDecision) {
        _state.update {
            it.copy(
                checked = it.checked + 1,
                rejected = it.rejected + if (d.action == CallAction.REJECT) 1 else 0,
                warned = it.warned + if (d.action == CallAction.WARN) 1 else 0,
                totalMicros = it.totalMicros + d.micros,
                worstMicros = maxOf(it.worstMicros, d.micros),
                lastMicros = d.micros,
            )
        }
    }

    fun restore(saved: CallStatsData) { _state.value = saved }

    fun clear() { _state.value = CallStatsData() }

    fun encode(s: CallStatsData): String =
        listOf(s.checked, s.rejected, s.warned, s.totalMicros, s.worstMicros, s.lastMicros).joinToString("|")

    fun decode(text: String?): CallStatsData? {
        val p = text?.split("|")?.mapNotNull { it.toLongOrNull() } ?: return null
        if (p.size != 6) return null
        return CallStatsData(p[0].toInt(), p[1].toInt(), p[2].toInt(), p[3], p[4], p[5])
    }
}
