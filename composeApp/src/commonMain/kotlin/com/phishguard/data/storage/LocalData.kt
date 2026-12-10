package com.phishguard.data.storage

import com.phishguard.core.dateTimeLabel
import com.phishguard.core.nowMillis
import com.phishguard.features.blocklist.Blocklist
import com.phishguard.features.calls.CallStats
import com.phishguard.features.feedback.VerdictFeedback
import com.phishguard.features.settings.LogRetention
import com.phishguard.features.settings.ProtectionSettings
import com.phishguard.features.threatlog.ThreatEvent
import com.phishguard.features.threatlog.ThreatLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Saves PhishGuard's data on this device and loads it back after a restart.
 *
 * What is saved, and for how long:
 *  - Settings (switches + retention choice): until you change them.
 *  - Blocked / trusted numbers, blocked domains, report counts: until you remove them.
 *  - Wrong-verdict answers: until you undo them or delete all data.
 *  - Call check speed totals: until you delete all data.
 *  - Local spam list (community, saved scores, test numbers): SQLite, see NumberLists.
 *  - Activity log: per the retention setting (session only, 7 days, 30 days, or until deleted).
 *
 * Nothing is uploaded. Android keeps it in app-private storage (removed on uninstall,
 * and android:allowBackup="false" keeps it out of cloud backups).
 */
object LocalData {

    private object K {
        const val VERSION = "format"
        const val SETTINGS = "settings"
        const val BLOCKED = "blockedNumbers"
        const val TRUSTED = "trustedNumbers"
        const val DOMAINS = "blockedDomains"
        const val REPORTS = "reports"
        const val FEEDBACK = "feedback"
        const val LOG = "activityLog"
        const val SAVED_AT = "savedAt"
        const val CALL_STATS = "callStats"
    }
    private const val FORMAT = "1"
    private const val DAY_MS = 24L * 60 * 60 * 1000

    private var store: KeyValueStore = InMemoryStore()
    private var job: Job? = null

    private val _lastSaved = MutableStateFlow<Long?>(null)
    /** When data was last written (ms), for the Privacy & Data sheet. */
    val lastSaved: StateFlow<Long?> = _lastSaved

    /** Where the data lives, e.g. "app-private storage on this phone". */
    val location: String get() = store.location

    /** True when nothing had been saved before this start (first launch, or after Delete all). */
    var isFirstRun: Boolean = true
        private set

    /** True once a real (non-memory) store is installed. */
    var isPersistent: Boolean = false
        private set

    /**
     * Call once at start-up, before any screen or service reads the data:
     * loads what was saved, then saves every later change automatically.
     */
    fun install(newStore: KeyValueStore, persistent: Boolean = true) {
        if (job != null) return
        store = newStore
        isPersistent = persistent
        restore()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        job = scope.launch {
            launch { ProtectionSettings.state.drop(1).collect { write(K.SETTINGS, Codec.encodeSettings(it)) } }
            launch { Blocklist.blockedNumbers.drop(1).collect { write(K.BLOCKED, Codec.encodeSet(it)) } }
            launch { Blocklist.trustedNumbers.drop(1).collect { write(K.TRUSTED, Codec.encodeSet(it)) } }
            launch { Blocklist.blockedDomains.drop(1).collect { write(K.DOMAINS, Codec.encodeSet(it)) } }
            launch { Blocklist.reports.drop(1).collect { write(K.REPORTS, Codec.encodeCounts(it)) } }
            launch { VerdictFeedback.answers.drop(1).collect { write(K.FEEDBACK, Codec.encodeFeedback(it)) } }
            launch { CallStats.state.drop(1).collect { write(K.CALL_STATS, CallStats.encode(it)) } }
            launch {
                combine(
                    ThreatLog.events,
                    ProtectionSettings.state.map { it.logRetention }.distinctUntilChanged(),
                ) { events, retention -> events to retention }
                    .drop(1)
                    .collect { (events, retention) -> saveLog(events, retention) }
            }
        }
    }

    private fun restore() {
        isFirstRun = store.get(K.VERSION) == null
        if (isFirstRun) store.put(K.VERSION, FORMAT)
        Codec.decodeSettings(store.get(K.SETTINGS))?.let { ProtectionSettings.restore(it) }
        Blocklist.restore(
            blocked = Codec.decodeSet(store.get(K.BLOCKED)),
            trusted = Codec.decodeSet(store.get(K.TRUSTED)),
            domains = Codec.decodeSet(store.get(K.DOMAINS)),
            reports = Codec.decodeCounts(store.get(K.REPORTS)),
        )
        VerdictFeedback.restore(Codec.decodeFeedback(store.get(K.FEEDBACK)))
        CallStats.decode(store.get(K.CALL_STATS))?.let { CallStats.restore(it) }
        val retention = ProtectionSettings.current.logRetention
        ThreatLog.restore(keep(Codec.decodeLog(store.get(K.LOG)), retention))
        _lastSaved.value = store.get(K.SAVED_AT)?.toLongOrNull()
    }

    /** Applies the retention rule: entries older than the limit are dropped. */
    fun keep(events: List<ThreatEvent>, retention: LogRetention, now: Long = nowMillis()): List<ThreatEvent> {
        val days = retention.days ?: return events
        if (days == 0) return emptyList()
        val cutoff = now - days * DAY_MS
        return events.filter { it.atMillis == 0L || it.atMillis >= cutoff }
    }

    private fun saveLog(events: List<ThreatEvent>, retention: LogRetention) {
        if (retention == LogRetention.SESSION) {
            store.remove(K.LOG); stamp(); return
        }
        write(K.LOG, Codec.encodeLog(keep(events, retention)))
    }

    private fun write(key: String, value: String) {
        try {
            if (value.isEmpty()) store.remove(key) else store.put(key, value)
            stamp()
        } catch (e: Exception) {
            // Never crash the app (or a call screening) because storage failed; the data stays in memory.
        }
    }

    private fun stamp() {
        val now = nowMillis()
        store.put(K.SAVED_AT, now.toString())
        _lastSaved.value = now
    }

    /**
     * A plain-text copy of everything PhishGuard has saved. Only created when the
     * user ticks the consent box in Export; contains message text and phone numbers.
     */
    fun exportText(): String = buildString {
        val s = ProtectionSettings.current
        appendLine("PhishGuard AI data export, ${dateTimeLabel(nowMillis())}")
        appendLine("Contains message text and phone numbers. Share it carefully.")
        appendLine()
        appendLine("[Settings]")
        appendLine(Codec.encodeSettings(s))
        appendLine()
        appendLine("[Blocked numbers] ${Blocklist.blockedNumbers.value.joinToString(", ").ifEmpty { "none" }}")
        appendLine("[Trusted numbers] ${Blocklist.trustedNumbers.value.joinToString(", ").ifEmpty { "none" }}")
        appendLine("[Blocked domains] ${Blocklist.blockedDomains.value.joinToString(", ").ifEmpty { "none" }}")
        appendLine()
        val answers = VerdictFeedback.answers.value
        appendLine("[Activity log] ${ThreatLog.events.value.size} entries")
        ThreatLog.events.value.forEach { e ->
            val mark = answers[e.id]?.let { " | you said: ${it.name.lowercase().replace('_', ' ')}" } ?: ""
            val time = if (e.atMillis > 0) dateTimeLabel(e.atMillis) else e.timeLabel
            appendLine("$time | ${e.channel.label} | ${e.source} | ${e.verdict.tier.label} ${(e.verdict.score * 100).toInt()}%$mark${if (e.isDemo) " | demo" else ""}")
            appendLine("    ${e.preview.replace('\n', ' ')}")
        }
    }
}
