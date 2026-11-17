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
import coil3.request.crossfade
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import io.github.sirtypeofficial.nava.designsystem.tintKeepingContrast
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

private const val ACCENT_SAMPLE_PX = 128

internal val LocalArtworkAccent = staticCompositionLocalOf<Color?> { null }

internal fun pickArtworkAccent(vibrant: Int?, dominant: Int?, muted: Int?): Int? =
    vibrant ?: dominant ?: muted

/** Opaque mini-player fill. No artwork colour keeps [surface]. */
internal fun miniPlayerFill(surface: Color, accent: Color?, text: Color): Color {
    if (accent == null) return surface
    return tintKeepingContrast(surface, accent, text, 0.55f)
}

internal fun artworkAccentKey(albumId: Long?): Long? = albumId?.takeIf { it != 0L }

internal class ArtworkAccentCache(private val limit: Int = 64) {
    private val values = ConcurrentHashMap<Long, Int>()

    fun get(key: Long): Int? = values[key]

    fun put(key: Long, rgb: Int) {
        if (values.size >= limit && !values.containsKey(key)) {
            values.keys.firstOrNull()?.let(values::remove)
        }
        values[key] = rgb
    }

    fun size(): Int = values.size
}

internal val artworkAccentCache = ArtworkAccentCache()

@Composable
internal fun ArtworkColorTheme(
    albumId: Long?,
    content: @Composable () -> Unit,
) {
    val settings = remember {
        GlobalContext.get().get<SettingsRepository>()
    }
    val artworkColors by settings.artworkColors.collectAsStateWithLifecycle(false)
    val mode by settings.themeMode.collectAsStateWithLifecycle(ThemeMode.Dark)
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
internal fun rememberMiniPlayerAccent(albumId: Long?): Color? =
    rememberArtworkAccent(albumId)?.let { Color(it) }

@Composable
internal fun rememberArtworkAccent(albumId: Long?): Int? {
    val context = LocalContext.current
    var accent by remember(albumId) {
        mutableStateOf(artworkAccentKey(albumId)?.let(artworkAccentCache::get))
    }
    LaunchedEffect(albumId) {
        accent = artworkAccentKey(albumId)?.let(artworkAccentCache::get)
        if (artworkAccentKey(albumId) == null || accent != null) return@LaunchedEffect
        val id = albumId ?: return@LaunchedEffect
        accent = loadArtworkAccent(context.applicationContext, id)
    }
    return accent
}

private suspend fun loadArtworkAccent(context: Context, albumId: Long): Int? {
    artworkAccentCache.get(albumId)?.let { return it }
    return try {
        val uri = ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId)
        val request = ImageRequest.Builder(context)
            .data(uri)
            .size(ACCENT_SAMPLE_PX)
            .allowHardware(false)
            .crossfade(false)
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
        if (accent != null) artworkAccentCache.put(albumId, accent)
        accent
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }
}
