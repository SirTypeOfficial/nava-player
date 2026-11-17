// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.telegram

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

internal data class QrMatrix(
    val width: Int,
    val height: Int,
    private val dark: BooleanArray,
) {
    fun isDark(x: Int, y: Int): Boolean = dark[y * width + x]
}

/** Quiet zone included. Dark modules are true. The link is not logged. */
internal fun encodeLoginQr(link: String): QrMatrix {
    val hints = mapOf(
        EncodeHintType.MARGIN to 4,
        EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
    )
    val bits = QRCodeWriter().encode(link, BarcodeFormat.QR_CODE, 0, 0, hints)
    val width = bits.width
    val height = bits.height
    val dark = BooleanArray(width * height)
    for (y in 0 until height) {
        for (x in 0 until width) {
            dark[y * width + x] = bits.get(x, y)
        }
    }
    return QrMatrix(width, height, dark)
}

/** Black modules on white, including the quiet zone. Safe to call off the main thread. */
internal fun QrMatrix.toImageBitmap(modulePx: Int = 10): ImageBitmap {
    val size = width * modulePx
    val bitmap = ImageBitmap(size, size)
    val canvas = Canvas(bitmap)
    val white = Paint().apply { color = Color.White }
    val black = Paint().apply { color = Color.Black }
    canvas.drawRect(Rect(0f, 0f, size.toFloat(), size.toFloat()), white)
    val module = modulePx.toFloat()
    for (y in 0 until height) {
        for (x in 0 until width) {
            if (!isDark(x, y)) continue
            val left = x * module
            val top = y * module
            canvas.drawRect(Rect(left, top, left + module, top + module), black)
        }
    }
    return bitmap
}
