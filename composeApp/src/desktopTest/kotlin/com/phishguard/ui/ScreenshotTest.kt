package com.phishguard.ui

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import com.phishguard.core.PermissionStatus
import com.phishguard.core.PlatformActions
import com.phishguard.data.demo.DemoData
import com.phishguard.ui.navigation.Tab
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * UI test: draws every tab with demo data at a typical Android phone size
 * (412 × 915 dp, like a Pixel) and saves PNGs to composeApp/build/screenshots/.
 * Run:  gradlew :composeApp:desktopTest
 * It fails if a screen crashes while drawing or comes out blank.
 */
class ScreenshotTest {

    private object FakePhone : PlatformActions {
        override val name = "Android preview"
        override val isPreview = false
        override fun permissionStatus() = PermissionStatus(callScreening = true, sms = true, notifications = true)
        override fun requestCallScreening() {}
        override fun requestSmsAccess() {}
        override fun openNotificationAccess() {}
        override fun timeLabel() = "12:30"
    }

    private object WindowsPreview : PlatformActions by FakePhone {
        override val name = "Windows preview"
        override val isPreview = true
        override val supportsQr = true   // like the real Windows preview, so the "Choose QR image" row is in the screenshot
        override fun permissionStatus() = PermissionStatus(callScreening = false, sms = false, notifications = false)
    }

    private fun render(platform: PlatformActions, tab: Tab, file: String) {
        val density = 2.625f
        val scene = ImageComposeScene(
            width = (412 * density).toInt(),
            height = (915 * density).toInt(),
            density = Density(density),
        ) {
            PhishGuardApp(platform, platform.permissionStatus(), startTab = tab, animate = false)
        }
        scene.render(0)
        val png = scene.render(2_000_000_000L).encodeToData()!!.bytes
        File("build/screenshots").apply { mkdirs() }.resolve(file).writeBytes(png)
        scene.close()
        assertTrue(png.size > 20_000, "$file looks blank")
    }

    /** The Windows preview must say "simulated", not claim live protection. */
    @Test
    fun renderWindowsPreviewMode() {
        DemoData.load()
        render(WindowsPreview, Tab.HOME, "preview_home.png")
        render(WindowsPreview, Tab.SHIELD, "preview_shield.png")
        render(WindowsPreview, Tab.SETTINGS, "preview_settings.png")
    }

    @Test
    fun renderEveryTab() {
        DemoData.load()
        val outDir = File("build/screenshots").apply { mkdirs() }
        val density = 2.625f
        Tab.entries.forEach { tab ->
            val scene = ImageComposeScene(
                width = (412 * density).toInt(),
                height = (915 * density).toInt(),
                density = Density(density),
            ) {
                PhishGuardApp(FakePhone, FakePhone.permissionStatus(), startTab = tab, animate = false)
            }
            scene.render(0)
            val image = scene.render(2_000_000_000L) // let entry animations finish
            val png = image.encodeToData()!!.bytes
            File(outDir, "${tab.name.lowercase()}.png").writeBytes(png)
            scene.close()
            assertTrue(png.size > 20_000, "${tab.name} screenshot looks blank")
        }
    }
}
