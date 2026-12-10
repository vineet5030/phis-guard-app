package com.phishguard.features.links

import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.NotFoundException
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader

/** Finds and reads a QR code in a picture's pixels (ARGB), fully on the device. Null if there is none. */
object QrPixels {
    private val hints = mapOf(
        DecodeHintType.TRY_HARDER to true,
        DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
    )

    fun decode(width: Int, height: Int, argb: IntArray): String? {
        val source = RGBLuminanceSource(width, height, argb)
        // Hybrid works best on photos; the global one catches some flat screenshots it misses.
        for (bitmap in listOf(BinaryBitmap(HybridBinarizer(source)), BinaryBitmap(GlobalHistogramBinarizer(source)))) {
            try {
                return QRCodeReader().decode(bitmap, hints).text
            } catch (e: NotFoundException) {
                // try the next binarizer
            } catch (e: Exception) {
                // checksum / format errors: try the next binarizer
            }
        }
        return null
    }
}
