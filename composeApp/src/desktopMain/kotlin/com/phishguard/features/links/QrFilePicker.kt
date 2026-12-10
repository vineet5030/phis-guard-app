package com.phishguard.features.links

import com.phishguard.core.QrResult
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import javax.imageio.ImageIO

/** Windows preview: pick a PNG/JPG with a QR code and read it. */
object QrFilePicker {
    fun pickAndRead(): QrResult {
        val dialog = FileDialog(null as Frame?, "Choose a picture with a QR code", FileDialog.LOAD)
        dialog.setFilenameFilter { _, name -> name.lowercase().let { it.endsWith(".png") || it.endsWith(".jpg") || it.endsWith(".jpeg") || it.endsWith(".bmp") || it.endsWith(".gif") } }
        dialog.isVisible = true
        val name = dialog.file ?: return QrResult.Cancelled
        return read(File(dialog.directory, name))
    }

    fun read(file: File): QrResult = try {
        val img = ImageIO.read(file) ?: return QrResult.Failed("That file isn't a picture PhishGuard can open.")
        val px = img.getRGB(0, 0, img.width, img.height, null, 0, img.width)
        QrPixels.decode(img.width, img.height, px)?.let { QrResult.Found(it) } ?: QrResult.NoCode
    } catch (e: Exception) {
        QrResult.Failed("Couldn't read that picture.")
    }
}
