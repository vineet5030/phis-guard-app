package com.phishguard

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.phishguard.core.PermissionStatus
import com.phishguard.core.PlatformActions
import com.phishguard.data.demo.DemoData
import com.phishguard.ui.PhishGuardApp
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** Windows 11 preview: a phone-sized window with the same UI and demo data. */
private object DesktopPreview : PlatformActions {
    override val name = "Windows preview"
    override val isPreview = true
    override fun permissionStatus() = PermissionStatus(callScreening = true, sms = true, notifications = true)
    override fun requestCallScreening() {}
    override fun requestSmsAccess() {}
    override fun openNotificationAccess() {}
    override fun timeLabel(): String = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
}

fun main() {
    DemoData.load()
    application { PreviewWindow() }
}

@androidx.compose.runtime.Composable
private fun androidx.compose.ui.window.ApplicationScope.PreviewWindow() {
    Window(
        onCloseRequest = ::exitApplication,
        title = "PhishGuard — Windows preview",
        state = rememberWindowState(size = DpSize(412.dp, 880.dp)),
    ) {
        PhishGuardApp(DesktopPreview, DesktopPreview.permissionStatus())
    }
}
