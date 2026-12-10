package com.phishguard.ui.model

import com.phishguard.core.PermissionStatus
import com.phishguard.features.settings.Settings

/** The 4 states a protection can be in. */
enum class ProtState(val label: String) {
    LIVE("Live"),
    OFF("Switched off"),
    NEEDS_PERMISSION("Needs permission"),
    SIMULATED("Simulated (preview)"),
}

data class ProtectionLine(val name: String, val state: ProtState, val needs: String)

/** Works out, for each protection, whether it is really running on this device. */
object ProtectionStatus {
    const val RULES_VERSION = "Built-in rules v0.2.0"
    const val RULES_NOTE = "All detection rules ship inside the app and work offline. There are no online rule updates yet, so new scam patterns arrive with app updates."

    fun lines(settings: Settings, perms: PermissionStatus, preview: Boolean): List<ProtectionLine> {
        fun state(on: Boolean, granted: Boolean) = when {
            !on -> ProtState.OFF
            preview -> ProtState.SIMULATED
            !granted -> ProtState.NEEDS_PERMISSION
            else -> ProtState.LIVE
        }
        return listOf(
            ProtectionLine("Call screening", state(settings.callProtection, perms.callScreening), "Caller ID & spam app role"),
            ProtectionLine("SMS scam filter", state(settings.smsProtection, perms.sms), "Read SMS permission"),
            ProtectionLine("Email check", state(settings.emailProtection, perms.notifications), "Notification access"),
            ProtectionLine("Links in SMS / email / chats", state(settings.linkProtection, perms.sms || perms.notifications), "Read SMS or notification access"),
            ProtectionLine("OTP guard", state(settings.otpGuard, perms.sms), "Read SMS + phone state"),
            ProtectionLine("Quick Scan (manual)", ProtState.LIVE, "Nothing, always works"),
        )
    }
}
