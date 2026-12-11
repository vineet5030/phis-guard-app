package com.phishguard.features.numbers

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Where a number on the local spam list came from. */
enum class NumberKind(val code: Int, val label: String) {
    /** Reported by other PhishGuard users (filled by the community sync, phase 7). */
    COMMUNITY(0, "Community spam list"),
    /** A score saved from an earlier online lookup (filled by background lookups, phase 6). */
    CACHE(1, "Saved number score"),
    /** Made-up numbers added from Call check speed to measure a 100,000-number list. */
    TEST(2, "Test list"),
    /** Numbers you reported with "Report spam" on a log entry. Stays on this phone. */
    REPORTED(3, "Reported by you");

    companion object {
        fun of(code: Int) = entries.firstOrNull { it.code == code } ?: COMMUNITY
    }
}

/** One row of the local spam list, keyed by the normalised number ([com.phishguard.core.phoneKey]). */
data class NumberRecord(
    val key: String,
    val kind: NumberKind,
    /** 0.0 (safe) .. 1.0 (certain spam). */
    val score: Double,
    val reports: Int = 0,
    val label: String = "",
    val updatedAt: Long = 0,
)

/**
 * The saved copy of the local spam list. On the phone this is SQLite
 * (tables community, score_cache and pending_lookup, each keyed and indexed by the
 * normalised number). It is only read at start-up and after a change: calls are
 * checked against the in-memory [NumberIndex], never against the database.
 */
interface NumberStore {
    /** Shown in Call check speed, e.g. "SQLite on this phone". */
    val location: String

    /** Every community, cached-score and test row, for building the in-memory index. */
    fun loadAll(): List<NumberRecord>

    /** Inserts or replaces rows (one transaction). */
    fun upsert(records: List<NumberRecord>)

    /** Removes every row of one kind; returns how many were removed. */
    fun deleteKind(kind: NumberKind): Int

    /** Removes one number of one kind (used by Undo after "Report spam"). */
    fun delete(kind: NumberKind, key: String)

    /** Remembers unknown numbers to look up online later (background, never on the call path). */
    fun addPending(keys: Collection<String>, atMillis: Long)

    fun pendingCount(): Int

    /** Delete all local data. */
    fun clearAll()
}

/**
 * Used by the Windows preview and the tests: same behaviour, kept in memory only.
 * All writes go through [NumberLists], which runs them one at a time; StateFlow keeps reads safe.
 */
class InMemoryNumberStore : NumberStore {
    private val rows = MutableStateFlow<Map<Pair<NumberKind, String>, NumberRecord>>(emptyMap())
    private val pending = MutableStateFlow<Map<String, Long>>(emptyMap())

    override val location = "memory (preview, not saved)"

    override fun loadAll(): List<NumberRecord> = rows.value.values.toList()

    override fun upsert(records: List<NumberRecord>) {
        rows.update { old -> old + records.associateBy { it.kind to it.key } }
    }

    override fun deleteKind(kind: NumberKind): Int {
        val before = rows.value.size
        rows.update { old -> old.filterKeys { it.first != kind } }
        return before - rows.value.size
    }

    override fun delete(kind: NumberKind, key: String) {
        rows.update { old -> old - (kind to key) }
    }

    override fun addPending(keys: Collection<String>, atMillis: Long) {
        pending.update { old -> old + keys.filter { it !in old }.associateWith { atMillis } }
    }

    override fun pendingCount(): Int = pending.value.size

    override fun clearAll() {
        rows.value = emptyMap(); pending.value = emptyMap()
    }
}
