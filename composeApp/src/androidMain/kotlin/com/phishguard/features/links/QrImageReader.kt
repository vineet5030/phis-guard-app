package com.phishguard.features.links

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import com.phishguard.core.QrResult

/** Opens the picture the user picked and reads the QR code in it. */
object QrImageReader {
    private const val MAX_SIDE = 2000

    fun read(context: Context, uri: Uri): QrResult = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > MAX_SIDE) sample *= 2
        val bmp = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        }
        if (bmp == null) {
            QrResult.Failed("Couldn't open that picture.")
        } else {
            val px = IntArray(bmp.width * bmp.height)
            bmp.getPixels(px, 0, bmp.width, 0, 0, bmp.width, bmp.height)
            QrPixels.decode(bmp.width, bmp.height, px)?.let { QrResult.Found(it) } ?: QrResult.NoCode
        }
    } catch (e: Exception) {
        QrResult.Failed("Couldn't read that picture.")
    }
}
