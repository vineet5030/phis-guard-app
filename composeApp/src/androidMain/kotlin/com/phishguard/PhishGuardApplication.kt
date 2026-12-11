package com.phishguard

import android.app.Application
import com.phishguard.core.initPhoneNumbers
import com.phishguard.data.storage.LocalData
import com.phishguard.features.calls.ContactsCache
import com.phishguard.data.storage.PrefsStore
import com.phishguard.features.numbers.NumberLists
import com.phishguard.features.scoring.TextModel
import com.phishguard.features.calls.NumberModel
import com.phishguard.features.numbers.SqliteNumberStore

/**
 * Runs before any screen, call screening or SMS check, so saved settings and
 * block/trust lists are already loaded when a call or SMS arrives.
 */
class PhishGuardApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Order matters: number parsing first (saved lists are re-keyed with it), then saved data,
        // then contacts in memory, then the local spam list (SQLite → memory, in the background;
        // the call service waits briefly for it if a call arrives during start-up).
        initPhoneNumbers()
        LocalData.install(PrefsStore(this))
        ContactsCache.start(this)
        NumberLists.install(SqliteNumberStore(this))
        Thread { TextModel.warmUp(); NumberModel.warmUp() }.start()   // AI model weights loaded off the main thread
    }
}
