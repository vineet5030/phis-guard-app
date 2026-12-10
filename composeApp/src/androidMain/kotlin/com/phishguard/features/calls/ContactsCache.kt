package com.phishguard.features.calls

import android.Manifest
import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.HandlerThread
import android.provider.ContactsContract
import android.util.Log
import com.phishguard.core.hasPermission
import com.phishguard.core.phoneKey

/**
 * Every saved contact's number, normalised, in a HashSet in memory, so the call path
 * never queries the database. Loaded at app start, reloaded (on a background thread)
 * whenever contacts change. Needs READ_CONTACTS; without it the set stays empty.
 */
object ContactsCache {
    private const val TAG = "PhishGuard"

    @Volatile private var numbers: Set<String> = emptySet()
    /** True once the first load finished; before that the call path falls back to a direct lookup. */
    @Volatile var isLoaded: Boolean = false
        private set

    private var observer: ContentObserver? = null
    private val worker by lazy { HandlerThread("pg-contacts").apply { start() } }
    private val handler by lazy { Handler(worker.looper) }

    fun size(): Int = numbers.size

    fun contains(raw: String): Boolean = phoneKey(raw).let { it.isNotEmpty() && it in numbers }

    /** Safe to call more than once (e.g. again after the user grants the contacts permission). */
    @Synchronized
    fun start(context: Context) {
        val app = context.applicationContext
        if (!app.hasPermission(Manifest.permission.READ_CONTACTS)) return
        if (observer == null) {
            observer = object : ContentObserver(handler) {
                override fun onChange(selfChange: Boolean) {
                    // Contacts often change in bursts (sync); wait a moment and load once.
                    handler.removeCallbacksAndMessages(null)
                    handler.postDelayed({ load(app) }, 1500)
                }
            }
            app.contentResolver.registerContentObserver(ContactsContract.CommonDataKinds.Phone.CONTENT_URI, true, observer!!)
        }
        handler.post { load(app) }
    }

    private fun load(context: Context) {
        val t0 = System.nanoTime()
        val set = HashSet<String>()
        try {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                null, null, null,
            )?.use { c ->
                val col = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (c.moveToNext()) {
                    val key = phoneKey(c.getString(col).orEmpty())
                    if (key.isNotEmpty()) set += key
                }
            }
            numbers = set
            isLoaded = true
            Log.i(TAG, "contacts cache: ${set.size} numbers in ${(System.nanoTime() - t0) / 1_000_000} ms")
        } catch (e: Exception) {
            Log.w(TAG, "contacts cache load failed; calls fall back to direct lookup", e)
        }
    }
}
