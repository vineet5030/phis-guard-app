package com.phishguard.data.storage

import android.content.Context

/** Saves PhishGuard data in the app's private SharedPreferences (deleted on uninstall). */
class PrefsStore(context: Context) : KeyValueStore {
    private val prefs = context.applicationContext.getSharedPreferences("phishguard_data", Context.MODE_PRIVATE)
    override fun get(key: String): String? = prefs.getString(key, null)
    override fun put(key: String, value: String) { prefs.edit().putString(key, value).apply() }
    override fun remove(key: String) { prefs.edit().remove(key).apply() }
    override fun clearAll() { prefs.edit().clear().apply() }
    override val location = "app-private storage on this phone (removed if you uninstall)"
}
