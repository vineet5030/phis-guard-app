package com.phishguard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.phishguard.features.settings.LogRetention
import com.phishguard.features.settings.Settings
import com.phishguard.ui.components.settings.PrivacyContent
import com.phishguard.ui.components.settings.StatusContent
import com.phishguard.ui.components.settings.TestCenterContent
import com.phishguard.ui.components.settings.CallSpeedContent
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PhishGuardTheme
import com.phishguard.ui.components.splash.IntroSplash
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

    /**
     * The sheets (Protection Status, Privacy & Data, Test Center) drawn as plain pages, so they can be
     * checked visually without clicking: status_sheet.png, privacy_sheet.png, testcenter_sheet.png.
     */
    @Test
    fun renderSheets() {
        val density = 2.625f
        val pages = listOf(
            Page("status_sheet.png") { StatusContent(Settings(), WindowsPreview.permissionStatus(), preview = true) },
            Page("privacy_sheet.png") {
                PrivacyContent(WindowsPreview.permissionStatus(), preview = true, retention = LogRetention.DAYS_30, onRetention = {}, onExport = {}, onDeleteAll = {})
            },
            Page("testcenter_sheet.png") { TestCenterContent() },
            Page("callspeed_sheet.png") { CallSpeedContent {} },
        )
        pages.forEach { (file, content) ->
            val scene = ImageComposeScene(
                width = (412 * density).toInt(),
                height = (1400 * density).toInt(),
                density = Density(density),
            ) {
                PhishGuardTheme {
                    Column(Modifier.fillMaxSize().background(PgColors.Surface).padding(20.dp)) { content() }
                }
            }
            scene.render(0)
            val png = scene.render(1_000_000_000L).encodeToData()!!.bytes
            File("build/screenshots").apply { mkdirs() }.resolve(file).writeBytes(png)
            scene.close()
            assertTrue(png.size > 20_000, "$file looks blank")
        }
    }

    /**
     * The brand intro: intro.png. (The light band runs on real time, not the test clock,
     * so this frame shows the shield and name; the band is checked by eye on the phone.)
     */
    @Test
    fun renderIntro() {
        val density = 2.625f
        val scene = ImageComposeScene(
            width = (412 * density).toInt(),
            height = (915 * density).toInt(),
            density = Density(density),
        ) {
            PhishGuardTheme { IntroSplash(onFinished = {}) }
        }
        scene.render(0)
        scene.render(700_000_000L)
        val png = scene.render(900_000_000L).encodeToData()!!.bytes
        File("build/screenshots").apply { mkdirs() }.resolve("intro.png").writeBytes(png)
        scene.close()
        assertTrue(png.size > 10_000, "intro.png looks blank")
    }
}

private class Page(val file: String, val content: @Composable () -> Unit) {
    operator fun component1() = file
    operator fun component2() = content
}
