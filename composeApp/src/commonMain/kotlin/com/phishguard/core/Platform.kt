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

    /** Can this device read a QR code from a picture? */
    val supportsQr: Boolean get() = false

    /**
     * Lets the user pick a picture (photo or screenshot of a QR code) and reads the
     * code in it, on the device. Needs no camera or storage permission on Android.
     */
    fun pickQrImage(onResult: (QrResult) -> Unit) {
        onResult(QrResult.Failed("QR reading isn't available here."))
    }

    /** Can this device scan a QR code with the camera? */
    val supportsQrCamera: Boolean get() = false

    /** Opens a camera QR scanner (Android with Google Play services). */
    fun scanQrWithCamera(onResult: (QrResult) -> Unit) {
        onResult(QrResult.Failed("Camera scanning isn't available here. Use Choose QR image."))
    }
}

/** What reading a QR code from a picture gave. */
sealed interface QrResult {
    data class Found(val text: String) : QrResult
    data object NoCode : QrResult
    data object Cancelled : QrResult
    data class Failed(val why: String) : QrResult
}

data class PermissionStatus(
    val callScreening: Boolean,
    val sms: Boolean,
    val notifications: Boolean,
)
