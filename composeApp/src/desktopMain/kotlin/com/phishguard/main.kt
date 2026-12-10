package com.phishguard

import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ApplicationScope
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.phishguard.core.PermissionStatus
import com.phishguard.core.PlatformActions
import com.phishguard.core.QrResult
import com.phishguard.features.links.QrFilePicker
import com.phishguard.data.demo.DemoData
import com.phishguard.data.storage.FileStore
import com.phishguard.features.numbers.InMemoryNumberStore
import com.phishguard.features.numbers.NumberLists
import com.phishguard.data.storage.LocalData
import com.phishguard.ui.PhishGuardApp
import java.awt.GraphicsEnvironment
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** Windows 11 preview: a phone-sized window with the same UI and demo data. */
private object DesktopPreview : PlatformActions {
    override val name = "Windows preview"
    override val isPreview = true
    // A PC has no calls or SMS, so nothing is really granted. The UI shows "Android only".
    override fun permissionStatus() = PermissionStatus(callScreening = false, sms = false, notifications = false)
    override fun requestCallScreening() {}
    override fun requestSmsAccess() {}
    override fun openNotificationAccess() {}
    override fun timeLabel(): String = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
    // Reading a QR from a picture file works on a PC too (same decoder as the phone).
    override val supportsQr = true
    override fun pickQrImage(onResult: (QrResult) -> Unit) = onResult(QrFilePicker.pickAndRead())
}

/** A typical Android phone screen in dp (Pixel 8 / Galaxy S-class): 412 × 915. */
private const val PHONE_WIDTH = 412
private const val PHONE_HEIGHT = 915

fun main() {
    // Load what earlier runs saved (settings, lists, feedback, log). Samples are added
    // only on the very first start; after that use Settings → Load / Reset Demo Data.
    // Nothing you saved is cleared.
    LocalData.install(FileStore())
    NumberLists.install(InMemoryNumberStore())
    if (LocalData.isFirstRun) DemoData.load()
    application { PreviewWindow() }
}

@Composable
private fun ApplicationScope.PreviewWindow() {
    // Keep the phone shape, but shrink it if the PC screen (minus the taskbar) is shorter.
    val usable = GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
    val height = minOf(PHONE_HEIGHT, usable.height - 40)
    Window(
        onCloseRequest = ::exitApplication,
        title = "PhishGuard — phone preview (${PHONE_WIDTH}×$height dp)",
        state = rememberWindowState(
            size = DpSize(PHONE_WIDTH.dp, height.dp),
            position = WindowPosition(Alignment.Center),
        ),
    ) {
        PhishGuardApp(DesktopPreview, DesktopPreview.permissionStatus(), intro = true)
    }
}
