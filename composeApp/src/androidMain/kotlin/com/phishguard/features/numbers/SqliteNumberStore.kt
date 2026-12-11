package com.phishguard.features.numbers

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * The local spam list on the phone, in SQLite (app-private, removed on uninstall):
 *  - community      spam numbers; column is_test says where each came from:
 *                   0 = other users (community sync), 1 = made-up test numbers, 2 = reported by you
 *  - score_cache    scores saved from online lookups
 *  - pending_lookup unknown callers to look up online later
 * Each table's primary key is the normalised number, so SQLite keeps an index on it.
 * The call path never queries these tables: [NumberLists] preloads them into memory.
 */
class SqliteNumberStore(context: Context) :
    SQLiteOpenHelper(context.applicationContext, "phishguard_numbers.db", null, 1), NumberStore {

    override val location = "SQLite database on this phone (app-private)"

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE community (number_key TEXT PRIMARY KEY NOT NULL, score INTEGER NOT NULL, " +
                "reports INTEGER NOT NULL, label TEXT NOT NULL, is_test INTEGER NOT NULL, updated_at INTEGER NOT NULL)",
        )
        db.execSQL("CREATE INDEX community_is_test ON community(is_test)")
        db.execSQL(
            "CREATE TABLE score_cache (number_key TEXT PRIMARY KEY NOT NULL, score INTEGER NOT NULL, " +
                "label TEXT NOT NULL, updated_at INTEGER NOT NULL)",
        )
        db.execSQL("CREATE TABLE pending_lookup (number_key TEXT PRIMARY KEY NOT NULL, first_seen INTEGER NOT NULL)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Version 1 is the first; later versions add migrations here (never drop the user's data).
    }

    override fun loadAll(): List<NumberRecord> {
        val db = readableDatabase
        val out = ArrayList<NumberRecord>()
        db.rawQuery("SELECT number_key, score, reports, label, is_test, updated_at FROM community", null).use { c ->
            while (c.moveToNext()) {
                out += NumberRecord(
                    key = c.getString(0),
                    kind = when (c.getInt(4)) { 1 -> NumberKind.TEST; 2 -> NumberKind.REPORTED; else -> NumberKind.COMMUNITY },
                    score = c.getInt(1) / 100.0,
                    reports = c.getInt(2),
                    label = c.getString(3),
                    updatedAt = c.getLong(5),
                )
            }
        }
        db.rawQuery("SELECT number_key, score, label, updated_at FROM score_cache", null).use { c ->
            while (c.moveToNext()) {
                out += NumberRecord(c.getString(0), NumberKind.CACHE, c.getInt(1) / 100.0, 0, c.getString(2), c.getLong(3))
            }
        }
        return out
    }

    override fun upsert(records: List<NumberRecord>) {
        if (records.isEmpty()) return
        val db = writableDatabase
        val community = db.compileStatement(
            "INSERT OR REPLACE INTO community (number_key, score, reports, label, is_test, updated_at) VALUES (?, ?, ?, ?, ?, ?)",
        )
        val cache = db.compileStatement(
            "INSERT OR REPLACE INTO score_cache (number_key, score, label, updated_at) VALUES (?, ?, ?, ?)",
        )
        db.beginTransaction()
        try {
            for (r in records) {
                val pct = (r.score.coerceIn(0.0, 1.0) * 100 + 0.5).toLong()
                if (r.kind == NumberKind.CACHE) {
                    cache.clearBindings()
                    cache.bindString(1, r.key); cache.bindLong(2, pct); cache.bindString(3, r.label); cache.bindLong(4, r.updatedAt)
                    cache.executeInsert()
                } else {
                    community.clearBindings()
                    community.bindString(1, r.key); community.bindLong(2, pct); community.bindLong(3, r.reports.toLong())
                    community.bindString(4, r.label); community.bindLong(5, sourceOf(r.kind))
                    community.bindLong(6, r.updatedAt)
                    community.executeInsert()
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
            community.close(); cache.close()
        }
    }

    override fun deleteKind(kind: NumberKind): Int =
        if (kind == NumberKind.CACHE) writableDatabase.delete("score_cache", null, null)
        else writableDatabase.delete("community", "is_test = ?", arrayOf(sourceOf(kind).toString()))

    override fun delete(kind: NumberKind, key: String) {
        if (kind == NumberKind.CACHE) writableDatabase.delete("score_cache", "number_key = ?", arrayOf(key))
        else writableDatabase.delete("community", "number_key = ? AND is_test = ?", arrayOf(key, sourceOf(kind).toString()))
    }

    private fun sourceOf(kind: NumberKind): Long = when (kind) {
        NumberKind.TEST -> 1
        NumberKind.REPORTED -> 2
        else -> 0
    }

    override fun addPending(keys: Collection<String>, atMillis: Long) {
        val db = writableDatabase
        keys.forEach { k ->
            db.insertWithOnConflict(
                "pending_lookup", null,
                ContentValues().apply { put("number_key", k); put("first_seen", atMillis) },
                SQLiteDatabase.CONFLICT_IGNORE,
            )
        }
    }

    override fun pendingCount(): Int =
        readableDatabase.rawQuery("SELECT COUNT(*) FROM pending_lookup", null).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }

    override fun clearAll() {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("community", null, null)
            db.delete("score_cache", null, null)
            db.delete("pending_lookup", null, null)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}
