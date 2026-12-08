// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.shortcuts

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.net.Uri
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.sirtypeofficial.nava.MainActivity
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.library.DynamicShortcutSpec
import io.github.sirtypeofficial.nava.library.ResolvedPlayback
import io.github.sirtypeofficial.nava.ui.components.SongArtwork
import io.github.sirtypeofficial.nava.ui.components.SongArtworkFetcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ShortcutLaunch(val serial: Int, val target: ResolvedPlayback)

@Composable
fun rememberPinShortcut(
    report: (String) -> Unit,
): (id: String, label: String, uri: String, albumIds: List<Long>) -> Unit {
    val context = LocalContext.current
    val shortcuts = remember(context) { HomeScreenShortcuts(context) }
    val unsupported = stringResource(R.string.shortcut_pin_unsupported)
    val scope = rememberCoroutineScope()
    return { id, label, uri, albumIds ->
        scope.launch {
            if (!shortcuts.supportsPin()) {
                report(unsupported)
            } else {
                shortcuts.requestPin(id, label, uri, albumIds)
            }
        }
    }
}

class HomeScreenShortcuts(private val context: Context) {
    fun supportsPin(): Boolean = ShortcutManagerCompat.isRequestPinShortcutSupported(context)

    suspend fun requestPin(id: String, label: String, uri: String, albumIds: List<Long>): Boolean {
        if (!supportsPin()) return false
        val info = withContext(Dispatchers.IO) { shortcutInfo(id, label, uri, albumIds, rank = 0) }
        return withContext(Dispatchers.Main.immediate) {
            ShortcutManagerCompat.requestPinShortcut(context, info, null)
        }
    }

    suspend fun publish(specs: List<DynamicShortcutSpec>) {
        val infos = withContext(Dispatchers.IO) {
            specs.mapIndexed { index, spec ->
                shortcutInfo(spec.id, spec.label, spec.uri, spec.albumIds, index)
            }
        }
        ShortcutManagerCompat.setDynamicShortcuts(context, infos)
    }

    private fun shortcutInfo(
        id: String,
        label: String,
        uri: String,
        albumIds: List<Long>,
        rank: Int,
    ): ShortcutInfoCompat {
        val shown = label.ifBlank { context.getString(R.string.app_name) }
        val builder = ShortcutInfoCompat.Builder(context, id)
            .setShortLabel(shown.take(SHORT_LABEL))
            .setLongLabel(shown)
            .setRank(rank)
            .setIntent(explicitShortcutIntent(uri))
        val icon = runCatching { iconFor(albumIds) }.getOrNull()
        builder.setIcon(icon ?: IconCompat.createWithResource(context, R.mipmap.ic_launcher))
        return builder.build()
    }

    private fun explicitShortcutIntent(uri: String): Intent =
        Intent(Intent.ACTION_VIEW).apply {
            component = ComponentName(context, MainActivity::class.java)
            data = Uri.parse(uri)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

    private fun iconFor(albumIds: List<Long>): IconCompat? {
        val tiles = albumIds.mapNotNull { albumId ->
            SongArtworkFetcher(
                SongArtwork(mediaStoreId = null, albumId = albumId, edgePx = COLLAGE_PX),
                context,
            ).load()
        }
        if (tiles.isEmpty()) return null
        return IconCompat.createWithAdaptiveBitmap(collageBitmap(tiles, COLLAGE_PX))
    }
}

internal fun collageBitmap(tiles: List<Bitmap>, sizePx: Int): Bitmap {
    val size = sizePx.coerceAtLeast(1)
    val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    canvas.drawColor(android.graphics.Color.BLACK)
    val drawn = tiles.take(4)
    if (drawn.size == 1) {
        canvas.drawBitmap(drawn[0], null, Rect(0, 0, size, size), null)
        return out
    }
    val half = size / 2
    drawn.forEachIndexed { index, bitmap ->
        val left = if (index % 2 == 0) 0 else half
        val top = if (index < 2) 0 else half
        canvas.drawBitmap(bitmap, null, Rect(left, top, left + half, top + half), null)
    }
    return out
}

private const val COLLAGE_PX = 432
private const val SHORT_LABEL = 40
