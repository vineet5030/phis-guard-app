package com.phishguard.features.calls

import android.Manifest
import android.content.Context
import android.os.SystemClock
import android.telephony.TelephonyManager
import com.phishguard.core.hasPermission

/**
 * Remembers recent incoming calls so we can spot:
 * - the same number calling again and again (burst calling)
 * - an OTP SMS arriving while you're on a call with an unknown number (OTP guard)
 */
object CallStateTracker {

    private const val TEN_MINUTES = 10 * 60 * 1000L
    private const val UNKNOWN_CALL_WINDOW = 20 * 60 * 1000L

    private val recent = ArrayDeque<Pair<String, Long>>()

    @Volatile
    private var lastUnknownCallAt = 0L

    /** Records a call and returns how many earlier calls this number made in the last 10 minutes. */
    @Synchronized
    fun noteIncoming(normalizedNumber: String): Int {
        val now = SystemClock.elapsedRealtime()
        while (recent.isNotEmpty() && now - recent.first().second > TEN_MINUTES) recent.removeFirst()
        val earlier = recent.count { it.first == normalizedNumber }
        recent.addLast(normalizedNumber to now)
        return earlier
    }

    fun markUnknownCall() {
        lastUnknownCallAt = SystemClock.elapsedRealtime()
    }

    /** True when the phone is on a call AND an unknown number called in the last 20 minutes. */
    fun isOnCallWithUnknown(context: Context): Boolean {
        if (!context.hasPermission(Manifest.permission.READ_PHONE_STATE)) return false
        val tm = context.getSystemService(TelephonyManager::class.java) ?: return false
        val state = try {
            @Suppress("DEPRECATION")
            tm.callState
        } catch (e: SecurityException) {
            return false
        }
        if (state == TelephonyManager.CALL_STATE_IDLE) {
            lastUnknownCallAt = 0L      // no call now, so any earlier unknown call has ended
            return false
        }
        val sinceUnknown = SystemClock.elapsedRealtime() - lastUnknownCallAt
        return state == TelephonyManager.CALL_STATE_OFFHOOK && lastUnknownCallAt > 0 && sinceUnknown < UNKNOWN_CALL_WINDOW
    }
}
