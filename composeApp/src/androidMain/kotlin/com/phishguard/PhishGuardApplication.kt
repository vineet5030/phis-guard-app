package com.phishguard

import android.app.Application
import com.phishguard.data.storage.LocalData
import com.phishguard.data.storage.PrefsStore

/**
 * Runs before any screen, call screening or SMS check, so saved settings and
 * block/trust lists are already loaded when a call or SMS arrives.
 */
class PhishGuardApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        LocalData.install(PrefsStore(this))
    }
}
