package com.phishguard.features.numbers

import com.phishguard.core.nowMillis
import com.phishguard.core.phoneKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.time.TimeSource

/** What Call check speed shows about the local spam list. */
data class ListInfo(
    val loaded: Boolean = false,
    val community: Int = 0,
    val cached: Int = 0,
    val test: Int = 0,
    val reported: Int = 0,
    /** Distinct numbers in the in-memory index. */
    val inMemory: Int = 0,
    /** Unknown callers waiting for an online lookup (phase 6 does the lookups). */
    val pending: Int = 0,
    val loadMillis: Long = 0,
    val location: String = "",
    /** Set while test numbers are being added or removed. */
    val busy: String? = null,
)

/**
 * The local spam list: saved in [NumberStore] (SQLite on the phone), preloaded into a
 * [NumberIndex] in memory. Call stage 3 reads only the index, so a call never waits
 * for the database. Changes are written to the store first, then the index is rebuilt
 * and swapped in one step.
 */
object NumberLists {
    /** Size of the speed test list and of the "Add test numbers" button. */
    const val TEST_SIZE = 100_000

    private var store: NumberStore = InMemoryNumberStore()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val writes = Mutex()
    private val _index = MutableStateFlow(NumberIndex.EMPTY)
    private val _info = MutableStateFlow(ListInfo())
    private val markedThisRun = MutableStateFlow<Set<String>>(emptySet())

    val info: StateFlow<ListInfo> = _info
    val index: NumberIndex get() = _index.value
    val isLoaded: Boolean get() = _info.value.loaded

    /**
     * Start-up: loads the saved list in the background. A call that arrives before
     * loading finishes is checked without the list (and allowed if nothing else matches).
     */
    fun install(newStore: NumberStore) {
        store = newStore
        scope.launch { writes.withLock { reloadLocked() } }
    }

    /** Same as [install], but waits until the list is loaded (tests). */
    suspend fun installNow(newStore: NumberStore) {
        store = newStore
        writes.withLock { reloadLocked() }
    }

    /** Stage 3 of the call check: an in-memory lookup, no database, no network. */
    fun lookup(raw: String): NumberHit? = _index.value.find(phoneKey(raw))

    /**
     * Not on the list: remember the number for an online lookup later, in the background.
     * Each number is written once per run; nothing here slows the call down.
     */
    fun markForLookup(raw: String) {
        val key = phoneKey(raw)
        if (NumberIndex.codeOf(key) == null || key in markedThisRun.value) return
        markedThisRun.update { it + key }
        scope.launch {
            writes.withLock {
                try {
                    store.addPending(listOf(key), nowMillis())
                    _info.update { it.copy(pending = store.pendingCount()) }
                } catch (e: Throwable) {
                    // A failed write only means this number is looked up later than planned.
                }
            }
        }
    }

    /** How many times you reported this number (0 if never). */
    fun reportsByYou(raw: String): Int =
        _index.value.find(phoneKey(raw))?.takeIf { it.kind == NumberKind.REPORTED }?.reports ?: 0

    /**
     * "Report spam" on a log entry: puts the number on your local spam list (kept on this phone,
     * nothing is sent). 1 report → its next call rings with a warning; 2 or more → rejected when
     * Auto-Drop is on (else a warning). Returns the new report count, or null for sender names.
     */
    suspend fun reportSpam(raw: String): Int? {
        val key = phoneKey(raw)
        if (NumberIndex.codeOf(key) == null) return null
        val count = reportsByYou(raw) + 1
        setReports(raw, count)
        return count
    }

    /** Sets your report count for a number; 0 takes it off your list (Undo). */
    suspend fun setReports(raw: String, count: Int) = withContext(Dispatchers.Default) {
        val key = phoneKey(raw)
        if (NumberIndex.codeOf(key) == null) return@withContext
        writes.withLock {
            try {
                if (count <= 0) store.delete(NumberKind.REPORTED, key)
                else store.upsert(listOf(NumberRecord(key, NumberKind.REPORTED, reportScore(count), count, "Reported by you", nowMillis())))
            } catch (e: Throwable) {
                // Storage failed: the list stays as it was.
            }
            reloadLocked()
        }
    }

    /** 1 report → 75% (warn), 2 → 88% (block line), 3+ → 95%. */
    fun reportScore(count: Int): Double = when {
        count <= 1 -> 0.75
        count == 2 -> 0.88
        else -> 0.95
    }

    /** Adds [count] made-up spam numbers (kind TEST) so the speed of a full-size list can be measured on the phone. */
    suspend fun addTestNumbers(count: Int = TEST_SIZE): Int = withContext(Dispatchers.Default) {
        writes.withLock {
            _info.update { it.copy(busy = "Adding ${count.withCommas()} test numbers…") }
            try {
                store.upsert(testRecords(count))
                reloadLocked()
            } finally {
                _info.update { it.copy(busy = null) }
            }
            count
        }
    }

    /** Removes only the made-up test numbers. */
    suspend fun removeTestNumbers(): Int = withContext(Dispatchers.Default) {
        writes.withLock {
            _info.update { it.copy(busy = "Removing test numbers…") }
            try {
                val n = store.deleteKind(NumberKind.TEST)
                reloadLocked()
                n
            } finally {
                _info.update { it.copy(busy = null) }
            }
        }
    }

    /** Delete all local data: the whole list and the numbers waiting for a lookup. */
    fun clearAll() {
        markedThisRun.value = emptySet()
        scope.launch {
            writes.withLock {
                try { store.clearAll() } catch (e: Throwable) { }
                reloadLocked()
            }
        }
    }

    private fun reloadLocked() {
        val start = TimeSource.Monotonic.markNow()
        val rows = try { store.loadAll() } catch (e: Throwable) { emptyList() }
        val built = NumberIndex.build(rows)
        _index.value = built
        _info.value = ListInfo(
            loaded = true,
            community = rows.count { it.kind == NumberKind.COMMUNITY },
            cached = rows.count { it.kind == NumberKind.CACHE },
            test = rows.count { it.kind == NumberKind.TEST },
            reported = rows.count { it.kind == NumberKind.REPORTED },
            inMemory = built.size,
            pending = try { store.pendingCount() } catch (e: Throwable) { 0 },
            loadMillis = start.elapsedNow().inWholeMilliseconds,
            location = store.location,
        )
    }

    /**
     * Test numbers are 10-digit numbers starting with 1 ("1000000000", "1000000001", …).
     * Indian phone numbers never start with 1, so these can't match a real caller.
     */
    fun testKey(i: Int): String = "1" + i.toString().padStart(9, '0')

    fun testRecords(count: Int): List<NumberRecord> = List(count) { i ->
        NumberRecord(testKey(i), NumberKind.TEST, score = 0.90 + (i % 10) / 100.0, reports = 1 + i % 20, label = "Test spam number")
    }
}

/** 100000 → "100,000". */
fun Int.withCommas(): String = toString().reversed().chunked(3).joinToString(",").reversed()
