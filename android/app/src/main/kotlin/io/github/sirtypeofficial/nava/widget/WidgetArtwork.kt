// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import io.github.sirtypeofficial.nava.player.platform.TRACK_ART_SCHEME
import io.github.sirtypeofficial.nava.player.platform.WIDGET_ART_PX
import io.github.sirtypeofficial.nava.player.platform.loadTrackArtBitmap
import io.github.sirtypeofficial.nava.player.platform.widgetSampleSize

internal fun decodeWidgetArtwork(context: Context, uri: String?, targetPx: Int = WIDGET_ART_PX): Bitmap? {
    if (uri.isNullOrBlank()) return null
    if (uri.startsWith("$TRACK_ART_SCHEME://")) {
        return try {
            val art = loadTrackArtBitmap(context, uri, targetPx) ?: return null
            val edge = maxOf(art.width, art.height)
            if (edge <= targetPx || edge == 0) {
                art
            } else {
                val scale = targetPx.toFloat() / edge
                val width = (art.width * scale).toInt().coerceAtLeast(1)
                val height = (art.height * scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(art, width, height, true).also { scaled -> if (scaled != art) art.recycle() }
            }
        } catch (_: Exception) {
            null
        }
    }
    val parsed = runCatching { Uri.parse(uri) }.getOrNull() ?: return null
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(parsed)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = widgetSampleSize(bounds.outWidth, bounds.outHeight, targetPx)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = context.contentResolver.openInputStream(parsed)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        } ?: return null
        val edge = maxOf(decoded.width, decoded.height)
        if (edge <= targetPx || edge == 0) {
            decoded
        } else {
            val scale = targetPx.toFloat() / edge
            val width = (decoded.width * scale).toInt().coerceAtLeast(1)
            val height = (decoded.height * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(decoded, width, height, true).also { scaled ->
                if (scaled != decoded) decoded.recycle()
            }
        }
    } catch (_: Exception) {
        null
    }
}
