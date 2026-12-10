package com.phishguard.core

/**
 * What the shared UI can ask the device to do. Android does the real work;
 * the Windows preview shows a note instead, because a PC has no calls or SMS.
 */
interface PlatformActions {
    /** "Android" or "Windows preview". */
    val name: String
    val isPreview: Boolean

    /** Is PhishGuard allowed to screen calls / read SMS / read mail-app notifications? */
    fun permissionStatus(): PermissionStatus

    fun requestCallScreening()
    fun requestSmsAccess()
    fun openNotificationAccess()

    /** Current time as "HH:mm" for new log entries. */
    fun timeLabel(): String
}

data class PermissionStatus(
    val callScreening: Boolean,
    val sms: Boolean,
    val notifications: Boolean,
)
