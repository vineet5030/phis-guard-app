package com.phishguard.features.settings

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/** The switches on the Settings screen. The Android services read these before acting. */
data class Settings(
    val callProtection: Boolean = true,
    val smsProtection: Boolean = true,
    val emailProtection: Boolean = true,
    val linkProtection: Boolean = true,
    val otpGuard: Boolean = true,
    /** When on, calls scored BLOCK are rejected silently. When off, they only show a warning. */
    val autoRejectCalls: Boolean = true,
    /** How long the activity log is kept on the device. Lists and settings are kept until you delete them. */
    val logRetention: LogRetention = LogRetention.DAYS_30,
    /** Bigger text across the app (on top of the phone's own font size). */
    val largeText: Boolean = false,
)

/** Activity-log retention choices shown in Privacy & Data. */
enum class LogRetention(val label: String, val days: Int?) {
    SESSION("Don't save (cleared when the app closes)", 0),
    DAYS_7("7 days", 7),
    DAYS_30("30 days", 30),
    FOREVER("Until I delete it", null),
}

object ProtectionSettings {
    private val _state = MutableStateFlow(Settings())
    val state: StateFlow<Settings> = _state

    val current: Settings get() = _state.value

    fun update(change: (Settings) -> Settings) = _state.update(change)

    /** Puts back settings saved by an earlier run (called once at start-up). */
    fun restore(saved: Settings) { _state.value = saved }
}
