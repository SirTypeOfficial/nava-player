// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.palette.graphics.Palette
import coil3.BitmapImage
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import io.github.sirtypeofficial.nava.designsystem.ThemeMode
import io.github.sirtypeofficial.nava.designsystem.ThemeSettings
import io.github.sirtypeofficial.nava.designsystem.ThemeSource
import io.github.sirtypeofficial.nava.designsystem.buildColorScheme
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.context.GlobalContext

internal val LocalArtworkAccent = staticCompositionLocalOf<Color?> { null }

private const val ACCENT_CACHE_LIMIT = 64
private val accentCache = ConcurrentHashMap<Long, Int>()

internal fun pickArtworkAccent(vibrant: Int?, dominant: Int?, muted: Int?): Int? =
    vibrant ?: dominant ?: muted

@Composable
internal fun ArtworkColorTheme(
    albumId: Long?,
    content: @Composable () -> Unit,
) {
    val settings = remember {
        GlobalContext.get().get<SettingsRepository>()
    }
    val artworkColors by settings.artworkColors.collectAsStateWithLifecycle(false)
    val mode by settings.themeMode.collectAsStateWithLifecycle(ThemeMode.System)
    val amoled by settings.amoled.collectAsStateWithLifecycle(false)
    val rawAccent = rememberArtworkAccent(albumId)
    val themeAccent = if (artworkColors) rawAccent else null
    val dark = when (mode) {
        ThemeMode.Dark -> true
        ThemeMode.Light -> false
        ThemeMode.System -> isSystemInDarkTheme()
    }
    val scheme = if (themeAccent == null) {
        MaterialTheme.colorScheme
    } else {
        buildColorScheme(ThemeSource.Accent(themeAccent), dark = dark, amoled = amoled)
    }
    NavaTheme(
        settings = ThemeSettings(
            mode = if (dark) ThemeMode.Dark else ThemeMode.Light,
            amoled = false,
            source = ThemeSource.Dynamic,
        ),
        dynamicScheme = scheme,
    ) {
        CompositionLocalProvider(LocalArtworkAccent provides rawAccent?.let { Color(it) }) {
            content()
        }
    }
}

@Composable
internal fun rememberMiniPlayerAccent(albumId: Long?): Color? {
    val settings = remember { GlobalContext.get().get<SettingsRepository>() }
    val enabled by settings.artworkColors.collectAsStateWithLifecycle(false)
    val raw = rememberArtworkAccent(albumId)
    return if (enabled) raw?.let { Color(it) } else null
}

@Composable
internal fun rememberArtworkAccent(albumId: Long?): Int? {
    val context = LocalContext.current
    var accent by remember(albumId) {
        mutableStateOf(if (albumId == null || albumId == 0L) null else accentCache[albumId])
    }
    LaunchedEffect(albumId) {
        accent = if (albumId == null || albumId == 0L) null else accentCache[albumId]
        if (albumId == null || albumId == 0L || accent != null) return@LaunchedEffect
        accent = loadArtworkAccent(context.applicationContext, albumId)
    }
    return accent
}

private suspend fun loadArtworkAccent(context: Context, albumId: Long): Int? {
    accentCache[albumId]?.let { return it }
    return try {
        val uri = ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId)
        val request = ImageRequest.Builder(context)
            .data(uri)
            .allowHardware(false)
            .build()
        val result = SingletonImageLoader.get(context).execute(request)
        val success = result as? SuccessResult ?: return null
        val bitmap = (success.image as? BitmapImage)?.bitmap ?: return null
        val accent = withContext(Dispatchers.Default) {
            val palette = Palette.Builder(bitmap).resizeBitmapArea(64 * 64).generate()
            pickArtworkAccent(
                palette.vibrantSwatch?.rgb,
                palette.dominantSwatch?.rgb,
                palette.mutedSwatch?.rgb,
            )
        }
        if (accent != null) storeAccent(albumId, accent)
        accent
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }
}

private fun storeAccent(albumId: Long, rgb: Int) {
    if (accentCache.size >= ACCENT_CACHE_LIMIT) {
        accentCache.keys.firstOrNull()?.let(accentCache::remove)
    }
    accentCache[albumId] = rgb
}
