package com.phishguard

import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.phishguard.core.QrResult
import com.phishguard.data.storage.FileStore
import com.phishguard.features.links.QrFilePicker
import com.phishguard.features.links.QrPixels
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Uses a temp folder only: never touches the real saved data in %APPDATA%\PhishGuard. */
class StorageAndQrTest {

    @Test fun fileStoreSurvivesRestart() {
        val dir = createTempDirectory("pg-store").toFile()
        val file = File(dir, "data.properties")
        FileStore(file).apply { put("blockedNumbers", "9876543210\n1401234567"); put("x", "1"); remove("x") }
        val reopened = FileStore(file)   // a new instance = the app started again
        assertEquals("9876543210\n1401234567", reopened.get("blockedNumbers"))
        assertNull(reopened.get("x"))
        dir.deleteRecursively()
    }

    @Test fun readsQrFromPicture() {
        val text = "http://sbi-kyc-update.xyz/login"
        val m = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 300, 300)
        val img = BufferedImage(m.width, m.height, BufferedImage.TYPE_INT_RGB)
        for (x in 0 until m.width) for (y in 0 until m.height) img.setRGB(x, y, if (m[x, y]) 0x000000 else 0xFFFFFF)
        val px = img.getRGB(0, 0, img.width, img.height, null, 0, img.width)
        assertEquals(text, QrPixels.decode(img.width, img.height, px))

        val dir = createTempDirectory("pg-qr").toFile()
        val png = File(dir, "qr.png").also { ImageIO.write(img, "png", it) }
        assertEquals(QrResult.Found(text), QrFilePicker.read(png))
        val blank = File(dir, "blank.png").also { ImageIO.write(BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB), "png", it) }
        assertEquals(QrResult.NoCode, QrFilePicker.read(blank))
        val notAPicture = File(dir, "notes.png").also { it.writeText("hello") }
        val bad = QrFilePicker.read(notAPicture)
        kotlin.test.assertTrue(bad is QrResult.Failed && "notes.png" in bad.why, bad.toString())
        dir.deleteRecursively()
    }
}
