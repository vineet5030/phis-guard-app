package com.phishguard.data.storage

/**
 * A tiny key → text store. Android saves it in the app's private
 * SharedPreferences; the Windows preview saves it in a file under %APPDATA%.
 * Tests use [InMemoryStore], so they never touch real saved data.
 */
interface KeyValueStore {
    fun get(key: String): String?
    fun put(key: String, value: String)
    fun remove(key: String)
    fun clearAll()
    /** Where the data lives, shown in Privacy & Data. */
    val location: String
}

class InMemoryStore : KeyValueStore {
    private val map = LinkedHashMap<String, String>()
    override fun get(key: String) = map[key]
    override fun put(key: String, value: String) { map[key] = value }
    override fun remove(key: String) { map.remove(key) }
    override fun clearAll() = map.clear()
    override val location = "memory only (not saved)"
}
