package com.phishguard.ui.model

/** What each status word on a module means, for the module detail sheet. */
object StatusWords {
    fun explain(status: String): String = when {
        status == "Active" -> "Switched on, and Android has given PhishGuard the access it needs, so it really runs on this phone."
        status == "Simulated" -> "Windows preview: nothing real is protected here. On an Android phone this shows Active, Needs access or Off."
        status == "Needs access" -> "Switched on, but a permission is missing, so it isn't running yet. Grant it in Settings → Permissions."
        status == "Off" -> "Switched off in Settings."
        status == "Warn only" -> "Risky calls ring with a warning instead of being dropped. Change it in Settings → Call handling."
        status == "On" -> "Calls scored 85% or more are rejected automatically."
        status.endsWith("Blocked") || status.endsWith("Caught") || status.endsWith("Trusted") ->
            "A count from your own activity log and lists on this device."
        else -> status
    }
}
