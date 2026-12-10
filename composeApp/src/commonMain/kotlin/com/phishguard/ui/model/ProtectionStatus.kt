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
    /** Date the built-in rule set was last changed. Update it whenever ScamLexicon / BrandRegistry change. */
    const val RULES_UPDATED = "10 Dec 2026"
    const val RULES_NOTE = "All detection rules ship inside the app and work offline. The app never downloads rules, so there is nothing unverified to load: " +
        "rules only change when you install a new version, and Android checks the app's signature before installing it. " +
        "Online rule updates would need a signed download that is checked before use; that is planned, not built."
    /** One-line answer, shown first. */
    const val DETECTION_SHORT = "Built-in rules with a weighted risk score, on this device. No trained AI model is used yet."

    /** Plain answer to "is this AI or rules?" Shown in Protection Status, Help and About. */
    const val DETECTION_NOTE = "Built-in rules find warning signs: scam phrases in English, Hindi and Hinglish, fake bank and brand links, " +
        "short and http links, spoofed or foreign caller IDs, OTP requests during calls. Each sign has a weight, and a logistic formula " +
        "(the same maths a logistic-regression AI model uses) turns them into a 0–100% risk score in under a millisecond. " +
        "Today the weights are set by hand from known scams: no trained AI model is used yet. Training them on public scam datasets is the next step."
    const val PLAY_NOTE = "Call screening uses Android's Caller ID & spam role (no call-log permission). Reading SMS uses RECEIVE_SMS, which Google Play " +
        "only allows for approved apps (the \"Caller ID, spam detection and spam blocking\" exception, via a Permissions Declaration Form). " +
        "Installed from an APK it works as normal. PhishGuard never deletes or hides SMS: that needs the default SMS app role."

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
